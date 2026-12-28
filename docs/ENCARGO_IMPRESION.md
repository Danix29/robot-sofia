# Encargo de impresión 3D

Los archivos ya están hechos. Elige versión y envía a tu amigo **un solo archivo**:

| Versión | Archivo | Piezas | Plástico | Horas |
|---|---|---|---|---|
| Raspberry | [robot-raspberry.zip](../impresion/robot-raspberry.zip) | 47 | unos 1.090 g | unas 83 |
| Redmi A5 | [robot-redmi.zip](../impresion/robot-redmi.zip) | 46 | unos 1.110 g | unas 81 |

Dentro van los STL, dos imágenes y un `LEEME.txt` con los ajustes de cada pieza. La base es la misma. **Si quieres probar las dos cabezas en un solo robot**, basta con añadir la carpeta de la otra: unos 250 g más.

## Mensaje 1. Para enviar ya, con el ZIP

> ¡Hola! Te paso los archivos del robot. Dentro hay un LEEME con los ajustes de cada pieza, que ya están giradas como deben ir en la cama.
>
> **De momento imprime solo la carpeta 1-PRUEBAS.** Son unos 30 g y 2 o 3 horas, y sirve para comprobar que encajan el motor, el láser y el móvil antes de gastar más plástico. Cuando lo confirme, seguimos con el resto.
>
> ¿Me dices también esto?
> 1. ¿Qué impresora tienes y qué tamaño máximo imprime? Si no llega a 220 × 220 mm, hay una carpeta con las piezas grandes partidas.
> 2. ¿Tienes PETG blanco mate o lo compro yo? Hace falta algo más de 1 kg.
> 3. ¿Cuánto quieres cobrarme por el uso y el desgaste?
>
> En total son unos 1,1 kg y unas 80 horas a velocidad moderada, bastante menos si la tuya es rápida. El material y la luz los pago yo. ¡Gracias!

## Qué comprobar con las pruebas

| Pieza | Está bien si… |
|---|---|
| `prueba_encajes` | El motor se atornilla por sus dos agujeros, el servo entra en el hueco rectangular, el inserto M3 agarra en uno de los dos cilindros y el sensor de ultrasonidos entra en el agujero grande |
| `prueba_laser` | Los cuatro postes coinciden con los agujeros del láser |
| `prueba_marco_redmi` | El móvil entra con 1 mm de espuma alrededor |

Si algo no encaja, dime cuánto sobra o falta: se cambia un número y se generan los archivos de nuevo.

## Mensaje 2. Cuando encajen las pruebas

> ¡Encaja todo! Ya puedes imprimir el resto. Empieza por 2-BASE y deja para el final la cabeza y la base de carga. Dentro de 2-BASE usa solo una de las dos carpetas de cama. Dime los gramos y las horas reales para pagarte lo justo.

**Antes de enviarlo:** pasa la prueba de las alfombras de la fase 1b. Si hubiera que cambiar de motores, cambiarían sus soportes.

## Coste por robot

| Concepto | Cálculo | Euros |
|---|---|---|
| Plástico | 1,1 kg a unos 15 €/kg | unos 16,50 |
| Luz | 83 h × 120 W = 10 kWh a 0,32 €/kWh | unos 3,20 |
| **Material y luz** | | **unos 20** |
| Desgaste y tiempo de tu amigo | Lo que acordéis | Aparte |

Una bobina de 1 kg se queda corta por poco. Si hay que comprar, dos bobinas, unos 30 €, dan casi para el segundo robot.

## Lo que no está comprobado

Las medidas del láser salen de un modelo 3D libre que coincide con una pieza ya usada en otro robot. Las del motor, de una ficha; los vendedores avisan de que cambian entre lotes. Las pantallas y la cámara se sujetan con bridas que admiten varios modelos. **Por eso existe la carpeta de pruebas.**
