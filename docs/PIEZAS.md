# Qué hace cada pieza y por qué esa

8 de diciembre de 2026. Precios con IVA por robot. «Estimado» significa que no he visto ese precio en una tienda.

## Cómo se reparte el trabajo

Piensa en una persona:

- **Raspberry Pi 5: el cerebro.** Entiende lo que dices, pregunta a Claude o a Gemini, reconoce personas y decide el camino.
- **ESP32: los reflejos.** Mueve las ruedas y frena ante un choque o un escalón sin esperar al cerebro.
- **Láser, cámara y micrófonos: los sentidos.**
- **Altavoz, ojos, cuello y ruedas: el cuerpo.**

## Tus preguntas

**¿Tiene altavoz para hablar?** Sí, siempre lo ha tenido. Lo que sale por tus altavoces es solo la música.

**¿Por qué tres ESP32?** Porque ninguna podía con todo: una hacía voz y ojos, otra llevaba la cámara y otra las ruedas. Con la Raspberry dentro sobran dos. **Queda una.** No quito la última porque un ordenador puede bloquearse unos segundos; la ESP32 frena igualmente.

**¿Por qué dos pantallas?** Porque cada una es un ojo. Comparadas con una sola de 2,8", los ojos miden 32 mm en vez de 22, se ven más nítidos y cuestan unos 3 € menos contando el envío. Como pediste la más grande y nítida, **vuelven las dos**. Una única pantalla de 3,5" igualaría el tamaño, pero cuesta 29,95 €.

**¿Qué es el láser?** Un sensor que gira y mide la distancia a todo lo que hay alrededor. Con esas medidas el robot dibuja el plano de la casa y sabe dónde está, también a oscuras. Es el bulto redondo que llevan encima muchos robots aspiradores.

**¿Cómo que recambio de aspirador?** Es una pieza suelta que se vende para reparar esos aspiradores. Como se fabrican muchísimos, cuesta de 20 a 30 €; los láseres de marca para robots que vi pasaban de 70 €. No hay que comprar ni desmontar un aspirador.

**¿Cómo que ruedas locas?** Son ruedas sin motor que giran hacia cualquier lado, como las de un carro de la compra. El robot se mueve con dos ruedas con motor y necesita un tercer apoyo para no caerse. Antes puse dos pequeñas y era un error: se atascarían en la alfombra. **Ahora es una de 40 mm, que también se imprime**, con cuatro patines de plástico que solo tocan el suelo si se inclina, para que no vuelque.

## Cerebro

| Pieza | Qué hace | Por qué no algo más barato |
|---|---|---|
| **Raspberry Pi 5, 4 GB** · 130,95 € | Voz, ojos, vista, mapa, Claude, Gemini, web y memoria | La de 2 GB cuesta 91,95 €, pero Claude pide 4 GB y la memoria iría sin margen: solo respondería Gemini. La de 1 GB no basta. La Pi 4 de 4 GB cuesta 99,90 €, pero es mucho más lenta para seguirte y usar el mapa. La Orange Pi Zero 3 de 4 GB sale por unos 71-83 € con tasas, también es más lenta y tiene peor soporte. La opción barata de verdad es un móvil que ya tengas: [REDMI.md](REDMI.md) |
| **Disipadores** · 3,95 € | Sacan el calor | Sin ellos se frena sola al calentarse |
| **microSD de 64 GB** · 22,99 € | Guarda el sistema, el mapa, las conversaciones y dos versiones de cada programa | Una de 16 GB cuesta 5,49 €, pero no deja sitio para actualizar y volver atrás. Las de 32 GB que vi cuestan casi lo mismo. Mira si tus móviles viejos llevan una |

## Oír, hablar y ver

| Pieza | Qué hace | Por qué no algo más barato |
|---|---|---|
| **Dos micrófonos INMP441** · 4,98 € | Te oyen. Con dos se calcula de qué lado hablas | Con uno ahorras 2,49 € y pierdes la dirección. Los analógicos de menos de 1 € meten más ruido y la Raspberry no los lee directamente |
| **Amplificador y altavoz de 3 W** · 4,63 € | La voz del robot | El altavoz de 1 W ahorra 0,78 € y se oye menos. La Raspberry no puede mover un altavoz sin amplificador |
| **Dos pantallas redondas** · 11,30 € | Los ojos, de 32 mm cada uno | Una sola de 2,8" sale más cara con su envío y da ojos más pequeños |
| **Cámara y cable** · 12,90 € | Ve a la persona que sigue y hace fotos | Es la más barata compatible que encontré en stock. El cable es aparte porque la Pi 5 usa un conector más estrecho |
| **Dos servos MG90S** · 6,90 € | Un motor inclina la cabeza y otro la gira a los lados | Los de engranajes de plástico ahorran 2,60 € y se rompen antes si alguien fuerza la cabeza |

## Moverse

| Pieza | Qué hace | Por qué no algo más barato |
|---|---|---|
| **Dos motores con codificador y ruedas** · 29,16 € | Mueven el robot. El codificador cuenta cuánto gira cada rueda | Los amarillos cuestan 3 € los dos, pero no tienen fuerza para 2 kg en alfombra ni miden el giro, y sin eso el mapa falla |
| **DRV8833** · 1,39 € | Da a los motores la corriente que la ESP32 no puede dar | Ya es de lo más barato. Si el motor real pide más de 1,2 A, habrá que poner uno mejor |
| **Reductor de 5 V y 5 A** · 2,49 € | Baja la tensión de la batería para la Raspberry, la ESP32 y el láser | Los de 1 a 2 € dan 3 A y se quedarían cortos |
| **Tornillo M5 y eje** · 1 €, estimado | Tercer apoyo. La rueda de 40 mm se imprime | Comprada costaba 3 € y no conocíamos sus medidas |
| **Láser LDS02RR y adaptador** · 25,67 € | Mapa, patrulla y encontrar la base. El adaptador trae el conector y el control de su motor | En AliExpress vi uno a 20,19 €, sin opiniones, más 6 de tasas y sin adaptador |

## Seguridad

| Pieza | Qué hace | Por qué no algo más barato |
|---|---|---|
| **Una ESP32** · 5,90 € | Ruedas, cuello, sensores y freno | Hay una de 3,99 €, pero con bastantes menos conexiones |
| **Expansor de 16 conexiones** · 3 €, estimado | Añade conexiones a la ESP32 | Sin él habría que usar las que pueden impedir que arranque |
| **Seis VL53L0X** · 9,54 € | Miran el suelo para no caer por una escalera | Con cuatro ahorras 3,18 €, pero podría caerse si llega en diagonal. Los infrarrojos simples se confunden más con el color del suelo |
| **Ultrasonidos, movimiento e interruptores** · 6,98 € | Detectan cristal, si lo levantan y los choques | El láser atraviesa el cristal. Aquí no recortaría |
| **Botón de parada e interruptores** · 2,48 € | Cortan la corriente de ruedas y cuello, y la de los micrófonos | Hacerlo por programa sería gratis, pero fallaría justo cuando falla el programa |
| **INA3221** · 2,99 € | Calcula la batería que queda y nota si un motor se atasca | Sin él no sabría cuándo volver a cargarse |

## Energía

| Pieza | Qué hace | Por qué no algo más barato |
|---|---|---|
| **Seis celdas Samsung 35E** · 19,14 € | Unas 8 h y media de uso normal | Las sueltas de AliExpress «de 9.900 mAh» son falsas. Cuatro celdas bastan con el Redmi, no con la Raspberry |
| **Cargador, protección, fusible, lengüetas y sonda** · 11,89 € | Cargarla por USB-C y cortar si algo va mal | Aquí no se ahorra: es lo que evita un incendio. Ver [BATERIA.md](BATERIA.md) |
| **Contactos de la base** · 3,40 € | Carga al aparcar, sin enchufar nada | La carga inalámbrica cuesta más, calienta y carga más despacio |

## Unirlo todo

| Pieza | Qué hace | Por qué no algo más barato |
|---|---|---|
| **Cables, placas, conectores y fusible** · 8 €, estimado | Conectan todo; el fusible corta si hay un cortocircuito | Usa los que ya tengas, menos el fusible, que no se quita |
| **Tornillos e insertos** · 5 €, estimado | Permiten abrirlo y cerrarlo muchas veces | Atornillar directamente al plástico lo desgasta |
| **Plástico y luz** · 20 €, estimado | Cuerpo y base de carga | Depende de lo que te cobre tu amigo |
| **Tasas y envíos** · 48,95 € | Tres artículos de China y cinco tiendas | Agrupar los pedidos evita pagar el envío varias veces |

**Total: unos 406 € por robot.** Lo más caro es la Raspberry (131 €), el láser (26 €), los motores (29 € más tasas) y la batería completa (34 €).
