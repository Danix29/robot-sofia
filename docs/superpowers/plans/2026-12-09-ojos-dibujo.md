# Ojos de dibujo animado: plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sustituir los dos óvalos azules por ojos de dibujo animado (iris, pupila, brillos, párpados, cejas) con un color por estado, como la maqueta `maquetas/ojos.html` (estilo «Dibujo animado»).

**Architecture:** `nucleo/Ojos.kt` calcula por imagen los parámetros de cada ojo con muelles (como hoy) y `Cuadro.pintar` los dibuja a través de `Lienzo`, que gana cuatro operaciones. `VistaOjos` (Android) implementa `Lienzo` con `Canvas`; las pruebas lo implementan con AWT.

**Tech Stack:** Kotlin 2.5, JUnit (kotlin.test), Android Canvas, Gradle 9.9 (JDK 21 de `C:\Claude\.tools`).

**Spec:** `docs/superpowers/specs/2026-12-09-ojos-dibujo-design.md`

## Global Constraints

- Sin dependencias nuevas.
- `Director` no se toca: decide qué `Gesto` hay; este plan solo cambia cómo se ve cada uno.
- Medidas en milímetros (`mm` = píxeles por mm). Las de la maqueta (en píxeles de una pantalla de 720 px de alto) se pasan a mm dividiendo entre 10,25.
- Colores exactos: TRANQUILO `#4fb8ff`, ATENTO y ESCUCHA `#35e0a1`, PIENSA `#a77bff`, HABLA `#ffb347`, CONTENTO `#ff7eb6`, NO_ENTIENDE `#ffd84a`, FALLO `#ff5a4f`, SIN_CEREBRO `#8a929c`, DORMIDO `#2b5f7a`, SIN_MICROFONO `#4fb8ff`.
- Fluido en el Redmi: 25 imágenes por segundo como mínimo. En `VistaOjos`, nada de `new` en cada imagen, salvo un `RadialGradient` cuando cambien el color o el radio.
- Kotlin con `-Werror`. Pruebas: `./gradlew :nucleo:test` desde `android/`, con `. ..\herramientas\entorno.ps1` cargado.
- Commits sin líneas de coautoría de Claude.

## Review Focus

1. Mirada al extremo (la cara en el borde de la cámara) con un gesto que también mueve los ojos, como NO_ENTIENDE: el iris no debe quedar fuera del ojo, y ningún ojo debe salirse de la pantalla. → `el iris nunca se sale de su ojo` (Tarea 1) y la prueba de bordes que ya existe.
2. Cambio rápido de gesto a mitad de transición, de ESCUCHA a PIENSA y a HABLA en menos de 300 ms: el color no debe dar saltos raros ni quedar fuera de 0–255. → `el color cambia poco a poco y sin pasarse` (Tarea 1).
3. Volumen de voz exagerado: `nivel(5f)` llega recortado a 1 y el iris no puede desbordar. → incluido en `el iris nunca se sale de su ojo`.
4. Pantalla más pequeña que la del Redmi (por ejemplo 1280 × 600): los ojos y las cejas deben caber. → `las cejas caben en una pantalla pequeña` (Tarea 1).
5. Pasar de una cara a nadie: la mirada vuelve a los pequeños saltos sin pegar un brinco de golpe. → `sin cara mira alrededor con pequeños saltos` (Tarea 1).

---

### Task 1: Parámetros de los ojos nuevos en `nucleo`

**Files:**
- Modify: `android/nucleo/src/main/kotlin/es/sofia/robot/Ojos.kt`
- Test: `android/nucleo/src/test/kotlin/es/sofia/robot/OjosTest.kt`

**Interfaces:**
- Produces:
  - `class Ojo(x, y, ancho, alto, parpado, sonrisa, inclinacion, color: Int, irisX: Float, irisY: Float, iris: Float, pupila: Float, cejaX: Float, cejaY: Float, cejaGrados: Float, cejaAncho: Float)`. `iris` y `pupila` son radios en px; `parpado` y `sonrisa` son fracciones de 0 a 1; `cejaY` es el centro de la ceja en px. Se quita `borde`.
  - `val Ojo.visible: Float` = `alto * (1 - parpado - sonrisa).coerceIn(0f, 1f)`.
  - `enum class Adorno { NADA, PUNTOS, ONDA }`.
  - `Cuadro(izquierdo, derecho, barraRoja, camaraEncendida, adorno: Adorno, nivel: Float, ahoraMs: Long, ancho, alto, mm)`.
  - `Ojos.sinCara()`: no hay cara; la mirada pasa a pequeños saltos. `Ojos.mirar(x, y)` vuelve a seguir una cara.
  - El resto de `Ojos` y `Gesto` no cambia.

Valores en mm, sacados de la maqueta (px / 10,25):
- Ojo: ancho 36 y alto 45 (los dos × el factor de la cara), separación 39 entre centros.
- Mirada del ojo entero: 6,8 en x y 4,4 en y. El iris se desplaza dentro del ojo `mirada × 0,16 × ancho` en x y `× 0,12 × alto` en y.
- Iris: radio 12 × factor de iris. Al escuchar, × (1 + 0,08 · nivel). La pupila es `iris × (pupila + (HABLA ? 0,06 · nivel : 0))`.
- Alto al escuchar: × (1 + 0,06 · nivel).
- Ceja: centro 3,9 mm por encima del borde de arriba del ojo, más el `cejaY` de la cara. Ancho 0,72 × ancho del ojo.
- Ladeo al escuchar: 0,6. Desnivel de NO_ENTIENDE: 2,5 (el ojo izquierdo sube y el derecho baja).

Caras (iris, pupila, párpado de arriba, inclinación en grados, párpado de abajo, ceja en grados, cejaY en mm, alto, ancho, mirada fija):
- TRANQUILO: 1,00 · 0,42 · 0,08 · 0 · 0 · 0 · 0 · 1,00 · 1,00 · —
- ATENTO y ESCUCHA: 1,08 · 0,55 · 0 · 0 · 0 · −4 · −1,4 · 1,10 · 1,04 · —
- PIENSA: 0,95 · 0,36 · 0,22 · 6 · 0,05 · 8 · −0,6 · 0,92 · 1,00 · (0,75, −0,8)
- HABLA: 1,00 · 0,44 · 0,06 · 0 · 0,16 · −2 · −0,4 · 0,96 · 1,00 · —
- CONTENTO: 1,04 · 0,48 · 0 · 0 · 0,46 · −6 · −1,2 · 1,00 · 1,04 · —
- NO_ENTIENDE: 0,96 · 0,40 · 0,16 · −4 · 0 · 10 · −0,8 · 0,94 · 1,00 · (−0,3, 0,1)
- FALLO: 0,92 · 0,34 · 0,30 · −14 · 0 · −14 · 0,6 · 0,90 · 1,00 · —
- SIN_CEREBRO: 0,90 · 0,30 · 0,34 · 8 · 0 · 10 · 0,8 · 0,85 · 1,00 · (0, 0,5)
- DORMIDO: 0,90 · 0,30 · 0,94 · 0 · 0,04 · 0 · 1,0 · 0,80 · 1,02 · (0, 0,4)
- SIN_MICROFONO: igual que TRANQUILO.

Comportamiento:
- El color va por 3 muelles (r, g, b), redondeados y recortados a 0–255. Los muelles siguen con `FUERZA = 20`.
- Parpadeo cada 2500–6500 ms; uno de cada cinco es doble, con el segundo 220 ms después; dura 170 ms. Dormida no parpadea (`abierto = 1`).
- Saltos sin cara: un objetivo nuevo cada 900–3100 ms, con x en ±0,25 e y en ±0,175 (en unidades de mirada), sacado de `azar`.
- `Adorno`: PUNTOS en PIENSA; ONDA en HABLA y ESCUCHA; NADA en el resto.

- [ ] **Step 1: Reescribir las pruebas de `OjosTest`.** Se cambian las que dependen del aspecto viejo y se añaden las nuevas. Las de pantalla, cámara, barra roja, vaivén y salto de tiempo se quedan como están.

```kotlin
@Test fun `tranquila tiene ojos de 36 por 45 milimetros`() { val o = ojos().estable(Gesto.TRANQUILO).izquierdo; assertEquals(36f, o.ancho / mm, 1f); assertEquals(45f, o.alto / mm, 1f) }
@Test fun `cada estado tiene su color`()                     // tabla de Global Constraints, comparada con derecho.color tras estable(g)
@Test fun `el color cambia poco a poco y sin pasarse`()      // ESCUCHA→PIENSA→HABLA cada 100 ms: a los 33 ms el color aún no es el final; cada canal siempre en 0..255; a los 1500 ms es exacto
@Test fun `al escuchar el iris crece con la voz`()           // ESCUCHA: iris(nivel 0,6) − iris(nivel 0) > 0,3 mm
@Test fun `al hablar la pupila late con la voz`()            // HABLA: pupila(nivel 0,6) − pupila(nivel 0) > 0,3 mm
@Test fun `contenta sube el parpado de abajo`()              // CONTENTO: sonrisa ≥ 0,4; TRANQUILO: sonrisa < 0,01
@Test fun `pensando mira arriba a un lado`()                 // PIENSA: irisX > x + 1 mm e irisY < y − 1 mm en los dos ojos
@Test fun `el iris nunca se sale de su ojo`()                // todos los gestos × mirar(±1, ±1) × nivel(5f): |irisX − x| ≤ 0,2·ancho, |irisY − y| ≤ 0,2·alto, iris ≤ 0,5·min(ancho, alto)
@Test fun `las cejas caben en una pantalla pequeña`()        // Ojos(1280f, 600f, 8f, …), todos los gestos: cejaY − 1 mm ≥ 0
@Test fun `sin cara mira alrededor con pequeños saltos`()    // sinCara(), 20 s a 30 fps: irisX toma ≥ 4 valores separados > 0,3 mm, y |x − centro| ≤ 0,3 · 6,8 mm + vaivén; tras mirar(1,0) y sinCara() ningún paso de 33 ms mueve x más de 1,5 mm
@Test fun `piensa con puntos y habla con onda`()             // adorno: PIENSA → PUNTOS; HABLA y ESCUCHA → ONDA; el resto → NADA
@Test fun `parpadea cada 2,5 a 6,5 segundos`()               // 2 min: cierres = visible < 0,3·alto normal; huecos ∈ 150..400 ms (doble) o 2450..6800 ms; ≥ 1 doble; entre 18 y 60 cierres
@Test fun `dormida no parpadea`()                            // DORMIDO: visible < 6 mm en todo momento entre 1 y 20 s
@Test fun `al oir su nombre se abren en menos de 0,3 segundos`() // como hoy, con visible en lugar de alto
@Test fun `dibuja todos los gestos`()                        // build/ojos.png; en la celda de TRANQUILO, > 2000 píxeles a menos de 40 por canal de #4fb8ff
```

`LienzoAwt` implementa también las 4 operaciones nuevas de la Tarea 2: `recortar` con `g.clip`, `soltar` restaurando el clip guardado, `degradado` con `RadialGradientPaint` y `linea` con `Path2D` y `BasicStroke(CAP_ROUND)`.

- [ ] **Step 2:** Run `./gradlew :nucleo:test --tests "*OjosTest"`. Expected: FAIL; no compila por `Adorno`, `iris`, `sinCara`…
- [ ] **Step 3:** Implementar los parámetros en `Ojos.kt`. `PARTES` pasa a incluir iris, pupila, ceja (grados e y), ladeo, desnivel y r, g, b. `sinCara()` y `mirar()` cambian un `private var cara: Boolean`.
- [ ] **Step 4:** Run `./gradlew :nucleo:test --tests "*OjosTest"`. Expected: PASS (salvo `dibuja todos los gestos`, que se cierra en la Tarea 2).
- [ ] **Step 5:** Commit `feat: parámetros de los ojos de dibujo animado`.

### Task 2: Dibujo en `Cuadro.pintar` y `Lienzo`

**Files:**
- Modify: `android/nucleo/src/main/kotlin/es/sofia/robot/Ojos.kt` (`Lienzo`, `Cuadro`)
- Test: `android/nucleo/src/test/kotlin/es/sofia/robot/OjosTest.kt`

**Interfaces:**
- Consumes: `Ojo`, `Cuadro` y `Adorno` de la Tarea 1.
- Produces: en `Lienzo`, además de lo que ya tiene:
  - `fun recortar(x: Float, y: Float, ancho: Float, alto: Float)`: a partir de aquí solo se pinta dentro de ese óvalo.
  - `fun soltar()`: quita el último recorte.
  - `fun degradado(x: Float, y: Float, radio: Float, centro: Int, medio: Int, borde: Int)`: círculo con degradado radial, paradas en 0, 0,55 y 1.
  - `fun linea(xy: FloatArray, n: Int, grosor: Float, color: Int)`: polilínea con los `n` primeros puntos de `xy` (x0, y0, x1, y1…), con puntas redondas.

Orden de pintado de cada ojo (`lado` = −1 a la izquierda, 1 a la derecha; R = iris, P = pupila; los colores claro y oscuro mezclan el color con blanco o negro):
1. `recortar(x, y, ancho, alto)`.
2. Fondo: `elipse` del tamaño del ojo con el color × 0,16.
3. Iris: `degradado(irisX, irisY, 1,05 R, color 55 % hacia blanco, color, color × 0,55)`.
4. Pupila: `elipse` 2P × 2P en `#05070a`.
5. Brillos: `elipse(irisX − 0,38 R, irisY − 0,42 R, 0,44 R, 0,34 R, blanco al 95 %)` y `elipse(irisX + 0,35 R, irisY + 0,32 R, 0,16 R, 0,16 R, blanco al 60 %)`.
6. Borde: `aro(x, y, ancho, alto, 0,8 mm, color al 35 %)`.
7. Párpado de arriba: `rectangulo(x, y − alto/2 + alto·parpado − alto, 2·ancho, 2·alto, inclinacion · lado, negro)`.
8. Párpado de abajo, si `sonrisa > 0,01`: `elipse(x, y + alto/2 + alto·(0,9 − sonrisa), 2,2·ancho, 1,9·alto, negro)`.
9. `soltar()`.
10. Ceja: 9 puntos de la curva cuadrática (−cejaAncho/2, 0,8 mm), control (0, −1,2 mm), (cejaAncho/2, 0,8 mm), girados `cejaGrados · −lado` alrededor de (x, cejaY); `linea` de 1,6 mm al color al 80 %.

Después de los ojos:
- PUNTOS: 3 círculos de 1,1 mm de radio en `x = ancho/2 + (i − 1) · 3,9 mm`, `y = alto − 3,5 mm − a · 0,8 mm`, con `a = max(0, sin(ahoraMs/250 − 0,9 i))` y alfa `0,25 + 0,75 a`.
- ONDA: 41 puntos entre −15,6 y 15,6 mm del centro, `y = alto − 3,5 mm + sin(x_mm · 0,57 + ahoraMs/90) · 2,5 mm · nivel · cos(x/15,6 · π/2)`; `linea` de 0,5 mm al color al 80 %. El búfer de puntos es un `FloatArray` del `Cuadro`.
- Al final, la barra roja y el punto de cámara, como hoy.

- [ ] **Step 1:** Añadir a `OjosTest` `al pintar recorta cada ojo y lo suelta`, con un `Lienzo` que anota las llamadas. Por ojo debe haber exactamente un `recortar` seguido después de un `soltar`, sin otro `recortar` entre medias, y una `linea` para la ceja. Con PIENSA, 3 `elipse` de puntos después del segundo `soltar`. Con HABLA y nivel 0,5, una `linea` de 41 puntos.
- [ ] **Step 2:** Run `./gradlew :nucleo:test --tests "*OjosTest"`. Expected: FAIL.
- [ ] **Step 3:** Implementar `Lienzo` y `Cuadro.pintar` según el orden de arriba.
- [ ] **Step 4:** Run `./gradlew :nucleo:test`. Expected: PASS en todas las pruebas de `nucleo`. Abrir `android/nucleo/build/ojos.png` y compararlo con la maqueta.
- [ ] **Step 5:** Commit `feat: dibujo de los ojos de dibujo animado`.

### Task 3: `VistaOjos` en Android

**Files:**
- Modify: `android/app/src/main/kotlin/es/sofia/robot/app/VistaOjos.kt`

**Interfaces:**
- Consumes: `Lienzo` (Tarea 2) y `Ojos.sinCara()` (Tarea 1).

- [ ] **Step 1:** Implementar las operaciones nuevas:
  - `recortar`: `canvas.save()`, después `clipPath` con un `Path` reutilizado (`reset` + `addOval`).
  - `soltar`: `canvas.restore()`.
  - `degradado`: `RadialGradient` guardado y rehecho solo si cambian los colores o el radio (redondeado a px); la posición va con `canvas.translate` en lugar de crear otro shader.
  - `linea`: un `Path` reutilizado, `Paint` con `STROKE` y `Cap.ROUND`.
- [ ] **Step 2:** En `onDraw`, si `f.mirada == null` llamar a `o.sinCara()`; si no, `o.mirar(x, y)`. Se quita `CENTRO`.
- [ ] **Step 3:** Run `./gradlew :nucleo:test :app:lintDebug :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`, sin errores de lint.
- [ ] **Step 4:** Probar en el simulador con `-Pemulador` y el cerebro de prueba: escuchar, pensar y hablar cambian de color y de forma; las imágenes por segundo del registro son ≥ 28.
- [ ] **Step 5:** Commit `feat: ojos de dibujo animado en la pantalla`.
- [ ] **Step 6:** Compilar para el Redmi (`./gradlew :app:assembleDebug`), copiar el APK a Descargas del Redmi y apuntar en `docs/pruebas/redmi-mesa.md` que hay que mirar las imágenes por segundo en «Estado» del menú.
