# Mando desde el móvil, ajustes del robot y emparejar con QR

## Para qué

El usuario quiere tres cosas:

- **Desde su otro móvil** (el S23, ya emparejado con Sofía como «móvil»): pedirle cosas al robot, mandarle hacer cosas y cambiar su configuración a distancia.
- **En el robot:** una pantalla de ajustes de verdad, no el menú de mantener 3 segundos.
- **Emparejar más fácil:** que se pueda escribir la dirección en vertical, o mejor, escanear un QR.

Pidió ejecutarlo ya, sin más preguntas. Las decisiones de este documento son mías.

## Qué se hace

1. **El PC enseña un QR al emparejar.** Junto al código de 6 cifras, el panel de Sofía muestra un QR con `sofia://emparejar?u=<dirección>&h=<huella>&c=<código>`. Se genera en el PC con `segno` (Python puro, sin internet).
2. **El robot lo escanea.** En la pantalla de emparejar hay un botón «Escanear QR» que abre la cámara trasera y lee el QR con ZXing (sin servicios de Google). Con el QR, la app:
   - pide la huella al PC y la compara con la del QR;
   - si coinciden, empareja sola con el código;
   - si no coinciden, para con «La huella no coincide: no sigas».

   La pantalla de emparejar y la de ajustes se pueden usar en vertical; los ojos siguen en horizontal.
3. **Ajustes del robot:** una pantalla completa, con filas grandes, que se abre manteniendo el dedo 3 s sobre los ojos:
   - estado: PC, versión, temperatura e imágenes por segundo;
   - micrófono y cámara, con interruptores;
   - brillo: automático, bajo, medio, alto o máximo;
   - buscar actualizaciones;
   - compartir el registro;
   - olvidar este PC;
   - salir;
   - volver a los ojos.
4. **Mando en el panel del móvil de Sofía**, en una sección «ROBOTS». Por cada robot muestra:
   - si está conectado, su cara actual, la temperatura, las imágenes por segundo, la versión y la batería;
   - **«Que diga…»**: el robot lo dice tal cual;
   - **«Pídele…»**: la petición se procesa como si se la dijeras al robot, y la respuesta sale por su altavoz;
   - **ajustes a distancia:** micrófono, cámara y brillo, más «Buscar actualización», que hace que el robot mire en GitHub y, si hay versión nueva y alguien tiene la app delante, la ofrezca.
5. **Protocolo:**
   - Nuevo control `settings`, del PC al robot: `{"t":"settings","mic":bool?,"camera":bool?,"brightness":"auto|bajo|medio|alto|max"?,"update":bool?}`.
   - El `health` del robot, cada 5 s, añade `face`, `temp_c`, `fps`, `version`, `battery`, `mic`, `camera` y `brightness`.
   - El PC guarda esos campos, solo los de la lista, y los enseña al móvil.

## Lo que no se hace

- **Fuera de casa no funciona todavía:** necesita Tailscale, la tarea 5 de la lista.
- Moverse: el robot aún no tiene cuerpo.
- Ver la cámara del robot desde el móvil (privacidad y ancho de banda); queda para después.
- Una app nativa para el S23: el panel web de Sofía ya está emparejado, funciona en cualquier móvil y no hay que instalar nada.

## Formas de hacerlo

1. **Ampliar el panel web del móvil que ya tiene Sofía.** Se elige esta: ya está emparejado y es seguro, y no requiere instalar nada en el S23.
2. Una app Android nueva para el S23: otra app que firmar, emparejar y mantener, para hacer lo mismo.
3. Que el móvil hable directamente con el robot: el robot tendría que abrir un servidor y emparejarse con cada móvil, y nos saltaríamos los permisos de Sofía.

## Seguridad

- Las órdenes del móvil pasan por Sofía, con el contexto restringido del móvil.
- `robot_ask` usa las herramientas permitidas al móvil (`PHONE_TOOLS`).
- `robot_say` tiene como mucho 300 caracteres.
- Los ajustes se validan uno a uno, y se ignora lo que no esté en la lista.
- El QR lleva el mismo código de un solo uso, que caduca a los 2 min, y la huella del certificado. Así, escanear es más seguro que comparar la huella a ojo.
