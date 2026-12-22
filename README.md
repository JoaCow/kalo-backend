# Kalo · Backend

Kalo es un contador de calorías con rutinas de gimnasio para iPhone. Registras lo que comes escaneando el código de
barras o la tabla nutricional, sigues tus macros y tu peso, y anotas tus series en el gimnasio. La app funciona sin
conexión y se sincroniza con este backend.

Este repositorio tiene **solo el backend** (Java + Spring Boot + PostgreSQL) y los documentos que pide la rúbrica del
proyecto grupal de Lenguaje de Programación 2. La app de iPhone (SwiftUI) vive en otro repositorio.

## Video de demostración

[![Recorrido por la app de Kalo en el simulador: inicio de sesión, Hoy, rutinas, progreso y perfil](docs/video/demo-kalo.gif)](docs/video/demo-kalo.mp4)

Recorrido en el simulador del iPhone 14 Pro, conectado a este backend y con datos ficticios: inicio de sesión, pantalla
Hoy, rutinas, músculos trabajados en la semana y perfil. [Ver el video en MP4](docs/video/demo-kalo.mp4).

## Estado frente a la rúbrica

| Criterio | Estado | Detalle |
| --- | --- | --- |
| 1. Base de datos | ✅ Hecho | 15 tablas relacionadas, con PK, FK, `CHECK`, `UNIQUE` e índices. [`bd/bd.sql`](bd/bd.sql) con semilla y [modelo ER](docs/modelo-er.md). |
| 2. Transacciones por REST | ✅ Hecho | `@RestController` bajo `/api/v1`, Controller → Service → Repository, DTO (`record`) y errores Problem Details. La sincronización guarda todo o nada en una sola transacción. |
| 3. Validación | ✅ Hecho | Bean Validation y reglas de negocio en el back, `CHECK` en la base y validación en los formularios de la app. |
| 4. SOAP | ✅ Hecho | Contrato WSDL y las operaciones `enviarLote` y `consultarCarga`. Ver "SOAP y carga masiva". |
| 5. Carga masiva | ✅ Hecho | Lotes de 1 a 5000 socios, cada uno en su transacción, con los errores por línea. |
| 6. Seguridad | ✅ Hecho | Login con JWT, contraseñas con BCrypt y roles `ADMIN` y `USUARIO`. Ver "Seguridad". |

### SOAP y carga masiva

SmartFit es un gimnasio **simulado** que envía sus socios por SOAP. El contrato está en `/ws/smartfit.wsdl` y las
peticiones van por `POST` a `/ws`, con la credencial en el encabezado del mensaje. Una fila inválida se rechaza con su
línea y su motivo, sin detener el resto del lote. La cédula es única, así que repetir un envío no duplica socios.

Con el backend encendido y la misma `KALO_SMARTFIT_CLAVE` en las dos terminales:

```bash
cd backend && ./demo-soap.sh
```

```bash
cd backend && ./carga-masiva-soap.py 10000
```

Mediciones en una MacBook Air M3, con el cliente, el backend y la base en la misma máquina:

| Prueba | Filas | Tiempo | Filas por segundo |
| --- | --- | --- | --- |
| De una en una | 10 000 | 15,20 s | 658 |
| Lotes de 1000 | 10 000 | 0,88 s | 11 400 |
| Lotes de 1000, con 2 % de filas inválidas | 50 000 | 3,40 s | 14 703 |

### Seguridad

- `POST /auth/registro` y `POST /auth/login` devuelven un JWT (HS256) que dura 7 días. Va en `Authorization: Bearer <token>`.
- Las contraseñas se guardan solo como hash BCrypt.
- Cada usuario ve solo sus datos: un id ajeno responde **404**.
- Los secretos se leen de variables de entorno y nunca están en el código. Por defecto el servidor solo escucha en `127.0.0.1`.

| Ruta | Sin token | `USUARIO` | `ADMIN` |
| --- | --- | --- | --- |
| `/auth/registro`, `/auth/login` | sí | sí | sí |
| `/admin/**` | 401 | 403 | sí |
| Las demás | 401 | solo sus datos | solo sus datos |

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
| `KALO_JWT_SECRETO` | Firma los tokens (32 bytes o más) | Al azar en local; obligatoria fuera de `127.0.0.1` |
| `KALO_ADMIN_USUARIO`, `KALO_ADMIN_CLAVE` | Crean el primer administrador | Ninguno |
| `KALO_SMARTFIT_CLAVE` | Credencial del servicio SOAP | Ninguna |

### 3. Pruebas

```bash
cd backend && ./mvnw test
```

Los tests de sincronización usan una base `kalo_tests` y se omiten si no existe (`createdb kalo_tests`).

### 4. Probar con Insomnia

Importa [`insomnia/kalo.json`](insomnia/kalo.json), inicia sesión y copia el token en la variable
`token` del entorno. Para SOAP, pon la credencial en `claveSmartfit`.

## Endpoints (`/api/v1`)

| Método | Ruta | Qué hace |
| --- | --- | --- |
| `POST` | `/auth/registro`, `/auth/login` | Crea una cuenta o inicia sesión, y devuelve el token. |
| `GET` | `/auth/yo` | Usuario del token. |
| `GET` | `/alimentos/{codigoBarras}` | Busca un producto en el catálogo propio y después en Open Food Facts. |
| `PUT` | `/alimentos/{codigoBarras}` | Guarda o reemplaza un producto del catálogo propio. |
| `POST` / `GET` / `PUT` / `DELETE` | `/comidas`, `/comidas?fecha=…`, `/comidas/{id}` | Registra, lista por día, edita y borra comidas. |
| `POST` / `GET` / `PUT` / `DELETE` | `/pesos`, `/pesos/{id}` | Registra, lista, edita y borra el peso corporal. |
| `POST` / `GET` / `PUT` / `DELETE` | `/rutinas`, `/rutinas/{id}` | Rutinas con sus ejercicios (relación 1:N). |
| `POST` | `/ejercicios/{id}/series` | Anota una serie hecha. |
| `GET` | `/ejercicios/{id}/progreso` | Historial del ejercicio y sugerencia del próximo peso. |
| `DELETE` | `/series/{id}` | Borra una serie. |
| `GET` / `PUT` | `/ajustes` | Meta y objetivos diarios. |
| `GET` | `/admin/usuarios`, `/admin/cargas`, `/admin/cargas/{id}`, `/admin/socios` | Consultas del administrador, paginadas. |
| `POST` | `/sincronizacion` | Sube los cambios del iPhone y baja los de la Mac, todo o nada. |

Los `DELETE` hacen borrado lógico, para que el borrado también llegue al iPhone en la próxima sincronización.

## Organización

Monolito modular con Spring Modulith (`backend/src/main/java/ec/kalo/`): un paquete por funcionalidad (`alimentos`,
`registro`, `peso`, `rutinas`, `ajustes`, `reconocimiento`, `sincronizacion`, `usuarios`, `seguridad`, `smartfit` y
`compartido`). Lo que no es `public` no se puede usar desde otro módulo, y el test `ArquitecturaModularTests` falla si aparecen dependencias circulares.

## Uso de IA

Ver [`IA.md`](IA.md).
