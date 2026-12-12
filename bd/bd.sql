-- bd.sql de Kalo: crea todas las tablas desde cero y carga una semilla.
-- Uso: createdb kalo && psql -d kalo -f bd/bd.sql
-- El esquema es una copia de backend/src/main/resources/schema.sql (el backend lo vuelve a aplicar al arrancar,
-- y como todo es IF NOT EXISTS no borra nada).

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

-- "ejercicio" es el nombre normalizado y no una clave foránea: borrar una rutina no borra el progreso.
-- Mide 200 porque pasar a minúsculas puede alargar el texto (p. ej. la "İ" turca ocupa dos caracteres).
CREATE TABLE IF NOT EXISTS series_realizadas (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ejercicio    VARCHAR(200)     NOT NULL,
    kilos        DOUBLE PRECISION NOT NULL CHECK (kilos BETWEEN 0 AND 500),
    repeticiones INTEGER          NOT NULL CHECK (repeticiones BETWEEN 1 AND 100),
    realizada_en TIMESTAMP        NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_series_realizadas_ejercicio ON series_realizadas (ejercicio, realizada_en);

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

-- Nombre del ejercicio tal como se escribió (la columna "ejercicio" es el nombre normalizado, para buscar).
-- Las series de antes solo tienen el normalizado, así que se copia ese.
ALTER TABLE series_realizadas ADD COLUMN IF NOT EXISTS ejercicio_nombre VARCHAR(100);
UPDATE series_realizadas SET ejercicio_nombre = LEFT(ejercicio, 100) WHERE ejercicio_nombre IS NULL;
ALTER TABLE series_realizadas ALTER COLUMN ejercicio_nombre SET NOT NULL;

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

-- Un solo registro (id siempre 1). No se crea uno por defecto: si nunca llegaron ajustes, no hay fila.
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

-- ===================== Semilla (5 registros por tabla; "ajustes" admite solo 1 por diseño) =====================
BEGIN;

INSERT INTO comidas (nombre, kcal_por_100_gramos, gramos, consumida_en, proteinas_por_100_gramos, carbohidratos_por_100_gramos, grasas_por_100_gramos) VALUES
    ('Avena con leche',  120, 250, '2026-12-10 07:30', 4.5, 18, 3),
    ('Arroz con pollo',  165, 350, '2026-12-10 13:00', 12, 20, 4),
    ('Galak',            550,  20, '2026-12-10 16:00', 10, 50, 35),
    ('Bebida energética', 21, 165, '2026-12-11 10:15', 0, 5.2, 0),
    ('Ensalada de atún', 110, 300, '2026-12-11 19:45', 11, 4, 5.5);

INSERT INTO registros_peso (kilos, fecha) VALUES
    (95.2, '2026-11-13'), (94.8, '2026-11-20'), (94.5, '2026-11-27'), (94.1, '2026-12-04'), (94.0, '2026-12-11');

INSERT INTO rutinas (nombre) VALUES ('Torso 1'), ('Pierna 1'), ('Torso 2'), ('Pierna 2'), ('Cuerpo completo');

INSERT INTO ejercicios (rutina_id, nombre, series, repeticiones)
SELECT r.id, e.nombre, e.series, e.repeticiones
FROM (VALUES ('Torso 1', 'Remo', 4, 10), ('Pierna 1', 'Sentadilla', 4, 8), ('Torso 2', 'Press de banca', 4, 8),
             ('Pierna 2', 'Peso muerto', 3, 6), ('Cuerpo completo', 'Dominadas', 3, 8)) AS e(rutina, nombre, series, repeticiones)
JOIN rutinas r ON r.nombre = e.rutina;

INSERT INTO series_realizadas (ejercicio, ejercicio_nombre, kilos, repeticiones, realizada_en) VALUES
    ('sentadilla', 'Sentadilla', 60, 8, '2026-12-08 18:00'),
    ('sentadilla', 'Sentadilla', 60, 8, '2026-12-08 18:04'),
    ('remo', 'Remo', 40, 10, '2026-12-09 18:00'),
    ('press de banca', 'Press de banca', 50, 8, '2026-12-10 18:00'),
    ('dominadas', 'Dominadas', 0, 8, '2026-12-11 18:00');

INSERT INTO productos_propios (codigo_barras, nombre, kcal_por_100_gramos, cantidad_envase, porcion_gramos,
                               proteinas_por_100_gramos, carbohidratos_por_100_gramos, grasas_por_100_gramos) VALUES
    ('7862127130502', 'Forestea',          15, 500, 250, 0, 3.5, 0),
    ('7861001237429', 'Galak',            550,  40,  20, 10, 50, 35),
    ('7861042500018', 'Yogur natural',     62, 200, 200, 3.5, 4.7, 3.3),
    ('7861000100013', 'Pan integral',     250, 500,  50, 9, 41, 3.4),
    ('7862100600012', 'Bebida energética', 21, 330, 330, 0, 5.2, 0);

INSERT INTO ajustes (id, meta_kcal_diaria, modificado_en, objetivo_proteinas_gramos, objetivo_carbohidratos_gramos,
                     objetivo_grasas_gramos, nivel_actividad, objetivo_peso) VALUES
    (1, 2100, '2026-12-11 18:50', 150, 230, 65, 'moderado', 'bajar');

COMMIT;
