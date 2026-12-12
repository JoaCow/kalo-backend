# Kalo · Backend

Kalo es un contador de calorías con rutinas de gimnasio para iPhone. Registras lo que comes escaneando el código de
barras o la tabla nutricional, sigues tus macros y tu peso, y anotas tus series en el gimnasio. La app funciona sin
conexión y se sincroniza con este backend.

Este repositorio tiene **solo el backend** (Java + Spring Boot + PostgreSQL) y los documentos que pide la rúbrica del
proyecto grupal de Lenguaje de Programación 2. La app de iPhone (SwiftUI) vive en otro repositorio.

## Cómo se ve la app hoy

<img src="docs/capturas/hoy.png" alt="Pantalla Hoy de Kalo: calorías del día, gráfico de macros, tarjetas de proteínas, carbohidratos y grasas, y la barra de navegación" width="320">

Pantalla "Hoy" en el simulador del iPhone 14 Pro, sin datos cargados.

## Estado frente a la rúbrica

Vamos en la dirección que marca la rúbrica: el back está en capas, con SOLID, PostgreSQL, validación en tres barreras
y una operación transaccional de todo o nada. Lo que falta está explicado abajo.

| Criterio | Estado | Detalle |
| --- | --- | --- |
| 1. Base de datos | ✅ Hecho | 7 tablas, PK `BIGINT GENERATED ALWAYS AS IDENTITY`, FK, `CHECK`, `UNIQUE`, índices, [`bd/bd.sql`](bd/bd.sql) con semilla y [modelo ER](docs/modelo-er.md). |
| 2. Transacciones por REST | ✅ Hecho | `@RestController` bajo `/api/v1`, Controller → Service → Repository, DTO (`record`), errores Problem Details y códigos 201, 204, 400, 401 y 404. La sincronización guarda todo o nada en una sola transacción. |
| 3. Validación | ✅ Hecho | Bean Validation y reglas de negocio en el back, `CHECK` en la base, y validación en los formularios de la app. |
| 4. SOAP | ❌ No aplica | Ver "Por qué no hay SOAP". |
| 5. Carga masiva | ❌ No aplica | Depende de SOAP y de un sistema externo que Kalo no tiene. |
| 6. Seguridad | 🟡 En proceso | Ver "Seguridad". |

### Por qué no hay SOAP

Kalo es una **app móvil** que solo habla con su propio backend. No existe ningún sistema externo que le mande datos
por lotes: para cumplir este punto habría que inventar uno. Los datos externos que usa (productos por código de barras)
vienen de Open Food Facts, que es una API REST, no SOAP.

### Seguridad

Hoy todas las rutas exigen `Authorization: Bearer <clave>`: sin clave, o con una equivocada, responden **401**. La clave
se lee de la variable de entorno `KALO_CLAVE` (nunca está en el código ni en Git), debe tener al menos 32 caracteres y
se compara en tiempo constante. Por defecto el servidor solo escucha en `127.0.0.1`.

El **login con JWT, usuarios con BCrypt y roles está planificado**, pero todavía no empezó: la prioridad actual del
proyecto es la IA para reconocer la comida con la cámara.

## Cómo levantarlo

Requisitos: Java 25 (Temurin) y PostgreSQL 18.

### 1. Base de datos

```bash
createdb kalo
```

```bash
psql -d kalo -f bd/bd.sql
```

### 2. Backend (puerto 8080)

```bash
cd backend && ./mvnw spring-boot:run
```

Variables de entorno (todas opcionales en local):

| Variable | Para qué | Por defecto |
| --- | --- | --- |
| `KALO_DB_NOMBRE`, `KALO_DB_USUARIO`, `KALO_DB_CLAVE` | Conexión a PostgreSQL | `kalo`, tu usuario, sin clave |
| `KALO_DIRECCION` | Dirección donde escucha | `127.0.0.1` |
| `KALO_CLAVE` | Clave Bearer de la API | Obligatoria fuera de `127.0.0.1` |

### 3. Pruebas

```bash
cd backend && ./mvnw test
```

Los tests de sincronización usan una base `kalo_tests` y se omiten si no existe (`createdb kalo_tests`).

### 4. Probar con Insomnia

Importa [`insomnia/kalo.json`](insomnia/kalo.json) y pon tu clave en la variable `clave` del entorno.

## Endpoints (`/api/v1`)

| Método | Ruta | Qué hace |
| --- | --- | --- |
| `GET` | `/alimentos/{codigoBarras}` | Busca un producto en el catálogo propio y después en Open Food Facts. |
| `PUT` | `/alimentos/{codigoBarras}` | Guarda o reemplaza un producto del catálogo propio. |
| `POST` / `GET` / `DELETE` | `/comidas`, `/comidas?fecha=…`, `/comidas/{id}` | Registra, lista por día y borra comidas. |
| `POST` / `GET` / `DELETE` | `/pesos`, `/pesos/{id}` | Registra, lista y borra el peso corporal. |
| `POST` / `GET` / `DELETE` | `/rutinas`, `/rutinas/{id}` | Rutinas con sus ejercicios (relación 1:N). |
| `POST` | `/ejercicios/{id}/series` | Anota una serie hecha. |
| `GET` | `/ejercicios/{id}/progreso` | Historial del ejercicio y sugerencia del próximo peso. |
| `DELETE` | `/series/{id}` | Borra una serie. |
| `POST` | `/sincronizacion` | Sube los cambios del iPhone y baja los de la Mac, todo o nada. |

Los `DELETE` hacen borrado lógico, para que el borrado también llegue al iPhone en la próxima sincronización.

## Organización

Monolito modular con Spring Modulith (`backend/src/main/java/ec/kalo/`): un paquete por funcionalidad (`alimentos`,
`registro`, `peso`, `rutinas`, `ajustes`, `sincronizacion`, `seguridad` y `compartido`). Lo que no es `public` no se
puede usar desde otro módulo, y el test `ArquitecturaModularTests` falla si aparecen dependencias circulares.

## Uso de IA

Ver [`IA.md`](IA.md).
