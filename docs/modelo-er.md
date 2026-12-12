# Modelo entidad-relación

Coincide con [`bd/bd.sql`](../bd/bd.sql). GitHub dibuja el diagrama automáticamente.

```mermaid
erDiagram
    rutinas ||--o{ ejercicios : "tiene"

    comidas {
        BIGINT id PK "GENERATED ALWAYS AS IDENTITY"
        UUID uuid UK "id compartido con el iPhone"
        VARCHAR(100) nombre "NOT NULL"
        DOUBLE kcal_por_100_gramos "CHECK 0 a 900"
        DOUBLE proteinas_por_100_gramos "CHECK >= 0, null = desconocido"
        DOUBLE carbohidratos_por_100_gramos "CHECK >= 0"
        DOUBLE grasas_por_100_gramos "CHECK >= 0"
        DOUBLE gramos "CHECK > 0 y <= 5000"
        TIMESTAMP consumida_en "NOT NULL, índice"
        TIMESTAMP modificado_en "NOT NULL"
        BOOLEAN borrado "borrado lógico"
        BIGINT version "secuencia de sincronización, índice"
    }
    registros_peso {
        BIGINT id PK
        UUID uuid UK
        DOUBLE kilos "CHECK 20 a 400"
        DATE fecha "NOT NULL"
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
    }
    rutinas {
        BIGINT id PK
        UUID uuid UK
        VARCHAR(100) nombre "NOT NULL"
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
    }
    ejercicios {
        BIGINT id PK
        UUID uuid UK
        BIGINT rutina_id FK "REFERENCES rutinas, índice"
        VARCHAR(100) nombre "NOT NULL"
        INTEGER series "CHECK 1 a 20"
        INTEGER repeticiones "CHECK 1 a 100"
    }
    series_realizadas {
        BIGINT id PK
        UUID uuid UK
        VARCHAR(200) ejercicio "nombre normalizado, índice"
        VARCHAR(100) ejercicio_nombre "NOT NULL"
        DOUBLE kilos "CHECK 0 a 500"
        INTEGER repeticiones "CHECK 1 a 100"
        TIMESTAMP realizada_en "NOT NULL"
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
    }
    productos_propios {
        VARCHAR(14) codigo_barras PK "clave natural"
        VARCHAR(100) nombre "NOT NULL"
        DOUBLE kcal_por_100_gramos "CHECK 0 a 900"
        DOUBLE cantidad_envase "CHECK 0,1 a 5000"
        DOUBLE porcion_gramos "CHECK 0,1 a 5000"
        TIMESTAMP modificado_en
        BIGINT version
    }
    ajustes {
        SMALLINT id PK "CHECK id = 1 (una sola fila)"
        INTEGER meta_kcal_diaria "CHECK 500 a 10000"
        INTEGER objetivo_proteinas_gramos "CHECK 0 a 1000"
        VARCHAR(20) sexo "CHECK catálogo"
        VARCHAR(20) nivel_actividad "CHECK catálogo"
        VARCHAR(20) objetivo_peso "CHECK catálogo"
        TIMESTAMP modificado_en
        BIGINT version
    }
```

**Por qué `series_realizadas` no tiene FK a `ejercicios`:** el progreso se guarda por nombre de ejercicio para que
sobreviva aunque se borre la rutina. Es una decisión de diseño, no un olvido.
