-- Esquema de Kalo. Se ejecuta al arrancar; IF NOT EXISTS evita borrar datos.

CREATE TABLE IF NOT EXISTS comidas (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre              VARCHAR(100)     NOT NULL,
    kcal_por_100_gramos DOUBLE PRECISION NOT NULL CHECK (kcal_por_100_gramos BETWEEN 0 AND 900),
    gramos              DOUBLE PRECISION NOT NULL CHECK (gramos > 0 AND gramos <= 5000),
    consumida_en        TIMESTAMP        NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_comidas_consumida_en ON comidas (consumida_en);

CREATE TABLE IF NOT EXISTS registros_peso (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kilos DOUBLE PRECISION NOT NULL CHECK (kilos BETWEEN 20 AND 400),
    fecha DATE             NOT NULL
);

CREATE TABLE IF NOT EXISTS rutinas (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS ejercicios (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    rutina_id    BIGINT       NOT NULL REFERENCES rutinas (id),
    nombre       VARCHAR(100) NOT NULL,
    series       INTEGER      NOT NULL CHECK (series BETWEEN 1 AND 20),
    repeticiones INTEGER      NOT NULL CHECK (repeticiones BETWEEN 1 AND 100)
);

CREATE INDEX IF NOT EXISTS idx_ejercicios_rutina_id ON ejercicios (rutina_id);

-- Así eran las series al principio: el nombre normalizado en "ejercicio". Desde el 2026-12-14 van al catálogo de
-- ejercicios (ver el final del archivo), que conserva el progreso aunque se borre la rutina.
CREATE TABLE IF NOT EXISTS series_realizadas (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ejercicio    VARCHAR(200)     NOT NULL,
    kilos        DOUBLE PRECISION NOT NULL CHECK (kilos BETWEEN 0 AND 500),
    repeticiones INTEGER          NOT NULL CHECK (repeticiones BETWEEN 1 AND 100),
    realizada_en TIMESTAMP        NOT NULL
);

CREATE TABLE IF NOT EXISTS productos_propios (
    codigo_barras       VARCHAR(14) PRIMARY KEY,
    nombre              VARCHAR(100)     NOT NULL,
    kcal_por_100_gramos DOUBLE PRECISION NOT NULL CHECK (kcal_por_100_gramos BETWEEN 0 AND 900)
);

-- Agregada después: ALTER y no CREATE, porque la tabla ya existe en bases con datos. Admite nulos (dato desconocido).
ALTER TABLE productos_propios
    ADD COLUMN IF NOT EXISTS cantidad_envase DOUBLE PRECISION CHECK (cantidad_envase BETWEEN 0.1 AND 5000);

-- ===================== Sincronización con el iPhone (desde el 2026-12-11) =====================
-- Todo es ALTER ... IF NOT EXISTS: las tablas ya tienen datos reales y aquí no se borra ni se recrea nada.

-- Una sola secuencia para todos los tipos. Cada cambio guardado recibe el número siguiente.
CREATE SEQUENCE IF NOT EXISTS version_sincronizacion;

-- Pone la versión en cada INSERT o UPDATE. Antes toma un bloqueo que dura hasta el fin de la transacción
-- (el mismo número que BloqueoDeVersiones.CLAVE): así las versiones se confirman en orden y la sincronización,
-- que también lo toma, nunca devuelve la 11 mientras la 10 sigue sin confirmar.
-- El cuerpo va entre comillas simples y no entre $$, porque Spring corta el script en cada ";" fuera de comillas.
CREATE OR REPLACE FUNCTION kalo_asignar_version() RETURNS trigger LANGUAGE plpgsql AS '
BEGIN
    PERFORM pg_advisory_xact_lock(2026121101);
    NEW.version := nextval(''version_sincronizacion'');
    RETURN NEW;
END';

ALTER TABLE comidas ADD COLUMN IF NOT EXISTS uuid UUID NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS modificado_en TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP;
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS borrado BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT nextval('version_sincronizacion');
CREATE UNIQUE INDEX IF NOT EXISTS ux_comidas_uuid ON comidas (uuid);
CREATE INDEX IF NOT EXISTS idx_comidas_version ON comidas (version);
CREATE OR REPLACE TRIGGER comidas_version BEFORE INSERT OR UPDATE ON comidas
    FOR EACH ROW EXECUTE FUNCTION kalo_asignar_version();

ALTER TABLE registros_peso ADD COLUMN IF NOT EXISTS uuid UUID NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE registros_peso ADD COLUMN IF NOT EXISTS modificado_en TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP;
ALTER TABLE registros_peso ADD COLUMN IF NOT EXISTS borrado BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE registros_peso ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT nextval('version_sincronizacion');
CREATE UNIQUE INDEX IF NOT EXISTS ux_registros_peso_uuid ON registros_peso (uuid);
CREATE INDEX IF NOT EXISTS idx_registros_peso_version ON registros_peso (version);
CREATE OR REPLACE TRIGGER registros_peso_version BEFORE INSERT OR UPDATE ON registros_peso
    FOR EACH ROW EXECUTE FUNCTION kalo_asignar_version();

ALTER TABLE rutinas ADD COLUMN IF NOT EXISTS uuid UUID NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE rutinas ADD COLUMN IF NOT EXISTS modificado_en TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP;
ALTER TABLE rutinas ADD COLUMN IF NOT EXISTS borrado BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE rutinas ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT nextval('version_sincronizacion');
CREATE UNIQUE INDEX IF NOT EXISTS ux_rutinas_uuid ON rutinas (uuid);
CREATE INDEX IF NOT EXISTS idx_rutinas_version ON rutinas (version);
CREATE OR REPLACE TRIGGER rutinas_version BEFORE INSERT OR UPDATE ON rutinas
    FOR EACH ROW EXECUTE FUNCTION kalo_asignar_version();

ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS uuid UUID NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS modificado_en TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP;
ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS borrado BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT nextval('version_sincronizacion');
CREATE UNIQUE INDEX IF NOT EXISTS ux_series_realizadas_uuid ON series_realizadas (uuid);
CREATE INDEX IF NOT EXISTS idx_series_realizadas_version ON series_realizadas (version);
CREATE OR REPLACE TRIGGER series_realizadas_version BEFORE INSERT OR UPDATE ON series_realizadas
    FOR EACH ROW EXECUTE FUNCTION kalo_asignar_version();

-- Los ejercicios viajan dentro de su rutina: solo necesitan el identificador compartido.
ALTER TABLE ejercicios ADD COLUMN IF NOT EXISTS uuid UUID NOT NULL DEFAULT gen_random_uuid();
CREATE UNIQUE INDEX IF NOT EXISTS ux_ejercicios_uuid ON ejercicios (uuid);

-- Los productos se identifican por código de barras y no se borran.
ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS modificado_en TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP;
ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT nextval('version_sincronizacion');
CREATE INDEX IF NOT EXISTS idx_productos_propios_version ON productos_propios (version);
CREATE OR REPLACE TRIGGER productos_propios_version BEFORE INSERT OR UPDATE ON productos_propios
    FOR EACH ROW EXECUTE FUNCTION kalo_asignar_version();

-- ===================== Macros y ajustes (desde el 2026-12-11) =====================
-- Macros en g por 100 g. Admiten nulos (desconocido); las filas que ya existían quedan en null.
-- Que la suma no pase de 100 lo valida Java, porque PostgreSQL no tiene ADD CONSTRAINT IF NOT EXISTS.
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS proteinas_por_100_gramos DOUBLE PRECISION CHECK (proteinas_por_100_gramos >= 0);
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS carbohidratos_por_100_gramos DOUBLE PRECISION CHECK (carbohidratos_por_100_gramos >= 0);
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS grasas_por_100_gramos DOUBLE PRECISION CHECK (grasas_por_100_gramos >= 0);
ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS proteinas_por_100_gramos DOUBLE PRECISION CHECK (proteinas_por_100_gramos >= 0);
ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS carbohidratos_por_100_gramos DOUBLE PRECISION CHECK (carbohidratos_por_100_gramos >= 0);
ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS grasas_por_100_gramos DOUBLE PRECISION CHECK (grasas_por_100_gramos >= 0);

-- Al principio había un solo registro (id siempre 1); desde el 2026-12-14 hay uno por usuario (ver el final).
-- No se crea uno por defecto: si nunca llegaron ajustes, no hay fila.
CREATE TABLE IF NOT EXISTS ajustes (
    id               SMALLINT PRIMARY KEY CHECK (id = 1),
    meta_kcal_diaria INTEGER   NOT NULL CHECK (meta_kcal_diaria BETWEEN 500 AND 10000),
    modificado_en    TIMESTAMP NOT NULL,
    version          BIGINT    NOT NULL DEFAULT nextval('version_sincronizacion')
);
CREATE OR REPLACE TRIGGER ajustes_version BEFORE INSERT OR UPDATE ON ajustes
    FOR EACH ROW EXECUTE FUNCTION kalo_asignar_version();

-- ===================== Objetivos y porción (desde el 2026-12-11) =====================
-- Todo admite nulos (no definido). Son datos de salud: no se escriben en el log.
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS objetivo_proteinas_gramos INTEGER CHECK (objetivo_proteinas_gramos BETWEEN 0 AND 1000);
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS objetivo_carbohidratos_gramos INTEGER CHECK (objetivo_carbohidratos_gramos BETWEEN 0 AND 1000);
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS objetivo_grasas_gramos INTEGER CHECK (objetivo_grasas_gramos BETWEEN 0 AND 1000);
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS estatura_cm INTEGER CHECK (estatura_cm BETWEEN 100 AND 250);
-- La edad (10 a 100 años) depende del día de hoy, así que la valida Java.
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS fecha_nacimiento DATE;
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS sexo VARCHAR(20) CHECK (sexo IN ('masculino', 'femenino'));
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS nivel_actividad VARCHAR(20)
    CHECK (nivel_actividad IN ('sedentario', 'ligero', 'moderado', 'alto', 'muyAlto'));
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS objetivo_peso VARCHAR(20) CHECK (objetivo_peso IN ('bajar', 'mantener', 'subir'));

ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS porcion_gramos DOUBLE PRECISION CHECK (porcion_gramos BETWEEN 0.1 AND 5000);

-- ===================== Usuarios y relaciones (desde el 2026-12-14) =====================
-- Prepara el login: cada dato pertenece a un usuario. Hasta que haya login, todo es del usuario 1 ("principal");
-- en Java lo decide un solo lugar, UsuarioActual. No hay DEFAULT en usuario_id: si Java no lo pone, la base lo rechaza.
CREATE TABLE IF NOT EXISTS usuarios (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre_usuario VARCHAR(30)  NOT NULL UNIQUE,
    password_hash  VARCHAR(100),
    rol            VARCHAR(20)  NOT NULL CHECK (rol IN ('ADMIN', 'USUARIO')),
    creado_en      TIMESTAMP    NOT NULL
);
INSERT INTO usuarios (id, nombre_usuario, rol, creado_en) OVERRIDING SYSTEM VALUE
    VALUES (1, 'principal', 'ADMIN', LOCALTIMESTAMP) ON CONFLICT DO NOTHING;
-- El id 1 se puso a mano: la secuencia sigue desde el mayor, para que el próximo usuario no choque.
SELECT setval(pg_get_serial_sequence('usuarios', 'id'), (SELECT max(id) FROM usuarios));

-- Migración segura sobre datos reales: la columna nace con nulos, los datos que ya existían pasan al usuario 1
-- y recién entonces se vuelve obligatoria. La primera vez, el UPDATE les da una versión nueva y bajan otra vez
-- al iPhone, sin cambios.
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS usuario_id BIGINT REFERENCES usuarios (id);
UPDATE comidas SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE comidas ALTER COLUMN usuario_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_comidas_usuario_id ON comidas (usuario_id);

ALTER TABLE registros_peso ADD COLUMN IF NOT EXISTS usuario_id BIGINT REFERENCES usuarios (id);
UPDATE registros_peso SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE registros_peso ALTER COLUMN usuario_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_registros_peso_usuario_id ON registros_peso (usuario_id);

ALTER TABLE rutinas ADD COLUMN IF NOT EXISTS usuario_id BIGINT REFERENCES usuarios (id);
UPDATE rutinas SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE rutinas ALTER COLUMN usuario_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_rutinas_usuario_id ON rutinas (usuario_id);

ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS usuario_id BIGINT REFERENCES usuarios (id);
UPDATE series_realizadas SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE series_realizadas ALTER COLUMN usuario_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_series_realizadas_usuario_id ON series_realizadas (usuario_id);

ALTER TABLE productos_propios ADD COLUMN IF NOT EXISTS usuario_id BIGINT REFERENCES usuarios (id);
UPDATE productos_propios SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE productos_propios ALTER COLUMN usuario_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_productos_propios_usuario_id ON productos_propios (usuario_id);

-- Ajustes: uno por usuario. El id deja de ser siempre 1 y pasa a generarse solo (BY DEFAULT conserva el 1 que ya existe).
ALTER TABLE ajustes ADD COLUMN IF NOT EXISTS usuario_id BIGINT UNIQUE REFERENCES usuarios (id);
UPDATE ajustes SET usuario_id = 1 WHERE usuario_id IS NULL;
ALTER TABLE ajustes ALTER COLUMN usuario_id SET NOT NULL;
ALTER TABLE ajustes DROP CONSTRAINT IF EXISTS ajustes_id_check;
DO '
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = current_schema()
                   AND table_name = ''ajustes'' AND column_name = ''id'' AND is_identity = ''YES'') THEN
        ALTER TABLE ajustes ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY;
        PERFORM setval(pg_get_serial_sequence(''ajustes'', ''id''), COALESCE((SELECT max(id) FROM ajustes), 0) + 1, false);
    END IF;
END';

-- Una comida puede venir de un producto del catálogo propio; null = escrita a mano.
ALTER TABLE comidas ADD COLUMN IF NOT EXISTS codigo_barras VARCHAR(14) REFERENCES productos_propios (codigo_barras);

-- Catálogo de ejercicios (3FN): cada nombre se guarda una sola vez por usuario, y los ejercicios de las rutinas
-- y las series apuntan a él. Así el progreso sobrevive aunque se borre la rutina.
-- nombre_normalizado mide 200 porque pasar a minúsculas puede alargar el texto (la "İ" turca ocupa dos caracteres).
CREATE TABLE IF NOT EXISTS ejercicios_catalogo (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id         BIGINT       NOT NULL REFERENCES usuarios (id),
    nombre             VARCHAR(100) NOT NULL,
    nombre_normalizado VARCHAR(200) NOT NULL,
    UNIQUE (usuario_id, nombre_normalizado)
);
ALTER TABLE ejercicios ADD COLUMN IF NOT EXISTS catalogo_id BIGINT REFERENCES ejercicios_catalogo (id);
CREATE INDEX IF NOT EXISTS idx_ejercicios_catalogo_id ON ejercicios (catalogo_id);
ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS catalogo_id BIGINT REFERENCES ejercicios_catalogo (id);
CREATE INDEX IF NOT EXISTS idx_series_realizadas_catalogo_id ON series_realizadas (catalogo_id, realizada_en);

-- Pasa los nombres al catálogo y quita las columnas repetidas. Solo corre mientras existan esas columnas, y en un
-- solo paso: si algo falla, no queda a medias. Normaliza igual que ReglasRutina.normalizar (las series ya están
-- normalizadas). Si un nombre se escribió de varias formas, gana la de la rutina.
DO '
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = current_schema()
               AND table_name = ''series_realizadas'' AND column_name = ''ejercicio'') THEN
        ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS ejercicio_nombre VARCHAR(100);
        UPDATE series_realizadas SET ejercicio_nombre = LEFT(ejercicio, 100) WHERE ejercicio_nombre IS NULL;

        INSERT INTO ejercicios_catalogo (usuario_id, nombre, nombre_normalizado)
        SELECT DISTINCT ON (usuario_id, normalizado) usuario_id, nombre, normalizado
        FROM (SELECT r.usuario_id, e.nombre,
                     lower(btrim(regexp_replace(e.nombre, ''[[:space:]]+'', '' '', ''g''))) AS normalizado,
                     0 AS prioridad, e.id AS orden
              FROM ejercicios e JOIN rutinas r ON r.id = e.rutina_id
              UNION ALL
              SELECT usuario_id, ejercicio_nombre, ejercicio, 1, id FROM series_realizadas) nombres
        ORDER BY usuario_id, normalizado, prioridad, orden
        ON CONFLICT (usuario_id, nombre_normalizado) DO NOTHING;

        UPDATE ejercicios e SET catalogo_id = c.id
        FROM rutinas r, ejercicios_catalogo c
        WHERE r.id = e.rutina_id AND c.usuario_id = r.usuario_id
          AND c.nombre_normalizado = lower(btrim(regexp_replace(e.nombre, ''[[:space:]]+'', '' '', ''g'')));
        UPDATE series_realizadas s SET catalogo_id = c.id
        FROM ejercicios_catalogo c
        WHERE c.usuario_id = s.usuario_id AND c.nombre_normalizado = s.ejercicio;

        ALTER TABLE ejercicios ALTER COLUMN catalogo_id SET NOT NULL;
        ALTER TABLE series_realizadas ALTER COLUMN catalogo_id SET NOT NULL;
        ALTER TABLE ejercicios DROP COLUMN nombre;
        ALTER TABLE series_realizadas DROP COLUMN ejercicio, DROP COLUMN ejercicio_nombre;
    END IF;
END';

-- ===================== Músculos de cada ejercicio (desde el 2026-12-20) =====================
-- Catálogo fijo de músculos, para el mapa muscular de "Entreno". La semilla se puede correr muchas veces: si un
-- código ya existe, solo actualiza su nombre y su vista, y el id no cambia.
CREATE TABLE IF NOT EXISTS musculos (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(50) NOT NULL,
    vista  VARCHAR(10) NOT NULL CHECK (vista IN ('frente', 'espalda'))
);
INSERT INTO musculos (codigo, nombre, vista) VALUES
    ('pecho', 'Pecho', 'frente'),
    ('dorsales', 'Dorsales', 'espalda'),
    ('trapecio', 'Trapecio', 'espalda'),
    ('hombros', 'Hombros', 'frente'),
    ('biceps', 'Bíceps', 'frente'),
    ('triceps', 'Tríceps', 'espalda'),
    ('antebrazos', 'Antebrazos', 'frente'),
    ('abdomen', 'Abdomen', 'frente'),
    ('oblicuos', 'Oblicuos', 'frente'),
    ('lumbares', 'Lumbares', 'espalda'),
    ('gluteos', 'Glúteos', 'espalda'),
    ('cuadriceps', 'Cuádriceps', 'frente'),
    ('isquiotibiales', 'Isquiotibiales', 'espalda'),
    ('aductores', 'Aductores', 'frente'),
    ('pantorrillas', 'Pantorrillas', 'espalda')
ON CONFLICT (codigo) DO UPDATE SET nombre = EXCLUDED.nombre, vista = EXCLUDED.vista;

-- Relación N:M entre el catálogo de ejercicios y los músculos: los músculos son del ejercicio del catálogo, así
-- "Sentadilla" trabaja los mismos músculos en todas las rutinas.
CREATE TABLE IF NOT EXISTS ejercicio_musculos (
    catalogo_id BIGINT      NOT NULL REFERENCES ejercicios_catalogo (id),
    musculo_id  BIGINT      NOT NULL REFERENCES musculos (id),
    rol         VARCHAR(12) NOT NULL CHECK (rol IN ('principal', 'secundario')),
    PRIMARY KEY (catalogo_id, musculo_id)
);
CREATE INDEX IF NOT EXISTS idx_ejercicio_musculos_musculo_id ON ejercicio_musculos (musculo_id);

-- ===================== Login con JWT: catálogo propio por usuario (desde el 2026-12-21) =====================
-- Con varios usuarios, el código de barras ya no puede ser la clave de productos_propios: dos usuarios pueden
-- guardar el mismo producto. Pasa a tener un id propio, el código es único por usuario, y la comida apunta al
-- producto de su mismo usuario. Corre una sola vez (mientras no exista la columna id), en un solo paso: si algo
-- falla, no queda a medias. Ningún dato se borra: solo cambian las claves.
DO '
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = current_schema()
                   AND table_name = ''productos_propios'' AND column_name = ''id'') THEN
        ALTER TABLE comidas DROP CONSTRAINT IF EXISTS comidas_codigo_barras_fkey;
        ALTER TABLE productos_propios ADD COLUMN id BIGINT GENERATED ALWAYS AS IDENTITY;
        ALTER TABLE productos_propios DROP CONSTRAINT productos_propios_pkey;
        ALTER TABLE productos_propios ADD CONSTRAINT productos_propios_pkey PRIMARY KEY (id);
        ALTER TABLE productos_propios ADD CONSTRAINT ux_productos_propios_usuario_codigo UNIQUE (usuario_id, codigo_barras);
        ALTER TABLE comidas ADD CONSTRAINT comidas_producto_fkey FOREIGN KEY (usuario_id, codigo_barras)
            REFERENCES productos_propios (usuario_id, codigo_barras);
    END IF;
END';
CREATE INDEX IF NOT EXISTS idx_comidas_producto ON comidas (usuario_id, codigo_barras);
-- El índice anterior, solo por código de barras, ya no sirve con la clave por usuario.
DROP INDEX IF EXISTS idx_comidas_codigo_barras;

-- ===================== SmartFit: carga masiva de socios por SOAP (desde el 2026-12-21) =====================
-- SmartFit (simulado) contrató Kalo y envía su base de socios en lotes. Estas tablas son del sistema, no de un
-- usuario de Kalo. Los límites deben coincidir con ReglasDeSocio.
CREATE TABLE IF NOT EXISTS sedes (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(20)  NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    ciudad VARCHAR(60)  NOT NULL
);
INSERT INTO sedes (codigo, nombre, ciudad) VALUES
    ('UIO-NORTE', 'Sede Quito Norte', 'Quito'),
    ('UIO-SUR', 'Sede Quito Sur', 'Quito'),
    ('GYE-CENTRO', 'Sede Guayaquil Centro', 'Guayaquil'),
    ('CUE-CENTRO', 'Sede Cuenca Centro', 'Cuenca'),
    ('AMB-CENTRO', 'Sede Ambato Centro', 'Ambato')
ON CONFLICT (codigo) DO NOTHING;

CREATE TABLE IF NOT EXISTS cargas (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sistema_origen VARCHAR(30) NOT NULL,
    enviado_por    VARCHAR(60) NOT NULL,
    inicio         TIMESTAMP   NOT NULL,
    fin            TIMESTAMP,
    estado         VARCHAR(10) NOT NULL CHECK (estado IN ('en_curso', 'terminada')),
    total          INTEGER     NOT NULL DEFAULT 0 CHECK (total >= 0),
    insertadas     INTEGER     NOT NULL DEFAULT 0 CHECK (insertadas >= 0),
    duplicadas     INTEGER     NOT NULL DEFAULT 0 CHECK (duplicadas >= 0),
    rechazadas     INTEGER     NOT NULL DEFAULT 0 CHECK (rechazadas >= 0)
);

CREATE TABLE IF NOT EXISTS socios (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cedula           VARCHAR(10)   NOT NULL UNIQUE,
    nombre           VARCHAR(100)  NOT NULL,
    correo           VARCHAR(120)  NOT NULL UNIQUE,
    fecha_nacimiento DATE          NOT NULL,
    sexo             VARCHAR(10)   NOT NULL CHECK (sexo IN ('masculino', 'femenino')),
    estatura_cm      INTEGER       NOT NULL CHECK (estatura_cm BETWEEN 100 AND 250),
    peso_kg          NUMERIC(5, 2) NOT NULL CHECK (peso_kg BETWEEN 20 AND 400),
    plan             VARCHAR(10)   NOT NULL CHECK (plan IN ('smart', 'black')),
    sede_id          BIGINT        NOT NULL REFERENCES sedes (id),
    carga_id         BIGINT        NOT NULL REFERENCES cargas (id),
    creado_en        TIMESTAMP     NOT NULL DEFAULT LOCALTIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_socios_sede_id ON socios (sede_id);
CREATE INDEX IF NOT EXISTS idx_socios_carga_id ON socios (carga_id);
-- Para buscar por el comienzo del nombre sin distinguir mayúsculas (LIKE 'ana%'): text_pattern_ops permite que
-- LIKE use el índice con cualquier intercalación.
CREATE INDEX IF NOT EXISTS idx_socios_nombre ON socios (lower(nombre) text_pattern_ops, id);

CREATE TABLE IF NOT EXISTS carga_errores (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    carga_id BIGINT       NOT NULL REFERENCES cargas (id),
    linea    INTEGER      NOT NULL,
    motivo   VARCHAR(200) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_carga_errores_carga ON carga_errores (carga_id, linea);
