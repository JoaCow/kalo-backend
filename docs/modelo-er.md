# Modelo entidad-relación

Coincide con [`bd/bd.sql`](../bd/bd.sql): 15 tablas. GitHub dibuja el diagrama automáticamente.

```mermaid
erDiagram
    rutinas ||--o{ ejercicios : "tiene"
    productos_propios |o--o{ comidas : "tiene"
    usuarios ||--o{ comidas : "tiene"
    usuarios ||--o{ registros_peso : "tiene"
    usuarios ||--o{ rutinas : "tiene"
    usuarios ||--o{ series_realizadas : "tiene"
    usuarios ||--o{ productos_propios : "tiene"
    usuarios ||--o| ajustes : "tiene"
    usuarios ||--o{ ejercicios_catalogo : "tiene"
    ejercicios_catalogo ||--o{ ejercicios : "tiene"
    ejercicios_catalogo ||--o{ series_realizadas : "tiene"
    ejercicios_catalogo ||--o{ ejercicio_musculos : "tiene"
    musculos ||--o{ ejercicio_musculos : "tiene"
    sedes ||--o{ socios : "tiene"
    cargas ||--o{ socios : "tiene"
    cargas ||--o{ carga_errores : "tiene"
    ajustes {
        SMALLINT id PK
        INTEGER meta_kcal_diaria
        TIMESTAMP modificado_en
        BIGINT version
        INTEGER objetivo_proteinas_gramos
        INTEGER objetivo_carbohidratos_gramos
        INTEGER objetivo_grasas_gramos
        INTEGER estatura_cm
        DATE fecha_nacimiento
        VARCHAR(20) sexo
        VARCHAR(20) nivel_actividad
        VARCHAR(20) objetivo_peso
        BIGINT usuario_id FK
    }
    carga_errores {
        BIGINT id PK
        BIGINT carga_id FK
        INTEGER linea
        VARCHAR(200) motivo
    }
    cargas {
        BIGINT id PK
        VARCHAR(30) sistema_origen
        VARCHAR(60) enviado_por
        TIMESTAMP inicio
        TIMESTAMP fin
        VARCHAR(10) estado
        INTEGER total
        INTEGER insertadas
        INTEGER duplicadas
        INTEGER rechazadas
    }
    comidas {
        BIGINT id PK
        VARCHAR(100) nombre
        DOUBLE kcal_por_100_gramos
        DOUBLE gramos
        TIMESTAMP consumida_en
        UUID uuid
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
        DOUBLE proteinas_por_100_gramos
        DOUBLE carbohidratos_por_100_gramos
        DOUBLE grasas_por_100_gramos
        BIGINT usuario_id FK
        VARCHAR(14) codigo_barras FK
    }
    ejercicio_musculos {
        BIGINT catalogo_id PK, FK
        BIGINT musculo_id PK, FK
        VARCHAR(12) rol
    }
    ejercicios {
        BIGINT id PK
        BIGINT rutina_id FK
        INTEGER series
        INTEGER repeticiones
        UUID uuid
        BIGINT catalogo_id FK
    }
    ejercicios_catalogo {
        BIGINT id PK
        BIGINT usuario_id FK
        VARCHAR(100) nombre
        VARCHAR(200) nombre_normalizado
    }
    musculos {
        BIGINT id PK
        VARCHAR(30) codigo
        VARCHAR(50) nombre
        VARCHAR(10) vista
    }
    productos_propios {
        VARCHAR(14) codigo_barras
        VARCHAR(100) nombre
        DOUBLE kcal_por_100_gramos
        DOUBLE cantidad_envase
        TIMESTAMP modificado_en
        BIGINT version
        DOUBLE proteinas_por_100_gramos
        DOUBLE carbohidratos_por_100_gramos
        DOUBLE grasas_por_100_gramos
        DOUBLE porcion_gramos
        BIGINT usuario_id FK
        BIGINT id PK
    }
    registros_peso {
        BIGINT id PK
        DOUBLE kilos
        DATE fecha
        UUID uuid
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
        BIGINT usuario_id FK
    }
    rutinas {
        BIGINT id PK
        VARCHAR(100) nombre
        UUID uuid
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
        BIGINT usuario_id FK
    }
    sedes {
        BIGINT id PK
        VARCHAR(20) codigo
        VARCHAR(100) nombre
        VARCHAR(60) ciudad
    }
    series_realizadas {
        BIGINT id PK
        DOUBLE kilos
        INTEGER repeticiones
        TIMESTAMP realizada_en
        UUID uuid
        TIMESTAMP modificado_en
        BOOLEAN borrado
        BIGINT version
        BIGINT usuario_id FK
        BIGINT catalogo_id FK
    }
    socios {
        BIGINT id PK
        VARCHAR(10) cedula
        VARCHAR(100) nombre
        VARCHAR(120) correo
        DATE fecha_nacimiento
        VARCHAR(10) sexo
        INTEGER estatura_cm
        NUMERIC(5_2) peso_kg
        VARCHAR(10) plan
        BIGINT sede_id FK
        BIGINT carga_id FK
        TIMESTAMP creado_en
    }
    usuarios {
        BIGINT id PK
        VARCHAR(30) nombre_usuario
        VARCHAR(100) password_hash
        VARCHAR(20) rol
        TIMESTAMP creado_en
    }
```

**Tercera forma normal:** el nombre de cada ejercicio se guarda una sola vez, en `ejercicios_catalogo`. Las series
apuntan al catálogo y no a la rutina, así el progreso se conserva aunque se borre la rutina.

**Usuarios:** cada dato personal lleva `usuario_id`. Las contraseñas se guardan solo como hash BCrypt.
