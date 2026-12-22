# Declaración de uso de inteligencia artificial

## 1. Herramientas y versión

| | |
| --- | --- |
| Herramienta | **Claude Code** (pestaña Code de la app de escritorio de Claude, de Anthropic) |
| Modelo | **Claude Opus 5.5** (`claude-opus-5-5`) y, en la entrega final, **Claude Opus 5.6** (`claude-opus-5-6`) |
| Período | Diciembre de 2026 |
| Forma de trabajo | Una sesión "orquestadora" reparte el trabajo entre una sesión de Backend y otra de Frontend, y revisa el código de las dos antes de instalarlo |

## 2. Para qué la usé

- Generar el backend (módulos, servicios, repositorios, DTO, validación, manejo de errores y tests) y la app de iPhone.
- Diseñar la sincronización entre el iPhone y la Mac (todo o nada, conflictos por fecha de modificación, borrado lógico).
- Investigar fuentes confiables para sugerir objetivos de calorías y macros.
- Revisar la seguridad: clave fuera del código, que no se filtren datos de salud en los registros y versiones sin
  vulnerabilidades.
- Redactar la documentación (README, modelo ER, `bd.sql` y esta declaración).

## 3. Prompts principales (copiados tal como los escribí)

1. > Wi-Fi con clave

2. > Datos en el iPhone

3. > claro hay que hacer un apartado antes del inicio donde pones tus propios objetivos, la parte de las cifras por
   > donde podemos basarnos en fuentes confiables […]

4. > tu como orquestador tambien tienes la tarea de revisor de codigo que todo este bien, si tenemos fallo lo vuelves
   > a mandar a la sesion […]

5. > estoy agregando el galak pero no lo hace no se guarda nada

## 4. Qué generó la IA y qué decidí yo

**Lo generó la IA:** casi todo el código del backend y de la app, los tests y la documentación.

**Lo decidí yo:**

- La idea de Kalo y el stack: Swift nativo para el iPhone, Java con Spring Boot como monolito modular y PostgreSQL.
- Conectar el iPhone por Wi-Fi con una clave, y que la app funcione sin conexión (para usarla en el gimnasio).
- Basar los objetivos en fuentes científicas y rechazar un reparto de macros inventado.
- Registrar la comida sin pedir gramos, porque la mayoría de personas no sabe cuánto pesa lo que come.
- Priorizar la IA de reconocimiento de comida y dejar para después el login (JWT), que ya está terminado.

## 5. Errores de la IA que se detectaron y corrigieron

- **La comida no se guardaba (lo detecté yo al probar en el iPhone):** la pantalla de escanear usaba un repositorio
  en memoria en lugar del real, y se cerraba como si todo hubiera salido bien. Se corrigió y ahora, si pasa algo así,
  la app muestra un error en vez de perder datos en silencio.
- **Seguía pidiendo gramos:** pedí registrar sin gramos y la primera versión todavía los pedía. Se rehízo con un control
  deslizable (¼, ½, ¾ o todo el paquete).
- **Open Food Facts no devolvía el tamaño del envase:** faltaba pedir el campo `quantity`. Se corrigió en el backend.

## 6. Qué partes hice sin IA

- La idea, el alcance y las prioridades del proyecto.
- Probar la app a mano en mi iPhone y reportar cada fallo.
- Crear la clave del servidor en el Llavero de macOS.
- Las decisiones de la sección 4.
