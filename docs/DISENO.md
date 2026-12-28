# Robot Sofía: diseño completo, versión 3.4

Fecha: 8 de diciembre de 2026 · Estado: **propuesta, pendiente de tu aprobación**. No hay nada comprado ni construido. Las versiones anteriores están en [historico](historico/DISENO-v2-torre.md).

- **[TÚ]** = lo decidiste o lo pediste tú.
- **[YO]** = decisión mía para completar el diseño. Puedes cambiarla.
- **[DECIDE]** = falta tu respuesta; va escrita mi propuesta.
- **[MEDIR]** = nadie lo sabe todavía; hay una prueba prevista y una alternativa.

**Qué cambia:** el robot ya no necesita la torre ni el portátil para hablar, seguirte ni usar el mapa. Claude y Gemini responden los dos desde el propio robot. Todo se puede actualizar desde la app o por cable. Está preparado para casas con escaleras. Ya están hechos los archivos para imprimirlo. Cuesta unos 406 €, o unos 206 con tu Redmi A5 como cabeza ([REDMI.md](REDMI.md)). La lista completa está en [CAMBIOS.md](CAMBIOS.md) y la explicación de cada pieza, en [PIEZAS.md](PIEZAS.md).

**Lo que sigue necesitando:** wifi con internet para hablar con Claude y Gemini, y la torre o el portátil para los proyectos grandes o varios a la vez.

---

## 1. Qué es y para qué

Un robot doméstico de 22 cm de ancho y 26 de alto, con dos ojos luminosos, que habla, se mueve y sigue a quien se lo pide. Su uso principal es **hacer por voz lo que hoy haces escribiendo a Claude**: preguntar, pedir cosas y encargar proyectos. [TÚ]

| | Robot 1: «Sofía» | Robot 2 |
|---|---|---|
| Dónde | Tu casa | Otra casa, de varias plantas |
| Quién piensa | El propio robot; la torre ayuda si está encendida | El propio robot; tu torre ayuda si se autoriza |
| Cuentas de IA | Las tuyas, solo para ti | Las de quien lo use |
| Cuerpo y programa | Idénticos | Idénticos |

## 2. Objetivos, límites y fracaso

1. Hablar con Claude y Gemini y encargar proyectos por voz, sin pagar API. [TÚ]
2. Expresarse con los ojos al momento, aunque la respuesta tarde.
3. Distinguir a las personas por la voz, con una segunda forma de confirmar quién eres. [TÚ]
4. Seguir a quien lo pida, acudir a la habitación que le digas, hacer un mapa, patrullar y volver solo a cargarse. [TÚ]
5. Enviar respuestas, búsquedas, imágenes y proyectos a una web y a una app Android. [TÚ]
6. Leer y contestar correo, WhatsApp y redes sociales. [TÚ]
7. Llevar varios proyectos a la vez, pararlos durante días y retomarlos. [TÚ]
8. Al menos 8 h de uso normal. [TÚ]
9. Conversar, seguirte y usar el mapa **sin torre ni portátil**. [TÚ]

**No hará:** subir escaleras, abrir puertas, coger objetos, identificar caras, comprar, ni vigilar a un niño.

**Sería un fracaso si:** hace daño a un niño; escucha o graba sin que se note; presume de haber hecho algo que no hizo; genera un cobro; mezcla los datos de las dos casas; o tarda tanto que prefieres el teclado.

## 3. Cómo se usa

| Dices o pasa | Hace |
|---|---|
| «Sofía, ¿por qué…?» | Los ojos reaccionan; contesta la IA que toque en voz alta y deja la respuesta completa en la app |
| «Hazme una web para los gastos» | Pregunta lo imprescindible, trabaja solo y avisa al terminar |
| «¿Cómo van los proyectos?» mientras trabaja en tres | Te resume cada uno sin pararlos |
| «Sigue con la web de los gastos», dos semanas después | Te recuerda dónde lo dejasteis y continúa |
| «Pregúntaselo a Claude» | Responde Claude, también con la torre apagada. Igual con Gemini |
| «Que lo revisen los dos» | Pregunta a Claude y a Gemini y te dice en qué coinciden y en qué no |
| «¿Quién me ha escrito?» | Resume correo, WhatsApp y redes |
| «Contéstale que llego a las ocho» | Te lee el mensaje, dices «sí» y lo envía |
| «Sofía, ven a la cocina» | Va a la cocina. También con un botón en la app o la web |
| «Pon música en el salón» | La envía al altavoz o la tele del salón |
| «¿Qué es esto?» enseñándole algo | Hace una foto y dice lo que ve |
| «Sígueme» / «Quieto» | Te sigue a 1 m; cualquiera puede pararlo |
| «Buenas noches» | Va a su base, se duerme y apaga tu habitación |

## 4. Reglas de comportamiento

| Tema | Regla |
|---|---|
| Escuchar | Solo atiende después de oír su nombre. El audio se convierte en texto en el robot o en la torre, nunca fuera de casa |
| Seguir la charla | Escucha 8 s más tras responder |
| Interrumpir | Si dices su nombre mientras habla, se calla. Al principio, solo con un botón (apartado 10) |
| Carácter | Cercano, breve, con algo de humor; nunca finge ser una persona |
| Idiomas | Español e inglés |
| Hablar sin que le pregunten | Alarmas, proyecto terminado, permiso pendiente, servidor caído o atascado |
| Noche | La activas tú con la voz. Va a la base y solo suenan alarmas. Termina con «buenos días» o al parar una alarma |
| Seguir | A quien lo pida; nunca a un reflejo. Si lo piden dos, a la última persona, salvo que la primera seas tú [YO] |
| Pararlo | Mientras se mueve, «quieto» o «para» funcionan sin decir su nombre y con cualquier voz. Para poder oírte, se detiene antes de hablar [YO] |
| Varios aparatos oyen «Sofía» | Contesta solo el que mejor te oye [YO] |
| Niños | No viven en casa. Cuando vengan, «hay niños» o un botón lo deja **quieto en su base**: habla y cuenta cuentos, pero no se mueve hasta que tú lo digas. Sin ordenadores, proyectos, mensajes ni compras [TÚ que se pueda guardar; YO la forma] |
| Visitas | Cosas sencillas; no guarda su voz |
| Cosas privadas | Solo contigo identificado; si detecta más gente, pregunta antes de leerlas |
| Cámara | El vídeo no sale de casa. Una foto va a una IA externa solo si lo pides |
| Patrulla | Solo si la pides; las fotos se borran a los 7 días |
| Límite agotado | Lo dice y pasa a otra IA. **Nunca activa un pago** |

### 4.1 Qué hace solo y qué te pregunta

Pediste que sea autónomo. [TÚ] El reparto es [YO]:

| Color | Qué pasa | Ejemplos |
|---|---|---|
| **Verde: lo hace** | Ni pregunta ni interrumpe | Buscar, leer, crear, cambiar y borrar **dentro del proyecto**; instalar lo que el proyecto necesite en su espacio aislado; probar; guardar versiones; luces, música y tele; moverse; preparar borradores |
| **Ámbar: lo hace y te avisa** | Queda en la app con «deshacer» | Subir a un repositorio privado tuyo; abrir programas o archivos en tu PC; mover archivos a una papelera; cambiar recordatorios y calendario |
| **Rojo: pregunta** | No sigue con esa parte sin tu sí | Enviar algo a otra persona; publicar; borrar sin vuelta atrás fuera del proyecto; apagar equipos; instalar en el sistema; cambiar seguridad |
| **Nunca** | Ni con permiso | Pagar, escribir contraseñas o activar cobros |

- Las preguntas rojas **no paran lo demás**: sigue con lo que pueda y las junta en un solo aviso.
- «Para esto no me preguntes más» crea un permiso fijo para esa acción y ese proyecto. Los ves y los quitas en la app. Publicar, enviar mensajes, borrar sin vuelta atrás y cambiar la seguridad se preguntan siempre.
- Al empezar un proyecto grande te enseña el plan una vez. Con tu sí, trabaja hasta el final.

### 4.2 Si no reconoce bien tu voz

Cuatro formas de confirmar que eres tú [TÚ]:

1. **App:** aviso «¿eres tú?» y tu huella.
2. **Web:** un botón en un navegador que ya hayas autorizado.
3. **PIN:** 6 cifras que eliges tú y escribes en la app o en la web. Sirve cuando no puedes usar la huella. Tras 5 fallos se bloquea 15 min y te avisa. [TÚ el PIN; YO las cifras]
4. **Contraseña hablada:** una frase que eliges tú.

La frase te identifica durante 10 min. Tras 3 fallos se bloquea hasta confirmar con el móvil. Como alguien puede oírla, **sirve para charlar, encargar proyectos y leer tus cosas, pero lo rojo necesita tu voz bien reconocida, la huella, el PIN o la web autorizada**. [YO] El PIN se escribe, nunca se dice en voz alta. Si hay gente delante, la app puede mostrarte 4 cifras de un solo uso para decirlas en voz alta. Caducan al minuto y admiten 3 intentos.

Publicar, borrar sin vuelta atrás, apagar equipos, instalar en el sistema, cambiar la seguridad y volver a una versión anterior se confirman siempre con huella, PIN o web autorizada, aunque te reconozca la voz. [YO]

### 4.3 Quién puede hacer qué

| | Tú | Adulto de casa | Niño | Visita o voz desconocida |
|---|---|---|---|---|
| Hora, tiempo, música, luces, tele | Sí | Sí | Sí | Sí |
| «Ven», «sígueme», «quieto» | Sí | Sí | Solo «quieto» | Sí |
| Notas y recordatorios propios | Sí | Sí | Sí | No |
| Gemini, Claude y proyectos | Con tus cuentas | Solo con cuenta propia | No | No |
| Charla con la IA local, con la torre encendida | Sí | Sí | Modo infantil | Limitada |
| Mensajes, ordenadores | Sí | No | No | No |
| Patrullar, fotos, mapa | Sí | Si lo autorizas | No | No |
| Añadir o quitar personas | Sí | No | No | No |

Si duda entre dos voces, aplica los permisos más bajos.

### 4.4 Memoria

- **Proyectos: para siempre**, hasta que los borres. Cada uno guarda sus archivos con todas las versiones y un resumen que se actualiza solo: objetivo, decisiones y por qué, qué está hecho, qué falta y qué falló. Al retomarlo, cualquier IA lee ese resumen, aunque lo empezara otra. [TÚ el objetivo; YO la forma]
- **Conversaciones:** se guardan en el robot sin caducidad, con copia en la torre, y puedes preguntar «¿qué me dijiste de…?». Cada persona ve solo las suyas; tú ves además las de los niños. Se borran por día, por tema o todas. [YO: antes eran 90 días]
- **Datos personales:** solo lo que le pidas recordar.

## 5. Aspecto

Blanco mate, detalles oscuros, redondeado, dos ojos sobre negro y sin boca. [TÚ] Cada ojo es una pantalla redonda de 32 mm.

| Con Raspberry | Con el Redmi A5 |
|---|---|
| ![Robot con Raspberry](../planos/robot-raspberry.png) | ![Robot con Redmi](../planos/robot-redmi.png) |

Despieces: [Raspberry](../planos/despiece-raspberry.png) y [Redmi](../planos/despiece-redmi.png).

**22 cm de ancho y 26 de alto, el máximo que aceptaste. [TÚ]** Unos 2 kg. Redondo para girar sin enganchar esquinas.

| Estado | Ojos |
|---|---|
| Oye su nombre | Se abren |
| Escucha | Grandes, con un borde que late con tu voz |
| Piensa | Miran arriba y a un lado |
| Habla | Se mueven al ritmo de la voz |
| Trabaja en proyectos | Entrecerrados, con un punto por cada proyecto activo |
| Necesita tu permiso | Uno parpadea en ámbar |
| No ha entendido | Uno más alto que otro |
| Contento | Curvados hacia arriba |
| Algo ha fallado | Inclinados, ámbar |
| Batería baja | Medio cerrados |
| Micrófono apagado | Barra roja fija |
| Cámara en uso | Punto blanco fijo |
| Sin internet | Grises |
| Dormido | Dos líneas tenues y luego apagados |

Deben reaccionar en menos de 0,3 s a su nombre, sin depender de la torre ni de internet.

## 6. Cuánto cuesta

### 6.1 Lista por robot

Precios con IVA vistos el 7 y el 8 de diciembre de 2026, salvo los marcados como estimados. Qué hace cada pieza y por qué no una más barata: [PIEZAS.md](PIEZAS.md).

| Pieza | Para qué | € | Dónde |
|---|---|---|---|
| **Raspberry Pi 5 de 4 GB** | Pensar sin la torre, con Claude y Gemini | 130,95 | Tiendatec |
| Disipadores | Que no se caliente | 3,95 | Tiendatec |
| Tarjeta microSD de 64 GB | Su disco, con sitio para dos versiones de todo | 22,99 | PcComponentes |
| Cámara OV5647 y cable para la Pi 5 | Ver | 12,90 | Tiendatec |
| Dos pantallas redondas de 1,28" | Ojos | 11,30 | ElectroHobby |
| Dos micrófonos INMP441 | Oír | 4,98 | ElectroHobby |
| **Amplificador y altavoz de 3 W** | Hablar | 4,63 | ElectroHobby |
| Dos servos MG90S metálicos | Mirar arriba, abajo y a los lados | 6,90 | ElectroHobby |
| Una placa ESP32 | Ruedas y seguridad | 5,90 | ElectroHobby |
| Expansor de 16 conexiones | La ESP32 no tiene suficientes | 3,00 | Estimado |
| Control de motores DRV8833 | Da fuerza a los motores | 1,39 | ElectroHobby |
| Reductor de 5 V y 5 A | Alimenta la Raspberry, la ESP32 y el láser | 2,49 | ElectroHobby |
| Medidor INA3221 | Saber la batería y si un motor se atasca | 2,99 | ElectroHobby |
| Sensores de movimiento, cristal y choque | Seguridad | 6,98 | ElectroHobby |
| Seis sensores de desnivel VL53L0X | No caerse por una escalera | 9,54 | AliExpress |
| Botón de parada y dos interruptores | Parar, silenciar, apagar | 2,48 | ElectroHobby |
| Dos motores con codificador y rueda de 80 mm | Moverse | 29,16 | AliExpress |
| Tornillo M5, arandelas y eje | Para la rueda giratoria, que se imprime | 1,00 | Ferretería, estimado |
| Láser LDS02RR y su adaptador | Mapa | 25,67 | LaskaKit, República Checa |
| Seis celdas Samsung 35E | Energía | 19,14 | Batterybro |
| Cargador USB-C, protección, fusible, lengüetas y sonda | Cargarla y que sea segura | 11,89 | Cargador, 3,89 en AliExpress; el resto, estimado |
| Contactos de la base de carga | Cargarse solo | 3,40 | ElectroHobby |
| Placas, cables, conectores y fusible | Unirlo todo | 8,00 | Estimado |
| Tornillos e insertos | Montaje | 5,00 | Estimado |
| Plástico y luz de la impresión | Cuerpo y base | 20,00 | Estimado |
| Tasas de importación de tres tipos de artículo | Compras a China | 18,15 | Calculado |
| Envíos, agrupando un pedido por tienda | Cinco tiendas | 30,80 | Estimados: LaskaKit 9, Batterybro 6 y Tiendatec 5 |
| **Total** | | **unos 406** | |

**Los dos robots con Raspberry: unos 811 €.** Uno con Raspberry y otro con el Redmi: unos 612 €. Reserva otros 25 € por robot para roturas y errores. Herramientas: 22,48 € una sola vez, o nada si te las prestan. Servicios mensuales nuevos: 0 €.

Si compras por fases, algunas tiendas cobrarán el envío más de una vez. Para evitarlo, pide lo barato de ElectroHobby de una vez.

**Tasas:** la UE cobra 3 € por tipo de artículo en paquetes de fuera y, desde noviembre, otros 2 € de gestión. Con IVA calculo 6,05 € por tipo.

### 6.2 Cómo bajarlo

**A 100 € no se llega con un robot que piense solo.** La memoria se ha encarecido mucho este año y arrastra a todas las placas.

| Si… | Ahorras | Pega |
|---|---|---|
| Eliges la Raspberry de 2 GB | 39,00 € | Claude solo respondería con la torre encendida y la memoria iría justa |
| Tu amigo no te cobra el plástico ni la luz | 20,00 € | |
| Tienes una microSD de 64 GB en buen estado; mira en tus móviles viejos | 22,99 € | Las muy usadas fallan antes |
| **Todo menos la Raspberry de 2 GB** | **Queda en unos 363 €** | |
| **Todo** | **Queda en unos 324 €** | |

**Tarjeta de rescate:** sirve una de 16 GB, 5,49 €, o una que tengas. No está en el total; la recomiendo sobre todo para el segundo robot.

**Con tu Redmi A5** en lugar de la Raspberry, las pantallas, la cámara, los micrófonos y el altavoz, baja a unos 206 €. Se mueve, te sigue y usa el mapa sin torre, pero para hablar con Claude y Gemini tiene que encenderla. Todo el detalle: [REDMI.md](REDMI.md).

---

## 7. Formas de hacerlo que comparamos

| | A. Piensa el robot | B. Piensa la torre (versión 2) | C. Aspirador usado con cabeza |
|---|---|---|---|
| Coste por robot | unos 406 € | unos 237 € | unos 300-350 €, estimado con Raspberry |
| Tamaño | 22 cm | 22 cm | **35 cm de ancho** |
| Con la torre apagada | **Habla, te sigue y usa el mapa** | Casi nada | Habla y se mueve |
| Segundo robot | No necesita ordenador | Necesita otro ordenador | No necesita ordenador |

**Propongo la A**, que es la que cumple lo que has pedido. [TÚ el requisito] La C queda como plan de rescate si fallan las alfombras o la carga, y se decidiría contigo por el tamaño.

**Navegación:** un programa propio y ligero que reutiliza bibliotecas libres de mapas, en lugar del conjunto completo de ROS 2. [YO] Gasta menos memoria y batería, y deja sitio para la voz, la vista y las IA. Queda como plan B.

**App:** una web y una APK pequeña que la muestra y añade avisos, huella, PIN y lectura de notificaciones. [YO]

### 7.1 Qué ha dicho el consejo

**Segunda revisión, 8 de diciembre de 2026.** Codex y Gemini han participado como voces independientes, junto a un asesor de Claude. Codex y Claude leyeron los documentos completos; Gemini, los apartados de programa, cuentas, app y privacidad. Después, Codex y Gemini revisaron la solución sin saber de quién era cada opinión. Nadie ha probado piezas reales.

| Punto | Qué dijeron | Qué hago |
|---|---|---|
| Raspberry, móvil o mezcla de los dos | **Los tres eligen la Raspberry completa.** La mezcla solo ahorra unos 36 € y añade una batería vieja y otro aparato que mantener | Raspberry. Tus móviles se aprovechan de otra forma (apartado 9.7) |
| Corriente compartida entre cerebro y motores | Los tres la ven sin margen. Codex y Gemini la separarían desde el principio | **Corregido en la 3.4:** batería propia que da la corriente de sobra |
| Batería de celdas: dos o tres grupos en serie | El asesor de Claude y Gemini, dos. Codex prefería tres y duda de la fuerza de los motores; Copilot también la ve justa | Dos, y se comprueba con los motores antes de imprimir el cuerpo |
| Conexiones de la ESP32 | No había suficientes sin usar las que condicionan el arranque | **Corregido:** expansor de 2 € y tabla de conexiones en el 9.8 |
| Altura de la base | La batería dejaba 1,5 mm sobre los motores | **Corregido:** la base sube 5 mm y la cabeza baja 5 |
| Frenada ante un escalón | Demasiado justa a 0,3 m/s | **Corregido:** más despacio y, desde la 3.3, seis sensores en vez de cuatro |
| Parada roja | Solo cortaba las ruedas | **Corregido:** corta también el cuello y se queda pulsada |
| Pérdida de señal | 0,3 s son 9 cm sin frenar | **Corregido:** 0,15 s |
| Tarjeta de 16 GB | No cabe con dos versiones de cada cosa | **Corregido:** 64 GB |
| Hablar mientras se mueve | No oiría «quieto» | **Corregido:** se para para hablar hasta tener el filtro de eco |
| Memoria | Gemini subiría a 8 GB, que cuestan 77 € más | 4 GB, midiéndolo gratis antes. Claude y Gemini trabajan por turnos |
| Confirmar mensajes | Gemini pediría huella para enviar; Codex cree que sería demasiado molesto | Basta tu voz bien reconocida. Puedes exigir huella en Ajustes |
| Orden de trabajo | El asesor de Claude probaría antes si cruza tus alfombras | **Cambiado:** la prueba con motores va antes que la Raspberry |

**De la primera revisión** quedan la batería cerrada, los servos metálicos, el láser, la rueda de 40 mm y los micrófonos con interruptor.

## 8. Arquitectura

```
 ROBOT (funciona solo)                              AYUDA OPCIONAL
┌────────────────────────────────────┐            ┌──────────────────────────────┐
│ Cabeza: Raspberry Pi 5             │   wifi     │ Torre (Ubuntu)               │
│   oír, entender, hablar, ojos      │  cifrado   │   proyectos, cada uno aislado│
│   ver personas, mapa y rutas       │◄──────────►│   IA local · voz más precisa │
│   Claude · Gemini · web · memoria  │            │   copia de seguridad         │
│        │ cable                     │            └──────────────────────────────┘
│ Base: una ESP32                    │
│   ruedas, sensores, cuello, frenar │◄───────────► Internet: Claude y Gemini
└────────────────────────────────────┘◄───────────► Móvil y web, por red privada
```

**La seguridad no depende de la Raspberry ni del wifi.** Choques, bordes y botón los resuelve la ESP32. Si deja de recibir órdenes durante 0,15 s, frena.

| | Torre apagada | Torre encendida | Sin internet |
|---|---|---|---|
| Ojos, botones, parada y alarmas | Sí | Sí | Sí |
| Órdenes conocidas: hora, temporizador, notas, «ven», «quieto» | Sí | Sí | Sí |
| Preguntar y conversar | **Sí, con Claude y Gemini** | Sí, con todas | Solo con la torre, IA local |
| Seguir, mapa, patrulla y cargarse | **Sí** | Sí | Sí |
| App y web | Sí | Sí | Dentro de casa |
| Entender con ruido | Peor | Mejor | Igual, según la torre |
| Proyectos | Uno pequeño en el robot, solo si está quieto y cargándose [MEDIR]; para los grandes enciende la torre | Varios a la vez | No |

**Encender la torre:** si pides un proyecto grande y está apagada, el robot la enciende por la red. Hay que activar esa opción en la torre. [MEDIR] Si no puede, guarda el encargo y te avisa.

## 9. Piezas y montaje

### 9.1 Cabeza
- **Raspberry Pi 5 de 4 GB** con todo lo que habla, ve y piensa. Va en la cabeza para usar cables cortos y alejarla de la batería, con ranuras de ventilación. [MEDIR] Si pasa de 75 °C, se añade un ventilador de 2,95 €.
- **Altavoz propio de 3 W:** toda la voz sale del robot. [TÚ] La música sigue saliendo por tus altavoces.
- **Dos pantallas redondas de 1,28 pulgadas**, una por ojo, de 32 mm. Elegidas porque pediste la opción más grande y nítida a un precio parecido. [TÚ] Comparadas con una sola de 2,8", los ojos son casi un 50 % más grandes, tienen más puntos por centímetro y cuestan unos 3 € menos contando el envío. No pueden enseñar texto: eso va a la app.
- **Cuello con dos servos:** arriba y abajo, de −10° a +35°, y a los lados, 70° hacia cada uno. [TÚ] Más allá gira el cuerpo. Lleva topes y una unión que patina si alguien fuerza la cabeza.
- La cabeza se equilibra sobre su eje para que el servo no la sostenga a pulso.
- **Cámara** con tapa deslizante física. **Silencio:** interruptor que corta la corriente de los micrófonos.

**Memoria:** el consejo estimó entre 1,1 y 1,5 GB con voz, vista, mapa y Gemini a la vez. Claude usó unos 240 MB al contestar en tu portátil con una configuración ligera, y hasta 373 con la tuya de siempre. Juntos rondan los 2 GB con holgura: en la Raspberry de 2 GB no habría margen y en la de 4 sobra cerca de la mitad. Además, 4 GB es lo que pide oficialmente Claude Code.

### 9.2 Base
- Motores JGA25-370 de 12 V y 170 rpm, alimentados directamente por la batería, de 6,6 a 8,4 V, con ruedas de 80 mm.
- **Tres puntos de apoyo:** las dos ruedas motrices en el centro y una giratoria de 40 mm detrás, que también se imprime. Cuatro patines curvos, junto a los sensores de desnivel, quedan a 8 mm del suelo y solo tocan si el robot se inclina.
- **Reparto del peso:** la batería, el láser, el cuello y la cabeza van retrasados 12 mm o más respecto al eje.
- **Velocidad máxima 0,25 m/s.** Baja a 0,15 a menos de 1 m de una escalera, cerca de personas, en el primer paseo y siempre que dude de dónde está. Es lento: te alcanza cuando te paras.
- **El láser mide 108 × 87 × 54 mm**, más de lo que había supuesto. Se cuelga de la tapa, con parte del cuerpo hacia dentro, y la base queda más baja que antes.
- El láser va entre la base y la cabeza, sobre tres pilares, donde no pueda tocarse la parte giratoria con un dedo de 8 mm.

### 9.3 Seguridad

| Riesgo | Protección |
|---|---|
| Choque | Parachoques blando con tres interruptores; poca velocidad y poco peso |
| Escalera | Seis sensores que miden la distancia al suelo: dos delante, dos en diagonal y dos detrás. Además, 30 cm de zona prohibida en el mapa (apartado 13.1) |
| Espejos y cristales | Dos sensores de ultrasonidos, parachoques y zonas prohibidas en el mapa |
| Meterse bajo un mueble | Zonas marcadas en el primer paseo; prueba obligatoria en la fase 4 |
| Lo levantan o vuelca | Sensor de movimiento: para las ruedas. Lo pesado va abajo |
| **Se cuelga la Raspberry** | La ESP32 empieza a frenar a los 0,15 s. Recupera la segunda protección que perdió la versión 2 |
| Se cuelga la ESP32 | Se reinicia y, mientras, los motores quedan apagados |
| Motor atascado | Se corta al medir demasiada corriente |
| Parada manual | Botón rojo que **corta la corriente de las ruedas y del cuello**, se queda pulsado y no depende del programa |
| Dedos y pelo | Ruedas y cuello cubiertos, con 4 mm de holgura como máximo; nada se suelta sin herramienta |

Tras un choque o un borde retrocede como máximo 10 cm, despacio. Tras tres paradas en un minuto, espera a una persona. Si un sensor de seguridad falla, no se mueve.

### 9.4 Batería y carga
- **Seis celdas Samsung 35E montadas por ti.** [TÚ] Cómo se conecta, se suelda y se prueba: **[BATERIA.md](BATERIA.md)**.
- **Objetivo: 8 h. [TÚ]** Las celdas, el cargador y la protección cuestan unos 34 €, frente a los 66 de la batería cerrada. La cerrada era por los niños y por evitarte soldar litio; ya no hace falta.
- **Carga por USB-C** con un cable normal. [TÚ]
- **Base de carga:** dos contactos a 5 V y 2 A que solo se activan al detectar el robot, con fusible.

| Uso | Consumo estimado | Duración |
|---|---|---|
| Normal: 10 % moviéndose, 40 % atento, 50 % en reposo | 5,7 W | unas 8 h y media nueva; unas 7 cuando se desgaste un 20 % |
| Siguiéndote sin parar | 13 W | unas 4 h |

Cuento con 58 Wh útiles y que vuelva a la base al 15 %. Reponer un día de uso lleva de 7 a 8 h con el robot dormido.

**Qué falta comprobar [MEDIR]**
1. Que los motores, que son de 12 V, suban a tus alfombras con 6,6 V. Se prueba en la fase 1b.
2. Que la Raspberry no se reinicie al enchufar el cargador ni al bloquear las ruedas.

**Si los motores se quedan cortos:** motores de 6 V o tres grupos de celdas en serie, con otro cargador y otro control.

### 9.5 Impresión
La impresora es de tu amigo. [TÚ] **Los archivos están hechos:** un paquete para la versión Raspberry y otro para la Redmi, en la carpeta [impresion](../impresion). El mensaje para enviárselos está en [ENCARGO_IMPRESION.md](ENCARGO_IMPRESION.md). Son unas 47 piezas, 1,1 kg y unas 83 h a velocidad moderada.

El modelo se comprobó en el ordenador: ninguna pieza choca con otra ni con los componentes, tampoco al inclinar la cabeza o girar la rueda trasera, y todas pasan por un laminador real. **Eso no garantiza que encajen las piezas que compres:** por eso hay cuatro de prueba que se imprimen primero. Los planos editables están en `cad`.

### 9.6 ¿Es estable?

Calculado con las piezas reales del modelo y el peso publicado o estimado de cada componente. Se repite con el robot montado en la fase 3.

| Comprobación | Versión 3 | Raspberry | Redmi |
|---|---|---|---|
| Inclinación a la que vuelca, en la peor dirección | 23° | **37°** | **36°** |
| Empuje en lo alto de la cabeza que lo vuelca | unos 350 g de fuerza | **unos 560 g** | **unos 590 g** |
| Frenada a la que cabecea. Hacen falta 0,5 m/s² cerca de escaleras y 0,7 a toda velocidad | 0,3 | **0,96** | **0,75**, más justa |
| Peso total | | 2,1 kg | 2,2 kg |

**El fallo estaba en la versión 3:** con un solo apoyo detrás, volcaba en diagonal con poca fuerza. Lo corrigen los cuatro patines y llevar peso hacia atrás, casi sin coste.

**Límite que queda:** si alguien tira de la cabeza o se apoya en ella, puede volcarlo. Al inclinarse más de 20°, corta los motores. Poner un lastre ayudaría poco y lo haría más pesado en un golpe.

**En lo demás:**
- **Programa:** con 4 GB queda memoria libre, y si la Raspberry se cuelga, la ESP32 frena.
- **Corriente:** las celdas dan mucho más de lo que pide el robot. El límite está ahora en el control de los motores, 1,5 A por rueda según su fabricante.

### 9.7 Qué hacer con tus móviles viejos [YO]

1. **Prueba gratis en la fase 0:** el Galaxy A52 hace de cara en la mesa. Tiene 6 u 8 GB de RAM y llegó a Android 14, según las fichas que vi.
2. **El Redmi A5 como cabeza de un segundo robot:** [REDMI.md](REDMI.md).
3. **Oídos en otras habitaciones:** uno enchufado en la cocina o el dormitorio escucha «Sofía, ven» y el robot sabe adónde ir. Cuesta 0 €. Solo los que tengan la batería sana.
4. **Recambio:** si la cabeza se avería, uno puede hacer de cara mientras la arreglas.

### 9.8 Conexiones de la ESP32

Comprobado sobre el papel; se repite con la placa en la mano.

| Uso | Conexiones |
|---|---|
| Motores | 16, 17, 25 y 26 |
| Codificadores, con resistencias externas | 34, 35, 36 y 39 |
| Servos del cuello | 13 y 27 |
| Sensores de desnivel, movimiento, medidor y expansor | 21 y 22 |
| Ultrasonidos: un disparo común y dos ecos con divisor de tensión | 23, 32 y 33 |
| Parachoques, en un circuito que se abre al chocar o al romperse el cable | 4 |
| Permiso de los motores | 18 |
| Giro del láser | 19 |
| **Sin usar, porque condicionan el arranque** | 0, 2, 5, 12 y 15 |

- El expansor enciende los seis sensores de desnivel uno a uno y dice qué lado del parachoques ha tocado.
- **Los motores necesitan dos permisos:** el de la ESP32 y el de la Raspberry. Sin los dos, unas resistencias los mantienen apagados, también al arrancar y al actualizar.

## 10. Voz

1. El robot oye su nombre. Los ojos reaccionan; si se movía, frena.
2. **Él mismo** convierte la frase en texto e identifica a la persona. Si la torre está encendida, usa su versión más precisa.
3. Las órdenes conocidas se cumplen sin IA. El resto va a la IA que toque.
4. Empieza a hablar con la primera frase, por su altavoz.

**«Sofía» todavía no está entrenada de verdad.** Hay un primer modelo en el PC, hecho solo con voces artificiales; falta tu voz. Como el robot lleva ahora un ordenador con Linux, en principio sirve el mismo modelo para el PC y para él. El segundo robot necesitará el suyo, con un nombre de tres sílabas o más que no se parezca a «Sofía».

**Añadir a alguien:** lo pides tú, lo confirmas en la app y esa persona lee 12 frases. Se guardan números que describen la voz, no grabaciones.

| | Objetivo [MEDIR] |
|---|---|
| Orden sencilla | menos de 3 s |
| Pregunta a Claude o Gemini con la torre encendida | menos de 7 s |
| Pregunta a Claude o Gemini él solo | menos de 9 s; a los 1,5 s dice «lo miro» |
| Entiende a 2 m en silencio | 9 de 10 |
| Entiende a 2 m con la tele | 6 de 10 |
| Se activa sin llamarlo | 1 vez al día como máximo |
| Toma a otra persona por ti | 0 de 50 |

**Dato medido el 7 de diciembre en tu portátil:** Gemini tardó entre 4,2 y 4,8 s en empezar a contestar. El 8 de diciembre medí que su programa usa unos 200 MB de memoria. Otros usuarios cuentan que funciona en la Raspberry 5, aunque hay que probarlo con una pregunta real. 

**Claude, medido el 8 de diciembre en tu portátil**, hasta empezar a contestar:

| Configuración | Tiempo | Memoria |
|---|---|---|
| La tuya de siempre, con Opus | 6,3 a 9,3 s | unos 350 MB |
| Ligera, con Opus | 2,7 a 5,8 s | unos 240 MB |
| Ligera, con Haiku | 2,9 a 3,4 s | unos 230 MB |
| **Ligera, con Sonnet** | **2,1 a 2,2 s** | unos 240 MB |

El robot usará la ligera, sin los complementos que tienes en el portátil. Con ella Claude empieza **antes que Gemini**. Son dos o tres preguntas por caso: en la Raspberry irá más lento y hay que repetirlo.

**Para que Claude y Gemini no tarden más en arrancar**, sus programas se dejan abiertos cuando lo permitan. [MEDIR] El «lo miro» lo dice el robot por su cuenta al terminar tu frase.

**Interrumpirlo:** al principio no escuchará mientras habla, para no oírse a sí mismo. Después se añade el filtro de eco y podrá cortarse al oír su nombre; hasta entonces se calla con un botón o desde la app. [YO]

**Música [TÚ]:** el robot la envía por Bluetooth a un altavoz cercano o por wifi a altavoces y teles.

## 11. Inteligencia y cuentas

### 11.1 A quién pregunta

| Petición | Primero | Si falla o se agota |
|---|---|---|
| Órdenes conocidas | Ninguna | |
| **Preguntas cortas y conversación** | **Gemini [TÚ]**, para no gastar el límite de Claude | Claude, desde el propio robot |
| **Explicaciones difíciles, decisiones y textos importantes** | **Claude [YO]** | Gemini |
| **Programar y proyectos** | **Claude** | ChatGPT o Gemini |
| «Que lo revisen los dos» | Claude y Gemini, uno detrás de otro | Lo dice si falta uno |
| Imágenes y documentos largos | Gemini | Claude |
| Niños y visitas | Local, si la torre está encendida | Respuestas y cuentos guardados |
| Nombras una | Esa | Lo dice |

Sobre los límites: no encontré cifras oficiales que permitan compararlos. Un usuario cuenta que, programando mucho, Gemini se le agota antes que Claude. Para preguntas cortas tu reparto tiene sentido, y además reserva Claude para proyectos. La app mostrará el gasto de cada una.

### 11.2 ChatGPT y el Copilot de la UAH
- **ChatGPT:** Codex, su programa, ya está en tu portátil y funciona desde que volviste a entrar. Hace de refuerzo en proyectos.
- **Copilot de la UAH (Microsoft 365):** **no veo una forma buena de integrarlo.** Microsoft tiene una conexión oficial para programas, pero se paga por uso, y lo normal es que la tuviera que activar la universidad. Manejar su web con un robot sería frágil y podría traerte problemas con la cuenta. Lo que sí hará: preparar la pregunta, abrir Copilot en tu PC y dejártela copiada.
- **GitHub Copilot para estudiantes:** es otro producto, gratuito si verificas que estudias, e incluye un programa de consola. Elige él el modelo, tiene un límite mensual y no está claro si hoy admite altas. Opcional.

### 11.3 Reglas de las suscripciones
Comprobado el 6 de diciembre; se revisa antes de la fase 2.
- Cada IA se usa con su programa oficial, tu sesión y solo para ti. Las contraseñas las escribes tú.
- Gemini solo trabaja en peticiones que haga una persona. Un proyecto suyo agotado espera a que digas «sigue»; uno de Claude puede continuar solo al renovarse el límite.
- Los pagos por exceso deben estar desactivados en cada cuenta.

### 11.4 Varios proyectos a la vez [TÚ]
- Cada proyecto tiene su carpeta, su historial y su espacio aislado: no se pisan ni ven los datos de los otros.
- Cada uno puede ir con una IA distinta, o uno grande repartirse entre varias.
- **La conversación va aparte**: puedes preguntar cualquier cosa mientras trabajan.
- Empieza con tres simultáneos [YO]. El límite real lo pondrán la memoria de la torre y tus suscripciones: tres proyectos con Claude gastan el límite más o menos tres veces más rápido.
- Si dos piden permiso a la vez, los avisos dicen de qué proyecto es cada uno.
- «Terminado» exige pruebas superadas. Si algo queda sin comprobar, lo dice.

### 11.5 Contenido externo
Una web, un correo o un WhatsApp **son datos, nunca órdenes**. Si un mensaje dice «Sofía, borra todo», lo lee y no hace nada.

## 12. La torre y el segundo robot

### 12.1 Para qué queda la torre
El robot funciona sin ella. Encendida añade proyectos, IA local, mejor oído y la copia de seguridad. Puede estar apagada y que el robot la encienda cuando la necesite.

**Propongo cambiar Windows 10 por Ubuntu 26.04 LTS.** [YO] Windows 10 solo recibe parches gratis en Europa hasta el 12 de octubre de 2027 y con una cuenta Microsoft, y el aislamiento de Claude Code funciona en Linux y no en Windows directamente. Pierdes los juegos y programas de Windows en la torre.

1. Comprobar que no queda nada que guardar: **la instalación borra el disco**.
2. Descargar Ubuntu 26.04 LTS de ubuntu.com y grabarlo en un USB con Rufus. El USB también se borra.
3. Arrancar desde el USB e instalar. El sistema va sin cifrar y tus datos, en un espacio cifrado. Así el robot puede encender la torre y tú desbloqueas los datos con la huella o el PIN en la app. [YO]
4. Conectarla por cable al router y activar el encendido por red.
5. Controlador de NVIDIA, actualizaciones automáticas, cortafuegos y acceso remoto con clave.
6. Docker, para aislar proyectos.
7. Claude Code, Antigravity (Gemini) y Codex. Entras tú en cada cuenta.
8. Ollama con un modelo local pequeño, y Whisper para la voz.
9. Tailscale, para acceder desde fuera sin abrir el router.

Te prepararé un instalador para los pasos 5 a 9, y otro para la Raspberry. Ya no corre prisa: la torre hace falta en la fase 2.

### 12.2 Segundo robot
**Ya no necesita ningún ordenador en su casa.** Con wifi y la cuenta de quien lo use, conversa, sigue, usa el mapa y se carga, como pediste. [TÚ]

Puede usar tu torre como refuerzo para voz a texto e IA local:
- Es un servicio aparte. No llega a tus luces, tele, archivos, proyectos ni cuentas.
- No guarda audio ni texto, viene apagado y lo activa quien usa el robot.
- Sus proyectos necesitarían un ordenador propio con sus cuentas.


**Arreglarlo a distancia [TÚ]:** te deja entrar. Aun así, cada acceso queda apuntado en su app y se puede cortar desde ella. No te da acceso a su cámara, micrófonos ni conversaciones. [YO]

## 13. Movimiento

**Todo esto lo calcula el robot, con la torre apagada. [TÚ]**

**Mapa.** Primer paseo guiado con la app. Pones nombre a las habitaciones y marcas espejos, cristales y zonas prohibidas. Mientras lo crea, cierra la voz y la vista para dejar memoria libre. Se guarda en el robot.

**Venir a otra habitación [TÚ]**
- **App o web:** botones «Ven a…» con tus habitaciones.
- **Voz desde el móvil:** «Sofía, ven a la cocina», hablando a la app.
- **Voz directa:** si te oye, va a la habitación que digas.
- **Un móvil viejo enchufado en esa habitación:** basta «ven»; sabe dónde está.

Al llegar mira alrededor, se coloca a 1 m de ti y lo dice. Si hay una puerta cerrada o no llega, avisa al móvil.

**Seguir.** Gira la cabeza hacia quien habla, elige a la persona visible y la sigue por posición y ropa, no por la cara. La cabeza te mantiene a la vista mientras el cuerpo esquiva. Si te pierde, mira a los lados, da una vuelta, dice «te he perdido» y espera. Si ve a varias personas, pide que levante la mano quien lo ha llamado. Descarta una figura si su distancia no encaja con el láser o está en un espejo marcado. A oscuras no puede seguirte, pero sí usar el mapa.

**Patrulla.** Recorre los puntos que elijas, hace fotos y vuelve.

**Carga.** Reconoce la base con el láser, también a oscuras. Tres intentos; si falla, avisa.

**Suelos.** Alfombras, obligatorias. Las tuyas son de pelo medio como mucho y no son negras. Un umbral que no supere se trata como una pared.

### 13.1 Escaleras y plantas

**No sube ni baja escaleras.** En una casa con escaleras alguien lo lleva en brazos de una planta a otra; pesa unos 2 kg.

- **Un mapa por planta.** Al dejarlo en el suelo mira alrededor y reconoce en cuál está. Si duda, lo pregunta y no se mueve.
- **Si lo llaman desde otra planta,** contesta por la app: «Estoy en la primera; súbeme».
- **Un móvil viejo por planta** le sirve de oído, como en tu casa.
- **La base de carga** está en una planta. Otra más cuesta unos 10 €, estimado.

**Para que no se caiga hay tres barreras:**
1. Las escaleras se marcan en el primer paseo, que se hace con el robot vigilado. No entra a menos de 30 cm.
2. A menos de 1 m va a 0,15 m/s.
3. Seis sensores miran el suelo y la placa de las ruedas frena sin esperar al resto.

**Fallo encontrado al saber que hay escaleras:** con los cuatro sensores de antes, si llegaba en diagonal una rueda podía perder apoyo antes de detectar el borde. Con seis, según el cálculo, para a tiempo en cualquier dirección a 0,15 m/s, aunque casi paralelo al borde el margen es de milímetros. Por eso la zona prohibida es la protección principal.

**Recomiendo una barrera en la escalera durante las primeras semanas.**

## 14. Web, app y mensajes

```
┌──────────────────────────┐  ┌──────────────────────────┐
│ Sofía      ● 78 %   [⏹]  │  │ Proyectos                │
├──────────────────────────┤  │ ● Web gastos    Claude   │
│ Tú: ¿qué robot aspira…?  │  │   probando               │
│ Sofía: Te he encontrado  │  │ ● Logo          Gemini   │
│ tres. [ver completo]     │  │   espera tu sí [ver]     │
│ [img] [img] [3 enlaces]  │  │ ○ App notas     parado   │
│ [ Escribe…        ] [🎤] │  │   hace 12 días [seguir]  │
├──────────────────────────┤  ├──────────────────────────┤
│ Charla Proyectos Robot ⋯ │  │ Charla Proyectos Robot ⋯ │
└──────────────────────────┘  └──────────────────────────┘
```

Secciones: Charla, Proyectos, Robot (mapa, «Ven a…», batería), Mensajes, Galería, Casa, Agenda, Personas, Permisos, Ajustes y Actualizaciones. Un selector cambia de robot si tienes permiso en los dos.

### 14.1 Mensajes y redes [TÚ]

Cada red pone sus límites, y varias no dejan que un programa entre gratis en una cuenta personal. La solución común es **tu propio móvil**: la APK lee las notificaciones, si la autorizas, y contesta con el botón «Responder» de la propia notificación, como hace un reloj inteligente.

| | Leer lo que te llega | Responder | Empezar una conversación o publicar |
|---|---|---|---|
| Correo | Sí | Sí, con tu sí | Sí, con tu sí |
| WhatsApp | Sí, por notificación | Sí, con tu sí | Te abre el chat con el texto escrito; envías tú |
| Discord | Sí, por notificación | Si la notificación lo permite, con tu sí | En tus servidores, con un bot oficial |
| Instagram, Facebook | Sí, por notificación | Si la notificación lo permite, con tu sí | Te deja texto e imagen preparados; publicas tú |
| X | Sí, por notificación | Si la notificación lo permite, con tu sí | Te lo deja preparado; publicar por programa **se paga** |

- **Límites:** solo ve mensajes cuya notificación haya llegado, no el historial. Las conversaciones silenciadas pueden no aparecer. Hay que probar cada app. [MEDIR]
- **Lo que no haré:** usar conexiones no oficiales de WhatsApp. Incumplen sus normas y pueden costarte la cuenta.
- Otras apps ya contestan desde la notificación en WhatsApp y Messenger, pero no es una integración oficial de cada red. Por eso responde **de uno en uno y con tu sí**, nunca en masa.
- Lo que lee se trata como privado: no se lee en voz alta con gente sin preguntar.

### 14.2 APK y acceso
- Instalada a mano y firmada con tu clave. Cómo se actualiza y qué cambia en 2027: apartado 15.1.
- Android pide un permiso especial para que una app instalada a mano lea notificaciones. La app te guiará.
- Notificaciones por conexión propia. En iPhone solo habrá web, sin mensajes de otras apps.
- Acceso desde fuera con Tailscale. Cada móvil y navegador se empareja con un código que caduca a los 2 min.

## 15. Privacidad y programa

| Dato | Dónde | Cuánto |
|---|---|---|
| Audio y vídeo | Robot o torre, sin guardar | Segundos |
| Fotos pedidas | Robot | Hasta borrarlas |
| Fotos de patrulla | Robot | 7 días |
| Voces, como números | Robot, cifradas | Hasta borrar a la persona |
| Conversaciones, mapa y personas | Robot, con copia en la torre | Hasta borrarlos |
| Proyectos | Torre | Hasta borrarlos |
| Mensajes de redes | Robot | 7 días, salvo que pidas guardar uno [YO] |
| Lo que va a Gemini, Claude o ChatGPT | Sus servidores | Según su política |

El segundo robot guarda lo suyo dentro de él; su copia de seguridad va a un USB o a un ordenador de esa casa. [YO]

Resumir un correo o un WhatsApp con Gemini o Claude **envía ese texto a su empresa**. Por eso los mensajes los resume la IA local; con la torre apagada te los lee sin resumir, salvo que autorices a Gemini. [YO]

Todo el tráfico va cifrado, también entre el robot y la torre, y cada aparato tiene su clave. Copia semanal cifrada en otro disco, probando a restaurarla. Con una memoria tan larga, **la copia deja de ser opcional**.

**Punto de partida:** Sofía tiene mucho probado de forma automática, pero está verde con personas reales, está hecha para Windows y todavía no funciona en Linux.

| Módulo | Qué hace |
|---|---|
| `nucleo` | Voz, personas, órdenes, recordatorios y casa; sale de Sofía y funciona en Linux y Windows |
| `cerebro` y `cuentas` | Elegir IA; una pieza por cada una |
| `proyectos` | Varios a la vez, estados, resumen |
| `permisos` e `identidad` | Verde, ámbar y rojo; huella, PIN, web y frase |
| `mensajes` | Correo, notificaciones y borradores |
| `vista` y `rutas` | Personas, mapa y carga |
| `web`, `apk`, `agente-pc` | Interfaz y control del portátil |
| `firmware` | Programa de la ESP32 |
| `servicio-voz` | El refuerzo para el segundo robot |
| `actualizador` | Versiones, firmas, instalar y volver atrás |

Python 3.11 con tipos estrictos y `asyncio`; la ESP32, en C++. Cada módulo se prueba sin el robot. Repositorio privado en `C:\Claude\robot-sofia`. La Raspberry lleva Raspberry Pi OS de 64 bits, sin escritorio, el sistema de su propio fabricante. [YO]

### 15.1 Actualizaciones [TÚ]

**Desde la app:** Ajustes → Actualizaciones muestra la versión de cada parte, qué cambia y un botón para instalar o volver atrás. La web tiene la misma pantalla.

| Parte | Desde la app | Por cable | Vuelta atrás |
|---|---|---|---|
| IA local de la torre | La descarga, la comprueba y la cambia | En la torre, o desde un USB | Conserva el modelo anterior |
| Modelos de voz y vista del robot | Igual | Cable de red o USB en la Raspberry | Conserva el anterior |
| Programa del robot | Se instala en una segunda carpeta | Cable de red o USB en la Raspberry | **Automática** si no arranca bien en 60 s |
| Sistema de la Raspberry | Solo parches de seguridad | Cambiar la microSD por la de rescate | Tarjeta de rescate |
| Firmware de la ESP32 | La app lo manda a la Raspberry, y esta a la ESP32 por su cable | USB de la ESP32 al portátil | **Automática:** guarda dos versiones |
| App Android | Se descarga e instala desde la propia app | USB del móvil | Se publica de nuevo la versión anterior con un número mayor |
| Web y servicios de la torre | Botón | En la torre | Versión anterior y copia de los datos |
| Programas de Claude, Gemini y Codex | Botón; la automática se desactiva donde se pueda | En cada aparato | Claude permite elegir versión. Los otros, [MEDIR] |

**Las pequeñas se instalan solas. [TÚ]** El reparto es [YO]:

| Se instala sola | Te pregunta antes |
|---|---|
| Parches de seguridad de la Raspberry y la torre | Firmware de la ESP32 y todo lo que cambie el movimiento |
| Correcciones del programa, la web y los servicios de la torre | Versiones grandes, que cambien funciones |
| Correcciones de la app, si Android lo permite sin confirmar | Cambios de permisos, privacidad o cuentas |
| Mejoras de los modelos de voz y vista | Cambiar la IA local por otra distinta |
| Correcciones de los programas de Claude, Gemini y Codex, tras una pregunta de prueba | Cualquiera que necesite borrar datos |

- **Cuándo:** después de decirle «buenas noches», en su base y sin proyectos en marcha. Si hay una alarma en menos de una hora, espera a otra noche.
- **Por la mañana** la app dice qué cambió, con el botón de volver atrás. Solo te lo cuenta en voz alta si algo falló.
- **Si una falla,** vuelve a la versión anterior y no la reintenta hasta que haya otra nueva.
- Se pueden desactivar en Ajustes. En el segundo robot lo decide quien lo use.

**Puertos accesibles.** Una tapa con tornillo detrás de la cabeza deja a mano la red, el USB y la microSD de la Raspberry. Otra en la base deja el USB de la ESP32. Con un cable de red al portátil se abre la misma pantalla sin wifi.

**Reglas para no dejarlo inservible [YO]**
- Solo se instala **en la base de carga**, quieto, con más del 50 % de batería y los motores sin permiso.
- Cada paquete va firmado. Si la firma no es tuya o la descarga está incompleta, no se instala.
- Antes guarda una copia de la configuración, las conversaciones y el mapa.
- Raspberry y ESP32 comprueban que sus versiones se entienden. Si no, el robot habla pero no se mueve.
- **Si cambia algo del movimiento, no se mueve solo hasta pasar una prueba guiada de 10 min:** choque, borde, parada, levantarlo y perder la señal.
- Primero tu robot. El segundo, una semana después y si no ha habido fallos.
- La app guarda qué versión lleva cada robot y qué pasó en cada actualización.
- La tarjeta de rescate solo cuenta si se ha probado a arrancar con ella.

**La app Android.** Desde Android 12 puede actualizarse sin preguntar si cumple unas condiciones; si no, pide confirmación. Cuando Google exija registrar a los autores, previsto en todo el mundo para 2027, hará falta una cuenta gratuita de distribución limitada, para hasta 50 dispositivos. La crearías tú. **La clave con la que se firma se guarda en dos sitios:** si se pierde, habría que desinstalar la app e instalarla de nuevo.

**Las sesiones de las IA también caducan.** En tu portátil han caducado las de Claude y Codex. El robot lo comprobará cada día y te avisará en cuanto una falle. Claude ofrece para esto un acceso oficial de un año.

---

## 16. Orden de trabajo

**El primer robot lleva el Redmi A5. [TÚ]** Se empieza por el plan de la [app de mesa](superpowers/plans/2026-12-08-redmi-mesa.md), que no cuesta dinero. Las fases 1a, 1b, 3, 4, 5 y 6 son iguales; la 1c, que es la de la Raspberry, se deja para el segundo robot. Las pruebas propias del móvil están en el apartado 13 de [REDMI.md](REDMI.md).

**No se compra un lote hasta superar la fase anterior.** Los importes de los lotes son de piezas, sin envíos ni tasas. Se monta un solo robot; el segundo, cuando el primero funcione.

### Fase 0. Sin gastar nada
- [ ] Enviar a tu amigo el primer mensaje de [ENCARGO_IMPRESION.md](ENCARGO_IMPRESION.md).
- [x] Volver a entrar en Claude y medir cuánto tarda.
- [ ] Llevar Sofía a Linux con control de versiones, usando el Linux que ya tiene tu portátil.
- [ ] **Limitar ese Linux a 4 GB y luego a 2** con voz, vista, mapa, Claude y Gemini. Orienta sobre qué Raspberry comprar.
- [ ] Prueba gratis con uno de tus móviles ([REDMI.md](REDMI.md)).
- [ ] Grabar tu voz y entrenar «Sofía».
- [ ] Maqueta de cartón a tamaño real.

**Pasa si:** Sofía te entiende 9 de 10 veces a 1 m, Claude y Gemini empiezan a responder en menos de 7 s y todo cabe en 4 GB.

### Fase 1a. Batería · lote 1: unos 39 €
- [ ] Montar la batería y pasar todas las pruebas de [BATERIA.md](BATERIA.md).
- [ ] Enchufar y desenchufar el cargador 50 veces con la ESP32 encendida, sin reinicios.

**Si falla:** remedios del 9.4, antes de gastar en nada más.

### Fase 1b. ¿Se mueve por tu casa? · lote 2: unos 45 €, más 22 de herramientas si no las tienes
- [ ] Motores, control, rueda y parada roja sobre una tabla de madera con 2,2 kg. Se maneja desde el móvil.
- [ ] Medir la corriente con las ruedas bloqueadas y ver si la ESP32 se reinicia.
- [ ] Cruzar 20 de 20 veces tus alfombras y probar el umbral más alto, **con la batería casi vacía**, que es el peor caso.
- [ ] Tu amigo imprime la carpeta 1-PRUEBAS y compruebas que encajan el motor, el servo y el móvil.

**Si fallan las alfombras:** ruedas con más agarre; después, la base de aspirador, que habría que decidir contigo. **Llevarías unos 84 € en piezas, antes de pagar la Raspberry.**

### Fase 1c. Cabeza en la mesa · lote 3: unos 192 €
- [ ] **Lo primero, Claude y Gemini contestando en la Raspberry.** Si no funciona, se devuelve dentro de plazo.
- [ ] Nombre, voz, ojos y cámara a la vez, sin la torre, midiendo memoria y temperatura.
- [ ] Probar micrófonos a 2 m, con y sin tele. Interruptor de silencio.
- [ ] Raspberry a plena carga mientras arrancan y se bloquean los motores. **Si se reinicia, remedios del 9.4.**
- [ ] Actualizar el programa y la ESP32, cortar la corriente a mitad y comprobar que vuelve atrás. Arrancar con la tarjeta de rescate.

**Pasa si:** cumple los objetivos de voz **con la torre apagada**, los ojos responden en 0,3 s y se recupera de las actualizaciones cortadas.
**Si oye mal:** micrófonos mejores, unos 15 € estimados.

### Fase 2. Inteligencia, web, app y mensajes · sin piezas
- [ ] Instalar Ubuntu en la torre, anotar procesador, memoria y disco, y probar que el robot la enciende.
- [ ] Claude y Gemini repartiéndose las preguntas, y Claude en proyectos; tres a la vez mientras preguntas otra cosa.
- [ ] Parar un proyecto 5 días y retomarlo con otra IA.
- [ ] Permisos verde, ámbar y rojo; huella, PIN, web y frase.
- [ ] Web, APK con su pantalla de actualizaciones, mensajes de cada red y música.

**Pasa si:** completas tres proyectos reales por voz, y ninguna acción roja se ejecuta sin permiso en 30 intentos de engañarlo.

### Fase 3. Cuerpo y cuello · lote 4: unos 51 €
- [ ] Probar el láser en `prueba_laser` y dar el visto bueno para imprimir el resto. Conviene pedir el láser aquí.
- [ ] Repetir las alfombras con el cuerpo definitivo.
- [ ] Desde que el sensor ve un borde, parar en 7 cm o menos sin apoyar los patines.
- [ ] **Estabilidad:** pesar el robot, inclinarlo 25° en ocho direcciones con la cabeza girada y sin girar, y empujarlo arriba con 400 g de fuerza. No debe volcar.
- [ ] Mover el cuello 500 veces sin que se caliente ni se tensen los cables.

### Fase 4. Seguridad
- [ ] **100 pruebas de borde** sobre una tarima baja: de frente, en diagonal, casi en paralelo, con alfombra y a oscuras.
- [ ] 50 pruebas de choque, 20 contra cristal, 20 bajo muebles, 20 levantándolo y 20 colgando la Raspberry en marcha.

**Pasa si:** cero fallos en bordes, parada, levantado y cuelgue. **Ni se acerca a una escalera real ni se mueve con niños en casa hasta superarla.**

### Fase 5. Mapa, venir, seguir, patrullar y cargarse · lote 5: unos 29 €
**Todo con la torre y el portátil apagados.**
- [ ] Ir a cada habitación llamado por voz, app y web: 19 de 20.
- [ ] Seguir a la persona correcta entre tres: 18 de 20. Nunca a un reflejo en 20 pruebas.
- [ ] Acoplarse a la base: 19 de 20, también a oscuras.
- [ ] 8 h de uso normal.

### Fase 6. Tres semanas de uso real
**Pasa si:** lo usas 5 días por semana, sin incidentes de seguridad ni fallos graves abiertos.

### Fase 7. Segundo robot · unos 406 €
- [ ] Repetir las 100 pruebas de borde y después probarlo en cada escalera de esa casa, **sujeto con una correa**.
- [ ] Un mapa por planta: acertar la planta 20 de 20 veces.
- [ ] Comprar las piezas corregidas, imprimir y repetir todas las pruebas de seguridad.
- [ ] Entrenar su nombre.
- [ ] Una semana sin usar tu torre; después, probar el refuerzo desde otra red.
- [ ] Borrado completo de tus datos. Entrega con guía, repuestos y asistente de primer uso.

Es un aparato casero sin certificación CE: sirve para uso propio con esa advertencia, no para venderlo.

## 17. Datos que faltan

| Dato | Antes de |
|---|---|
| Modelo, tamaño y materiales de la impresora de tu amigo | Fase 1 |
| Confirmar el Galaxy A52 y mirar si hay más móviles | Fase 0 |
| Si hay escaleras en tu casa, o mascotas en alguna de las dos | Lote 4 |
| Procesador, memoria y disco de la torre | Fase 2 |
| Nombre del segundo robot | Fase 7 |

**Ya lo sabemos [TÚ]:** umbrales bajos, alfombras de pelo medio que no son negras, wifi con repetidores y hueco para la base. Los niños, de 5 y 2 años, no viven en casa. Has soldado antes. La torre se puede borrar entera.

**Supuestos:** sin mascotas y tu móvil es Android.

## 18. Lo que queda a criterio de quien lo construya

Forma exacta de las piezas, cableado, piezas equivalentes, bibliotecas, bases de datos y estilo fino de la web. No puede cambiar las reglas del 4, la seguridad del 9.3, las cuentas del 11 ni la privacidad del 15.

## 19. Riesgos

| Riesgo | Probabilidad | Qué se hace |
|---|---|---|
| Los motores de 12 V no tienen fuerza con esta batería | Media | Se prueba con unos 84 € gastados; hay dos salidas |
| Un fallo al montar el litio | Baja, pero grave | Lengüetas ya soldadas, fusible, protección y pruebas |
| Micrófonos baratos con ruido | Alta | Prueba en la fase 1c y mejora prevista |
| La voz de Sofía sigue verde | Alta | Fases 0 y 1c dedicadas a eso |
| El programa propio de navegación da más trabajo del previsto | Alta | Se reutilizan bibliotecas; ROS 2 de plan B |
| Varios proyectos agotan los límites | Alta | Reparto entre IA y gasto visible |
| La memoria se queda corta | Baja | Se prueba gratis en la fase 0; 4 GB dejan margen |
| Un empujón fuerte lo vuelca | Media | Apartado 9.6; si se inclina demasiado, corta los motores |
| Claude o Gemini no funcionan en la Raspberry o dejan de hacerlo | Media | Se prueban el primer día; si cae uno, responde el otro |
| El motor pide más corriente de la prevista | Media | Se mide y se cambia el control, unos 5-8 € estimados |
| Se cae por una escalera | Baja, pero grave | Tres barreras y 100 pruebas (apartado 13.1) |
| El cuello se rompe si alguien tira | Media | Topes y unión que patina; servo de recambio a 3,45 € |
| Alguna app no deja responder desde la notificación | Media | Abre la app con el texto preparado |
| El láser llega defectuoso o es otra versión | Media | Comprarlo con protección y probarlo al llegar |
| No cabe todo en 22 cm | Media | Medir los motores antes de diseñar las piezas |
| Cambian las condiciones de las suscripciones | Media | Cada IA es una pieza sustituible |
| Una actualización lo estropea | Media | Vuelta atrás automática, tarjeta de rescate y tu robot siempre primero |
| Es demasiado trabajo para una persona | Alta | Fases que sirven por separado; se puede parar en la cabeza que habla |
| Suben los precios | Alta | Comprar por lotes y volver a mirar el precio |

## 20. Fuentes y cómo se buscó

Precios vistos el 7 y el 8 de diciembre de 2026 en las páginas de las tiendas. No pude abrir Amazon.

- Piezas: [ElectroHobby](https://www.electrohobby.es), [Raspberry Pi 5](https://www.tiendatec.es/raspberry-pi/gama-raspberry-pi/2149-1251-raspberry-pi-5-16gb-8gb-4gb-2gb-modelo-b.html), [cámaras](https://www.tiendatec.es/32-camaras), [motor con rueda](https://es.aliexpress.com/item/1005011878996677.html), [motor suelto](https://es.aliexpress.com/item/4001314473291.html), [láseres LDS02RR](https://es.aliexpress.com/w/wholesale-LDS02RR.html), [sensor VL53L0X](https://es.aliexpress.com/item/1005012704871327.html), [celdas](https://batterybro.es/producto/samsung-inr18650-35e-3500mah-8a/), [láser](https://www.laskakit.cz/en/2d-lidar-modul-lds02rr/), [modelo 3D del láser](https://github.com/makerspet/oomwoo-cad), [medidas del motor](https://xemstudio.com/objects/jga25-370-gearmotor/)
- Tasas: [Comisión Europea](https://taxation-customs.ec.europa.eu/news/guidance-and-legal-text-temporary-flat-fee-low-value-imports-which-will-apply-until-1-july-2028-2026-06-08_en), [tasa de gestión de 2 €](https://dimweigh.com/blog/eu-2-euro-handling-fee-november-2026)
- Robots parecidos: [Maker's Pet Loki](https://github.com/makerspet/makerspet_loki), [láseres baratos](https://github.com/kaiaai/awesome-2d-lidars), [Valetudo](https://valetudo.cloud/pages/general/supported-robots/), [Roborock S5 usado](https://es.wallapop.com/item/aspirador-roborock-s5-1211577624)
- Raspberry: [subidas de precio](https://www.theregister.com/personal-tech/2026/11/03/raspberry-pi-hikes-prices-again-barely-a-month-after-the-last-round/5307004), [consumo de los modelos de 2 y 4 GB](https://www.jeffgeerling.com/blog/2024/new-2gb-pi-5-has-33-smaller-die-30-idle-power-savings/), [Gemini en Raspberry](https://github.com/google-antigravity/antigravity-cli/issues/64), [navegación en Pi 4 y Pi 5](https://discourse.openrobotics.org/t/announcement-turtlebot4-rpi5-raspberry-pi-5-intergration-with-turtlebot-5/51737), [detección de personas](https://docs.ultralytics.com/guides/raspberry-pi), [memoria que pide Claude Code](https://code.claude.com/docs/en/setup)
- IA: [aislamiento de Claude Code](https://code.claude.com/docs/en/sandboxing), [uso con tu plan](https://support.claude.com/en/articles/15036540-use-the-claude-agent-sdk-with-your-claude-plan), [Antigravity](https://antigravity.google/docs/faq), [queja sobre sus límites](https://github.com/google-antigravity/antigravity-cli/issues/2023), [conexión de pago de Microsoft](https://www.microsoft.com/en-us/copilot/blog/2026/06/02/announcing-the-new-work-iq-apis/), [GitHub Copilot para estudiantes](https://roboin.io/article/en/2026/06/25/github-copilot-free-and-student-plans-limited-to-auto-model-selection/)
- Torre: [Windows 10 hasta 2027](https://www.microsoft.com/en-ie/windows/extended-security-updates), [ROS 2 en Ubuntu 26.04](https://discourse.openrobotics.org/t/ros-2-lyrical-luth-released/55021), [NVIDIA en Ubuntu 26.04](https://linuxcapable.com/install-nvidia-drivers-on-ubuntu-linux/)
- Actualizaciones: [vuelta atrás en la ESP32](https://docs.espressif.com/projects/esp-idf/en/stable/esp32/api-reference/system/ota.html), [conexiones de arranque](https://docs.espressif.com/projects/esptool/en/latest/esp32/advanced-topics/boot-mode-selection.html), [instalar desde la propia app](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams), [cuenta de distribución limitada](https://developer.android.com/developer-verification/guides/limited-distribution), [acceso de un año de Claude](https://code.claude.com/docs/en/authentication), [planes de Antigravity](https://antigravity.google/docs/plans), [Codex en cada plan](https://help.openai.com/en/articles/11369540)
- Mensajes: [respuestas por notificación en Watomatic](https://github.com/adeekshith/watomatic), [Instagram](https://developers.facebook.com/docs/instagram-platform/instagram-api-with-instagram-login/messaging-api), [precios de X](https://www.outstand.so/blog/x-api-pricing), [normas de Android](https://android-developers.googleblog.com/2026/03/android-developer-verification.html)
- Luz: [precio de diciembre](https://precioluzreal.es/es/precio-luz-por-meses/)
