# Batería hecha por ti

8 de diciembre de 2026. Sustituye a la batería externa de 66 €. La había elegido cerrada pensando en los niños y en evitarte soldar litio. Como ya sueldas y los niños no viven en casa, esta sale mejor: **unos 34 €**, dura lo mismo y no corta la corriente al enchufarla.

## Qué comprar

| Pieza | Cantidad | € |
|---|---|---|
| Celda Samsung 35E de 3.500 mAh | 6 con Raspberry, 4 con Redmi | 3,19 cada una en [Batterybro](https://batterybro.es/producto/samsung-inr18650-35e-3500mah-8a/) |
| Protección 2S de 10 A, con conexión central | 1 | 3, estimado |
| Cargador USB-C IP2326 **configurado para 2S** | 1 | 3,89 |
| Reductor a 5 V y 5 A | 1 | 2,49 |
| Fusible de 7,5 A con portafusible, lengüetas, aislantes, sonda de temperatura y funda | | 5, estimado |

Seis celdas, con el resto, son **unos 34 €** más envío. Compra las celdas juntas, nuevas e iguales.

## Cómo se conecta

```
        grupo 1 (3 celdas en paralelo)      grupo 2 (3 celdas en paralelo)
  −  ──────[ − ● ● ● + ]────────┬────────────[ − ● ● ● + ]──── FUSIBLE ──  +
  │                          centro                                      7,5 A │
  └───────── B− ─────────── BM ──────────── PROTECCIÓN 2S ────────── B+ ───────┘
                                     P−  │  P+
                                         ├──► cargador USB-C ◄── cable o base de carga
                                         └──► interruptor general
                                                ├──► reductor 5,1 V ──► Raspberry o Redmi, ESP32 y láser
                                                └──► parada roja ──► ruedas y cuello
```

- **De 6,6 a 8,4 V.** El control de motores barato admite hasta 10,8, y el cargador equilibra los dos grupos.
- El cargador va **antes** del interruptor, para cargar con el robot apagado. Su hilo de equilibrado va al centro.
- El cuello no puede recibir 8 V: lleva su propia salida de 5 V, también detrás de la parada roja.

**Pega:** tus motores son de 12 V, y a 6,6 V giran a cerca de la mitad. Calculo 0,39 m/s sin carga, y necesitamos 0,25. Codex duda de que suban bien a la alfombra; Gemini y el asesor de Claude creen que sí. **Se comprueba en la fase 1b**, antes de imprimir el cuerpo. Si se quedan cortos, se cambia a motores de 6 V o a tres grupos en serie, con otro cargador.

## Cuánto dura

72 Wh, de los que llegan al robot unos 58.

| | Nueva | Con un 20 % de desgaste |
|---|---|---|
| Raspberry, uso normal a 5,7 W | unas 10 h | unas 8 h |
| Siguiéndote sin parar, 13 W | unas 4 h y media | unas 3 h y media |

Con margen para volver a la base son algo menos: **unas 8 h y media al principio**. Recargar un día de uso en la base lleva de 7 a 8 h con el robot dormido.

## Cuándo avisa y cuándo corta

| Tensión | Qué hace |
|---|---|
| 8,2 V | La ESP32 corta la carga. La reanuda a 7,8 |
| 7,0 V | Vuelve a la base |
| 6,6 V | Deja de mover las ruedas |
| 6,4 V | Se apaga ordenadamente |
| Menos | Salta la protección; es el último recurso |

Cortar a 8,2 V es obligatorio: con el robot encendido, el cargador puede no darse cuenta de que ha terminado.

## Montarla sin riesgos

**No sueldes directamente sobre las celdas.** El calor daña por dentro y puede provocar un incendio días después. Pide las celdas **con lengüetas soldadas por puntos**, o que te las pongan en una tienda de baterías, y suelda el cable a la lengüeta.

1. Trabaja sobre cerámica o ladrillo, sin anillos ni reloj, con un cubo de arena cerca y alguien en casa.
2. Mide cada celda. Entre las tres de un grupo no debe haber más de 0,02 V de diferencia.
3. Pon un aro aislante en cada polo positivo.
4. Une los dos grupos y deja a la vista **un solo polo cada vez**; tapa el resto con cinta de kapton.
5. Conecta la protección en este orden: B−, centro y B+.
6. Pega la sonda de temperatura entre dos celdas.
7. Envuélvela con papel aislante y funda termorretráctil.
8. **El fusible se pone al final.**

## Pruebas antes de meterla en el robot

- [ ] Los dos grupos miden lo mismo, con menos de 0,03 V de diferencia.
- [ ] Tras 48 h en reposo no ha bajado más de 0,01 V.
- [ ] Reductor ajustado a 5,1 V **antes** de conectar la Raspberry.
- [ ] 5 A durante 10 s: nada pasa de 45 °C.
- [ ] Primera carga vigilada, sin dejarla sola.
- [ ] Con el robot encendido, la ESP32 corta la carga a 8,2 V.
- [ ] Enchufar y desenchufar el cargador 50 veces: la Raspberry no se reinicia.

**Desecha una celda** si tiene golpes, llega por debajo de 2,5 V, se calienta en reposo o pierde tensión sola. Llévala a un punto limpio, nunca a la basura.

**Fuentes:** [control de motores](https://www.ti.com/lit/ds/symlink/drv8833.pdf), [cargador IP2326](https://done.land/components/power/powersupplies/battery/chargers/charge/powermanagementics/ip2326/).
