# Ojos de dibujo animado para el Redmi

## Para qué

Al usuario le parecen sosos los ojos actuales, que son dos óvalos azules. Quiere más expresividad: iris, pupila y brillos, y que se note de lejos si Sofía escucha, piensa o habla. Cada estado tendrá su color. Eligió el estilo «Dibujo animado» de la maqueta `maquetas/ojos.html`.

## Objetivos

- Cada ojo tiene el blanco oscuro del color del estado, un iris con degradado, la pupila, dos brillos, párpado de arriba, párpado de abajo y una ceja.
- Cada estado tiene un color y una forma, como en la maqueta:

| Gesto en la app | Color | Forma |
|---|---|---|
| TRANQUILO | azul `#4fb8ff` | párpado un poco caído; mira alrededor con pequeños saltos |
| ATENTO, ESCUCHA | verde `#35e0a1` | ojos más grandes, cejas arriba, pupila dilatada; el iris crece con la voz; ojos algo ladeados |
| PIENSA | morado `#a77bff` | mira arriba a un lado, párpados medio caídos, tres puntos que laten abajo |
| HABLA | naranja `#ffb347` | ojos sonrientes (párpado de abajo); pupila y onda abajo al ritmo de la voz |
| CONTENTO | rosa `#ff7eb6` | ojos en forma de ^ ^ |
| NO_ENTIENDE | amarillo `#ffd84a` | un ojo más alto que el otro, cejas en duda |
| FALLO | rojo `#ff5a4f` | cejas enfadadas, párpados inclinados |
| SIN_CEREBRO | gris `#8a929c` | mira abajo, párpados caídos |
| DORMIDO | azul oscuro `#2b5f7a` | casi cerrados |
| SIN_MICROFONO | azul del reposo | con la barra roja, como ahora |

- El paso de un estado a otro se anima con muelles, y el color cambia poco a poco.
- Parpadea cada 2,5 a 6,5 s; una de cada cinco veces, dos veces seguidas.
- Se conservan cuatro cosas de ahora: la mirada que sigue a la cara de la cámara, el vaivén que evita marcar la pantalla, la barra roja y el punto de cámara.

## Lo que no se hace

- No se cambia cuándo se pone cada gesto: eso lo decide `Director` y no se toca.
- No se añade sonido ni vibración.
- No se toca la voz: es un asunto aparte, en Sofía del PC.

## Lo que sería un fracaso

- Que vaya a tirones en el Redmi: menos de 25 imágenes por segundo, o que caliente más que ahora.
- Que no se distinga escuchar, pensar y hablar a 2 m de distancia.

## Formas de hacerlo

1. **Dibujar en Kotlin, ampliando `Lienzo`** con degradados, recortes y curvas. Toda la lógica sigue en `nucleo`, que se prueba sin Android. Se elige esta.
2. Meter la maqueta HTML en un WebView dentro de la app. Quedaría idéntica y sería rápido de hacer, pero carga un navegador entero en un móvil de 2 GB, gasta más batería y obliga a pasar los datos por JavaScript.
3. Animaciones hechas de antemano, con imágenes o Lottie. Pesan más y no pueden seguir la mirada ni el volumen de la voz.

## Cómo, a grandes rasgos (decisión mía)

- `Ojos.kt` pasa a calcular los parámetros de la maqueta por estado: color RGB, tamaño del iris y de la pupila, párpado de arriba con su inclinación, párpado de abajo, ángulo y altura de la ceja, alto y ancho, desnivel y ladeo. Para el color se añaden 3 muelles más.
- `Lienzo` gana tres operaciones: recortar a un óvalo, rellenar un círculo con degradado radial y trazar una curva. `VistaOjos` las implementa con `Canvas` (`clipPath`, `RadialGradient`, `Path`), sin crear objetos en cada imagen.
- Las medidas siguen en milímetros, como ahora, para que se vea igual en cualquier pantalla. Las de la maqueta se escalan a los 720 px de alto del Redmi.
- Los tres puntos de pensar y la onda de hablar se dibujan abajo, en el centro.

## Lo que queda para quien lo programe

- Ajustar los números finos en el Redmi real: grosor de la ceja y tamaño de los brillos.
- Las pruebas de `OjosTest` cambian: comprobarán el color de cada gesto, que la pupila crece con la voz al escuchar y que el párpado de abajo sube al estar contenta.
