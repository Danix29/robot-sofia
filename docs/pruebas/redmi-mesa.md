# Prueba de mesa con el Redmi A5

Fase 1 de [REDMI.md](../../REDMI.md): el móvil en la mesa, sin ruedas, haciendo de cabeza de Sofía durante 8 horas. Cuesta 0 €.

En esta prueba contesta **la IA local del PC** (Sofía). Claude y Gemini llegan en el plan siguiente.

## 1. Preparar el móvil

1. Restablece el Redmi de fábrica. Sáltate la SIM y la cuenta de Google: no hacen falta.
2. Conéctalo a la misma wifi que el PC.
3. Pásale el APK. Está en `android\app\build\outputs\apk\debug\app-debug.apk`. Hay dos formas:
   - **Por cable.** En el móvil: Ajustes > Sobre el teléfono > toca 7 veces «Versión de MIUI/HyperOS». Después: Ajustes adicionales > Opciones de desarrollador > Depuración USB e **Instalar vía USB**. En el PC:

     ```powershell
     C:\Claude\.tools\android-sdk\platform-tools\adb.exe install -r C:\Claude\robot-sofia\android\app\build\outputs\apk\debug\app-debug.apk
     ```

     Xiaomi puede pedir una SIM y una cuenta Mi para activar «Instalar vía USB». Si lo pide, usa la otra forma.
   - **Copiándolo.** Conecta el cable, elige «Transferencia de archivos», copia el APK a Descargas y ábrelo desde la app Archivos. Android preguntará si permites instalar apps de esa fuente: di que sí.
4. En Ajustes > Batería, pon Sofía **sin restricciones**. Xiaomi cierra las apps que considera que gastan mucho.

## 2. Emparejar con el PC

1. En el PC: `.\run.ps1 --gui` dentro de `C:\Claude\voice_assistant`.
2. Dile **«empareja mi móvil»** y contesta «sí». Windows puede pedir permiso en el cortafuegos: acéptalo en redes privadas.
3. En el HUD del PC, pestaña **MÓVIL**, salen la dirección (`https://192.168.x.x:8766`), el código de 6 cifras y la huella.
4. Abre Sofía en el Redmi, da los permisos y escribe la dirección. Pulsa Buscar.
5. **Compara la huella** del móvil con la del PC. Si no es igual, no sigas: hay algo en medio.
6. Escribe el código. **Caduca a los 2 minutos.** Si sale «El emparejamiento está cerrado», pide otro en el PC.

Desde ese momento se conecta sola cada vez, también si el PC se reinicia.

## 3. Cómo se usa

| Quieres | Haces |
|---|---|
| Preguntar | «Sofía, …» desde donde estés |
| Hablar sin decir su nombre | Toca los ojos y habla |
| Que se calle | Toca los ojos, o di «Sofía» mientras habla |
| Menú | Mantén el dedo 3 segundos: micrófono, cámara, brillo, estado, compartir el registro, olvidar el PC y salir |
| Subir o bajar su voz | Teclas de volumen |

| Ves | Significa |
|---|---|
| Ojos azules | Te escucha |
| Aro claro alrededor, que crece con tu voz | Está grabando lo que dices |
| Ojos que miran arriba, a un lado | Espera la respuesta del PC |
| Ojos que se estiran al ritmo de la voz | Está hablando |
| Ojos naranjas | Algo ha fallado al preparar la escucha |
| Ojos grises | No llega al PC; lo sigue intentando sola |
| Barra roja | Micrófono apagado o quitado por Android |
| Punto blanco arriba | Cámara encendida |
| Ojos cerrados | Hace demasiado calor; sigue oyéndote |

**Si el PC cambia de certificado** vuelve sola a la pantalla de emparejar, con un aviso y la dirección ya escrita. Pasa al reinstalar Sofía y también cuando cambian las redes del PC: Sofía crea un certificado nuevo cada vez que cambian sus direcciones, y el adaptador de WSL suele cambiarla al reiniciar. El robot no puede distinguirlo de otro equipo que se hace pasar por el tuyo, así que compara la huella antes de poner el código.

**Si el PC cambia de dirección** (otra wifi, o el router le da otra IP), se queda en gris intentándolo. Menú > Olvidar este PC y emparéjalo con la nueva. Para que no pase, reserva en el router una IP fija para el PC.

**Quitar la app de la lista de recientes la apaga** hasta que la vuelvas a abrir. Para dejarla funcionando, sal con el botón de inicio o no la toques.

## 4. Lo que hay que anotar

| Prueba | Pasa si | Resultado |
|---|---|---|
| «Sofía, ¿qué hora es?» a 1 m, 10 veces | Contesta bien 9 | |
| Igual a 2 m, en silencio | 9 de 10 | |
| A 2 m con la tele | 6 de 10 | |
| Ojos tras el nombre, grabado en vídeo a cámara lenta | Menos de 0,3 s | |
| Interrumpirla hablando, 10 veces | 8 de 10 | |
| Apagar el portátil a media frase | Calla y se pone gris; al volver, se reconecta sola | |
| 8 h enchufado, con 5 preguntas por hora | Ningún cierre y nunca más de 42 °C | |
| 8 h sin decir su nombre | Se activa 1 vez como máximo | |
| La mirada te sigue al moverte de un lado a otro | Mira hacia ti, no al lado contrario | |
| Cerrar la tapa del portátil a media frase | Calla y se pone gris en menos de 10 s | |
| Reiniciar el PC | Vuelve sola o pide emparejar con el aviso del certificado | |
| Bajar la persiana y quitar el micrófono desde los ajustes rápidos de Android | Barra roja; no finge que escucha | |
| Recibir una llamada en el Redmi y colgar | Su voz sigue saliendo por el altavoz, no por el auricular | |

Al terminar: Menú > Compartir el registro, pásalo al PC y ejecuta:

```powershell
python -X utf8 C:\Claude\robot-sofia\herramientas\informe.py registro.csv
```

Pega aquí la tabla que sale. El registro guarda solo cómo está el móvil: nunca audio, texto ni imágenes.

## 5. Lo que ya se probó sin el Redmi

En un Android 15 simulado con la pantalla del Redmi (720 × 1640), contra el servidor real de Sofía con un asistente de prueba:

| Prueba | Resultado |
|---|---|
| Permisos, emparejar, código erróneo y caducado | Bien |
| «Sofía, ¿qué hora es?» metido por el micrófono, 8 veces seguidas | 8 de 8, sin activaciones falsas |
| Toque, menú, micro y cámara apagados y encendidos | Bien |
| Calor a 43, 46 y 39 °C | Brillo al 40 %; ojos dormidos y cámara apagada; vuelve sola |
| Cortar el PC a media frase | Calla al instante, gris, se reconecta en 7 s |
| PC que deja de contestar sin cerrar (prueba automática) | Lo nota en menos de 11 s; antes tardaba 30 |
| El PC la expulsa | Vuelve a la pantalla de emparejar |
| PC con otro certificado | No envía la clave; vuelve a emparejar con un aviso y la dirección escrita |

**No se pudo probar:** el micrófono y el altavoz reales, el eco en una habitación, la mirada siguiendo una cara de verdad (el simulador no tiene ninguna) y el calor real del móvil.

## 6. Primeras pruebas en el Redmi real

9 de diciembre de 2026, contra Sofía de verdad en el PC de casa:

| Prueba | Resultado |
|---|---|
| Instalar, dar permisos y emparejar | Bien. Ojo: Sofía espera el «sí» solo 25 s; si llega tarde, la pregunta caduca |
| «Sofía, ¿qué hora es?» a 1 m, primera vez | Contesta por el altavoz del Redmi |

## 7. Ojos de dibujo animado (9 de diciembre)

Instala **Sofia-robot-ojos** desde Descargas, encima de la que ya tienes: no hace falta volver a emparejar. Después mira esto:

| Prueba | Pasa si | Resultado |
|---|---|---|
| Reposo | Ojos azules con iris, brillos y cejas; miran alrededor con pequeños saltos | |
| «Sofía, …» | Pasan a verde y se abren; una onda abajo con tu voz | |
| Mientras piensa | Morado, mirando arriba a un lado, tres puntos abajo | |
| Mientras habla | Naranja, ojos sonrientes, onda al ritmo de la voz | |
| Ponte de pie delante, que la cámara te vea arriba | Las cejas se ven enteras | |
| Menú > Estado | Imágenes por segundo: 25 o más | |

## 8. Actualizaciones

9 de diciembre de 2026: la 0.3 firmada se instaló a mano, una sola vez, y al abrirla ofreció la 0.4 desde GitHub y se instaló bien en el Redmi. A partir de aquí, cada versión que se publique con `herramientas\publicar.ps1` aparece al abrir la app.
