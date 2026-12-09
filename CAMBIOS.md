# Cambios de la versión 2 a la versión 3.4

8 de diciembre de 2026. Aquí solo está lo que ha cambiado. Los cambios anteriores están en [historico/CAMBIOS-v1-a-v2.md](historico/CAMBIOS-v1-a-v2.md).

## Último cambio: de la 3.3 a la 3.4

| Tema | Versión 3.3 | Versión 3.4 |
|---|---|---|
| Batería | Cerrada, 65,98 € | Seis celdas que montas tú, unos 34 € con cargador y protección ([BATERIA.md](BATERIA.md)) |
| Archivos para imprimir | Pendientes | Hechos: `robot-raspberry.zip` y `robot-redmi.zip` |
| Versión con móvil | Una idea general | Diseñada a fondo para tu Redmi A5 ([REDMI.md](REDMI.md)) |
| Láser | Reservé 100 × 100 × 46 mm | Mide 108 × 87 × 54: rehecho el hueco. Ahora viene de una tienda europea, con adaptador |
| Rueda trasera | Comprada | Impresa |
| Sensores laterales | Miraban recto hacia abajo | Inclinados hacia fuera: ven la escalera antes |
| Vuelco | 33° | 37° con Raspberry y 36° con Redmi |
| Consejo | Codex, Gemini y Claude | También Copilot |
| Total por robot | Unos 432 € | Unos 406 € con Raspberry y unos 206 con el Redmi |

**De la 3.2 a la 3.3:** escaleras y varias plantas, seis sensores de desnivel, dos ojos de 32 mm, cuentas del segundo robot y medición de Claude.

**De la 3.1 a la 3.2:** actualizaciones de todo desde la app y por cable, y las pequeñas solas; revisión con Codex y Gemini; tarjeta de 64 GB; expansor; velocidad máxima de 0,25 m/s; botón rojo que corta también el cuello; y las ruedas se prueban antes que la cabeza.

**De la 3 a la 3.1:** Claude pasó a responder desde el robot, la Raspberry subió de 2 a 4 GB, se añadieron cuatro patines para que no vuelque y se explicó la opción del móvil.

Las tablas siguientes comparan la versión 2 con la actual.

## Lo que pediste

| Pediste | Cómo queda |
|---|---|
| Altavoz para hablar | Ya lo llevaba y sigue: 3 W. Solo la música sale por tus altavoces |
| Que responda sin portátil ni torre | Lleva una Raspberry Pi 5 de 4 GB. Necesita wifi con internet para Claude y Gemini |
| PIN para confirmar que eres tú | Añadido en la app y la web, con 6 cifras |
| Volver a 8 h y bajar el precio de la batería | Unas 8 h y media, con celdas montadas por ti por unos 34 € |
| Mapa y seguirte sin la torre | Lo calcula el robot |
| ¿Tres ESP32? | Queda una |
| ¿Dos pantallas? | Siguen siendo dos: son más grandes, más nítidas y algo más baratas |
| Mirar a los lados con el cuello | Segundo servo: 70° a cada lado |
| Ruedas locas | Una de 40 mm en lugar de dos pequeñas |
| Consultar al consejo | Hecho dos veces, la segunda con Codex. Resumen en el apartado 7.1 de [DISENO.md](DISENO.md) |
| Explicar cada pieza | [PIEZAS.md](PIEZAS.md) |

## Presupuesto

| | Antes | Ahora |
|---|---|---|
| Por robot | Unos 237 € | Unos 406 € |
| Los dos | Unos 475 € | Unos 811 € |
| Ordenador para la casa del segundo robot | 0 € con uno viejo; si no, desde 135 € | No hace falta |
| Lo mínimo reutilizando | Unos 127 €, con móvil viejo | Unos 363 € con Raspberry de 4 GB, 324 con la de 2 GB o 206 con el Redmi |

## Piezas

| Pieza | Antes | Ahora |
|---|---|---|
| Cerebro | La torre | Raspberry Pi 5 de 4 GB, disipadores y tarjeta: 157,89 € |
| Placas ESP32 | Tres, la cámara y un expansor: 29,37 € | Una y un expansor: 8,90 € |
| Cámara | Incluida en una ESP32 | Aparte, con cable: 12,90 € |
| Cuello | Un servo: 3,45 € | Dos: 6,90 € |
| Apoyo | Dos ruedas pequeñas | Una de 40 mm y cuatro patines |
| Láser | 24,19 € | 25,67 €, con adaptador |
| Batería | 20.000 mAh y 30 W: 35,24 € | Seis celdas, cargador y protección: unos 34 € |
| Envíos | 14,75 € | 30,80 €, por dos tiendas más |

## Funciones

| Tema | Antes | Ahora |
|---|---|---|
| Proyectos con la torre apagada | No | Uno pequeño en el robot; para los grandes enciende la torre |
| Si se cuelga el cerebro | No había segunda placa de seguridad | La ESP32 empieza a frenar a los 0,15 s |
| Mapa, conversaciones y personas | En la torre | En el robot, con copia en la torre |
| Programa de navegación | ROS 2 en la torre | Uno propio y ligero en el robot; ROS 2 de plan B |
| Altura | 25 cm | 26 cm |
| Primera compra | Cabeza, 64 € | Batería y ESP32, unos 39 € |
| Instalar Ubuntu en la torre | Fase 0 | Fase 2 |

## Lo que empeora

- Cuesta unos 169 € más por robot y se aleja de los 100 €.
- La autonomía estimada baja de unas 13 h a unas 9, o 7 y media si gasta más de lo previsto.
- Con un móvil viejo, Claude y Gemini sin la torre dependen de montajes no oficiales.
- Con la torre apagada, los niños y las visitas solo tienen órdenes sencillas, juegos y cuentos guardados.
- Al principio no podrás interrumpirlo con la voz mientras habla.

No se ha cambiado ningún archivo de Sofía. Tampoco se ha comprado, instalado ni construido nada.
