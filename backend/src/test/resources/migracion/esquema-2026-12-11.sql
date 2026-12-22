-- Copia de schema.sql tal como estaba el 2026-12-11, antes de usuarios y del catálogo de ejercicios.
-- La usa MigracionTests para probar la migración sobre una base con datos. No se edita.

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
