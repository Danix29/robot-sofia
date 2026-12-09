# Robot con el Redmi A5 como cabeza

8 de diciembre de 2026. Misma base, batería, láser y cuello que la versión con Raspberry. Cambia la cabeza y quién piensa. Nada está probado todavía con piezas reales.

![Robot con el Redmi](planos/robot-redmi.png)

## 1. En resumen

| | Versión Redmi | Versión Raspberry |
|---|---|---|
| Coste por robot | **Unos 206 €** | Unos 406 € |
| Ojos | 58 mm cada uno, en una pantalla de 6,88" | 32 mm |
| Hablar, mirar, seguirte, mapa y volver a cargarse | Dentro del móvil, sin torre | Dentro de la Raspberry, sin torre |
| Claude y Gemini con la torre encendida | Sí | Sí |
| **Claude y Gemini con la torre apagada** | **El robot la enciende por la red.** Dentro del móvil, solo si supera una prueba | Sí, siempre |
| Interruptor real del micrófono | No | Sí |
| Duración estimada | Más de 10 h con cuatro celdas | Unas 8-10 h con seis |

**Sirve para tu casa, donde hay torre. Para una casa sin ordenador recomiendo la Raspberry**, porque allí no hay ordenador que encender.

## 2. Lo que sabemos de tu móvil

| Dato | Valor | De dónde sale |
|---|---|---|
| Tamaño y peso | 171,7 × 77,8 × 8,26 mm y 193 g. Otra página de Xiaomi da 173,3 × 79,4 mm y 198 g | Xiaomi. El hueco admite los dos |
| Pantalla | 6,88", 1640 × 720, hasta 120 Hz | Xiaomi |
| Procesador | Unisoc T7250 | Xiaomi |
| Memoria | 3 o 4 GB, según versión | Xiaomi |
| Sistema | Android 15 Go | Xiaomi |
| Sistema de 64 bits | Parece que sí, según dos fichas | Por confirmar en el tuyo |
| Conectar aparatos por USB | Una sola ficha dice que sí | No lo necesitamos |
| Dónde está el altavoz | Sin confirmar | La cabeza deja salir el sonido por los dos lados |

**Compruébalo en 5 minutos:**
1. **Ajustes → Información del teléfono:** apunta la RAM. La memoria «ampliada» no cuenta.
2. Pon un vídeo y localiza por qué lado sale el sonido.
3. Mídelo **sin funda**.
4. Mira que la batería no esté hinchada y que la pantalla no se levante.

## 3. Quién hace cada cosa

```
 CABEZA: Redmi A5                           BASE: ESP32
┌──────────────────────────────────┐  BLE  ┌─────────────────────────────┐
│ Ojos · oír · entender · hablar   │cifrado│ Ruedas, cuello y sensores   │
│ Cámara: encontrar personas       │◄─────►│ Reenvía el láser            │
│ Mapa, rutas y seguirte           │       │ FRENA por su cuenta         │
│ App, permisos y memoria          │       │ Corta la carga del móvil    │
└───────────────┬──────────────────┘       └─────────────────────────────┘
                │ wifi
                ▼
 1.º Torre encendida → 2.º la despierta → 3.º IA en el móvil, si pasa la prueba → 4.º órdenes sin IA
```

**La seguridad nunca depende del móvil.** Choques, escaleras, parada roja y pérdida de señal los resuelve la ESP32. Si la app se cierra, el robot se para.

## 4. Qué pasa en cada situación

| | Torre encendida | Torre apagada | Sin internet |
|---|---|---|---|
| «Sígueme», «ven a la cocina», «quieto» | Sí | Sí | Sí |
| Mapa, patrulla y cargarse | Sí | Sí | Sí |
| Hora, alarmas, temporizadores y notas | Sí | Sí | Sí |
| Preguntar a Claude o Gemini | Sí | Enciende la torre. Estimo en torno a un minuto la primera vez | Solo la IA local de la torre |
| Proyectos | Sí | Enciende la torre | No |
| Ojos y voz | Sí | Sí | Sí |

Mientras la torre arranca dice: «Dame un minuto, estoy despertando al ordenador». Si en 2 minutos no responde, guarda la pregunta y te avisa en la app.

## 5. La app, por partes

Dos aplicaciones. **Robot** hace todo el trabajo. **Guardián** es muy pequeña, apenas cambia, vigila a la otra, la reabre si se cierra y la actualiza.

| Parte | Cómo se hace | Memoria estimada con 3 GB / 4 GB |
|---|---|---|
| Ojos | Dibujo a 30 imágenes por segundo, siempre por delante del resto | 80 / 100 MB |
| Oír su nombre | Modelo pequeño propio, siempre activo | 30 / 30 MB |
| Entender | Vosk o sherpa-onnx en español, dentro del móvil. Con la torre, Whisper | 120 / 250 MB |
| Hablar | Voz de Android sin conexión, o Piper | 80 / 120 MB |
| Ver personas | Cámara frontal a 320 × 240 y 5 imágenes por segundo | 100 / 150 MB |
| Mapa y rutas | Programa en C++ con casillas de 5 cm | 40 / 60 MB |
| Permisos, memoria y resto | | 60 / 80 MB |
| **Total** | | **510 / 790 MB** |

- **Con 3 GB** no caben cómodamente las IA dentro del móvil: irían siempre por la torre.
- **Al encenderse:** la app se convierte en la pantalla de inicio. Android 15 no deja abrir la cámara ni el micrófono en segundo plano nada más arrancar, pero sí desde una pantalla visible.
- **Modo exclusivo:** se borra el móvil de fábrica y la app queda como dueña. Así no salen avisos, no se puede salir de ella y se actualiza sola. Hay que comprobar que Xiaomi lo permite en este modelo.
- **Cámara en el lateral:** tumbado, la cámara queda a un lado de la cara. La app corrige esos 8 cm para mirarte de frente.

## 6. Conexión con la base

**Bluetooth de bajo consumo, no cable.** Así el conector queda libre para cargar y no dependemos de que el móvil admita aparatos USB.

| Mensaje | Dirección | Veces por segundo |
|---|---|---|
| Velocidad y giro | Móvil → base | 20 |
| Posición del cuello | Móvil → base | 20 |
| Láser, un cuarto de vuelta cada vez | Base → móvil | 20 |
| Cuánto han girado las ruedas | Base → móvil | 20 |
| Batería | Base → móvil | 1 |
| Choque, escalera o parada | Base → móvil | Al momento |

- El láser necesita unos 3,6 kB por segundo. Espressif mide hasta unos 90 entre dos placas suyas; con un móvil será menos, pero sobra.
- Cada mensaje lleva número y hora. **Una orden vieja se descarta.**
- **Sin órdenes durante 0,2 s, frena.** Con cable eran 0,15; por Bluetooth hace falta algo más para que no dé tirones. Son 5 cm a velocidad máxima y 3 cerca de escaleras, más la frenada. Solo afecta si falla el móvil: los sensores de escalera frenan al instante.
- Emparejado con clave: ningún otro móvil puede mover el robot.
- El móvil usa el wifi de 5 GHz para no estorbar al Bluetooth.

**Conexiones nuevas en la ESP32:** los datos del láser entran por la 14, y el expansor controla la carga del móvil.

## 7. Claude y Gemini

**El problema:** ninguno de los dos publica su programa de consola para Android.

| Vía | Qué tal |
|---|---|
| **Torre encendida** | La buena: programas oficiales y tus cuentas |
| **Despertar la torre** | La normal en tu casa. Necesita la torre conectada por cable al router y con esa opción activada |
| Dentro del móvil | Experimento. Se instala Termux, Ubuntu dentro de él y Claude Code. No es oficial. Claude pide 4 GB |
| API de pago | Descartada: no quieres pagos aparte |

**Prueba para aceptar las IA dentro del móvil:** 48 h seguidas y 100 preguntas. Si una sola vez se cierra y no se recupera, se descarta. Gemini fue dudoso en Android, aunque un usuario cuenta que las versiones recientes le funcionan. Hay que probarlo.

## 8. Cuidar el móvil

- **Carga entre el 40 y el 75 %.** Lo decide la ESP32 cortando la corriente. Así la batería no vive al 100 %.
- **Calor:** la espalda del móvil queda al aire dentro de la cabeza, con rejillas. Si pasa de 42 °C baja el brillo y la cámara; a 45 °C deja de moverse.
- **Pantalla:** los ojos se mueven unos puntos cada minuto y de noche se apagan.
- **Si se queda colgado:** cortar la carga no lo reinicia, porque tiene batería propia. Arriba hay dos huecos para llegar a los botones.
- **Revisión mensual:** si la pantalla se separa del marco, la batería se está hinchando y hay que retirarlo.

## 9. Privacidad

- Se usa **borrado de fábrica, sin SIM y sin tu cuenta personal**. Para instalar la app no hace falta la tienda.
- El audio y el vídeo no salen de casa, igual que en la otra versión.
- **Aquí el micrófono solo se apaga por programa.** El botón corta la escucha y los ojos lo muestran en rojo, pero no es un corte eléctrico. Si eso te preocupa, es un motivo para elegir la Raspberry.
- Para la cámara, una tapa deslizante adhesiva de las de portátil.
- **Tus mensajes los sigue leyendo la app de tu móvil personal**, no este.

## 10. Actualizaciones

| Parte | Desde la app | Por cable | Vuelta atrás |
|---|---|---|---|
| Robot | Guardián la descarga y la instala | USB del Redmi | Se publica la anterior con un número mayor |
| Guardián | Igual, muy pocas veces | USB del Redmi | Igual |
| ESP32 | El móvil se lo manda por Bluetooth | Su USB, por la tapa trasera | Automática, guarda dos versiones |
| Modelos de voz y vista | Descarga y cambia | USB del Redmi | Conserva el anterior |
| Android | Se congela mientras funcione bien; parches a mano | Ajustes del móvil | No hay |

Las reglas son las del apartado 15.1 de [DISENO.md](DISENO.md): en su base, con batería y sin permiso para mover las ruedas.

## 11. Piezas

| Pieza | € |
|---|---|
| Redmi A5 | 0, ya lo tienes |
| Base completa: motores, láser, ESP32, sensores, cuello, plástico, tasas y envíos | unos 202 |
| Cable USB-C acodado y plano | 3, estimado |
| Transistor para cortar la carga | 0,99 |
| **Total** | **unos 206** |

Lleva cuatro celdas en vez de seis. La bandeja es la misma: se rellena el hueco con espuma.

## 12. Archivos para imprimir

Carpeta `impresion/4-CABEZA-REDMI-A5`: cinco piezas, unos 255 g con soportes y unas 18 h. El paquete para tu amigo es **robot-redmi.zip**.

**Imprime primero `prueba_marco_redmi`**, que son 8 g. Si el móvil entra con 1 mm de espuma alrededor, adelante con la cabeza.

## 13. Orden de pruebas

**Es la versión elegida para el primer robot. [TÚ]** La fase 1 tiene ya su [plan detallado](docs/superpowers/plans/2026-12-08-redmi-mesa.md).

| Fase | Qué se prueba | Se sigue si |
|---|---|---|
| **0. Hoy, 0 €** | Memoria, altavoz, medidas y estado del móvil | La batería está sana |
| **1. Mesa, 0 €** | Ojos, voz y cámara 8 h seguidas, midiendo calor y memoria | No se cierra y no pasa de 42 °C |
| **2. Bluetooth** | ESP32 y móvil con el láser simulado | Pierde menos de 1 de cada 1.000 mensajes |
| **3. Ruedas en alto** | Cerrar la app, apagar el Bluetooth y apagar el móvil | Frena siempre |
| **4. En el suelo** | Alfombras, mapa, seguirte y 20 vueltas a la base | 19 de 20 |
| **5. Escaleras** | Las 100 pruebas de borde | Cero fallos |
| **6. Modo exclusivo** | Borrado, 20 reinicios y una actualización estropeada a propósito | Se recupera solo |
| **7. IA en el móvil, opcional** | 48 h y 100 preguntas | Ningún cierre sin recuperarse |
| **8. Vida real** | Una semana | Sin incidentes |

## 14. Qué dijo el consejo

Codex, Gemini, Copilot y un asesor de Claude. Después, Codex y Gemini revisaron la solución sin saber de quién era cada opinión.

- **Veredicto:** el Redmi vale como cara, sentidos y navegación; las IA deben ir en la torre.
- **Por qué:** los programas oficiales no existen para Android y un montaje casero puede romperse con cada actualización.
- **Mayor riesgo:** que Android cierre la app por falta de memoria o por calor.
- **Dónde discrepan:** Gemini pondría un ordenador siempre encendido. Codex prefiere despertar la torre cuando haga falta. Copilot metería una placa Linux dentro del robot, que es casi la versión Raspberry.
- **Primer paso:** la prueba de 8 h en la mesa, sin gastar nada.
- **Qué cambiaría el veredicto:** que aparezca un programa oficial para Android, o que no tuvieras torre.

Esto contrasta ideas, no decide por ti: los modelos pueden coincidir y equivocarse.

**Fuentes:** [Xiaomi](https://www.mi.com/global/product/redmi-a5/specs/), [ficha con 64 bits](https://www.deviceinfo.app/devices/redmi/a5/), [límites de Android 15](https://developer.android.com/about/versions/15/behavior-changes-15), [modo exclusivo](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode), [velocidad del Bluetooth](https://docs.espressif.com/projects/esp-faq/en/latest/software-framework/bt/ble.html), [requisitos de Claude Code](https://code.claude.com/docs/en/setup), [Claude en Android, proyecto de la comunidad](https://github.com/awesome-termux/claude-code-android), [Gemini en Android](https://github.com/google-antigravity/antigravity-cli/issues/64).
