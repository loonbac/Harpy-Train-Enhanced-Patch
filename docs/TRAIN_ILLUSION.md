# La ilusión del tren en movimiento (Wathe/Harpy) y el mapa del Localizador

Documento de investigación (Parte A). Solo describe hechos verificables en los jars
originales (`libs/wathe-1.4.1-1.21.1.jar`, `libs/harpy-express-1.0.18.jar`, usados
solo para compilar; no se modifican) y en su estructura. La propuesta de cambio
para el minimapa va al final y **no está implementada**.

## 1. Cómo logra el mod base la ilusión de que el tren se mueve

En el código del mod base **no hay scroll de bloques del mundo**: nadie desplaza,
teletransporta ni reconstruye el tren ni el decorado tick a tick.

- `TrainWorldComponent` (`dev.doctor4t.wathe.cca`, wathe) es un componente CCA con
  campos `speed:int`, `time:int`, `snow`, `fog`, `hud` y `timeOfDay`, persistidos en
  NBT como `"Speed"`, `"Time"`, `"Snow"`, `"Fog"`, `"Hud"`, `"TimeOfDay"`
  (`javap -c` sobre la clase extraída del jar). Es `ServerTickingComponent` y
  `ClientTickingComponent`, pero no contiene lógica de desplazamiento de bloques.
- El único consumidor de `speed` en el código decompilado está en
  `GameWorldComponent.java:384-390`: si `trainComponent.getSpeed() > 0`, se limita
  la posición de los jugadores supervivientes a `areas.playArea`
  (`GameFunctions.limitPlayerToBox`). Es decir, `speed` actúa como **interruptor de
  confinamiento**, no como velocidad de scroll.
- Los puntos de (re)aparición y límites se guardan en `MapVariablesWorldComponent`
  (mismo paquete): `spawnPos`, `spectatorSpawnPos`, `readyArea`, `playArea`,
  `playAreaOffset`, `resetTemplateArea`, `resetPasteOffset`. El reset de partida
  pega una plantilla (`resetTemplateArea` + `resetPasteOffset`) y reubica a los
  jugadores; no hay movimiento continuo.
- Los efectos de mapa (`HarpyExpressTrainMapEffect`, `GenericMapEffect`,
  subclases Day/Night/Sundown/Lobby en `game/mapeffect`) personalizan nombres de
  cabinas (`grand_suite`, `cabin_suite`, `twin_cabin` aparecen como literales en
  `HarpyExpressTrainMapEffect`) y textos; tampoco desplazan el mundo.

Conclusión verificable: en el mod base el tren **permanece fijo en el mundo**. La
sensación de viaje la producen elementos que no son el desplazamiento del tren:
sonidos ambientales (`assets/wathe/sounds/ambient/train_horn.ogg`,
`train_inside.ogg`, `train_outside.ogg` en el jar de wathe), la hora del día
controlada por `timeOfDay`, nieve/niebla opcionales (`snow`/`fog`) y el propio
diseño del mapa (decorado exterior estático alrededor de los vagones). Si hay
decorado que «pasa» junto a las ventanas en alguna variante, estaría construido
como bloques fijos del mapa `harpy_christmas`/`harpy_express`, no movido por código
del mod: en los jars no hay `.nbt` de estructuras del tren (solo modelos
`template_*` de bloques decorativos), así que el mapa en sí es un mundo externo
al jar.

## 2. Dimensiones de `playArea` frente al ancho real del tren

`playArea` es un `Box` (''class_238'') configurable por mapa, cargado desde NBT del
componente. El valor **por defecto en código** (constructor de
`MapVariablesWorldComponent` en wathe 1.4.1, leído con `javap -c`) es:

| Campo | Valor por defecto |
| :--- | :--- |
| `spawnPos` | (-872.5, ?, -323.0), yaw 90° |
| `spectatorSpawnPos` | (-68.0, 133.0, -535.5), yaw -90°, pitch 15° |
| `readyArea` | (-1017.0, -1.0, -363.75) → (-813.0, 3.0, -357.25) |
| `playAreaOffset` | (963, 121, -175) |
| `playArea` | **(-140.0, 118.0, -550.5) → (230.0, 200.0, -520.5)** |
| `resetTemplateArea` | (-57.0, 64.0, -531.0) → (177.0, 74.0, -541.0) |

De ahí salen los números que nuestro `TrainMapTextures.playArea()` usa como
fallback: `Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5)`.

- En X: -140 → 230 = **370 bloques** de largo (sin contar el +0.5 de borde).
- En Z: -550.5 → -520.5 = **30 bloques** de ancho total.

`resetTemplateArea` mide 234 × 10 × 10 (X × Y × Z): es la plantilla que se pega al
resetear, mucho más estrecha en Z (10) que `playArea` (30).

El ancho real de los vagones **no aparece como constante en el mod base**: los
vagones son bloques del mapa externo, no entidades ni estructuras del jar. Lo que
sí es verificable es que `playArea` (30 en Z) es deliberadamente más ancha que el
tren: incluye el exterior inmediato (túnel/puente/escenografía) porque el
confinamiento de jugadores (`limitPlayerToBox`) y la muerte por caída
(`player.getY() < playArea.minY` → `FELL_OUT_OF_TRAIN`, ver
`GameWorldComponent.java:394-399`) necesitan ese margen. Nuestro minimapa hereda
ese criterio al anclar la capa estática a `playArea` completa.

## 3. Las franjas laterales azul claro / turquesa del minimapa

En el minimapa del Localizador aparecen dos franjas continuas azul claro y
verde-azulado/turquesa pegadas a ambos costados del tren. Son bloques **del mundo
del mapa** (escenografía exterior construida junto a los vagones: en mapas de este
tren lo habitual son bandas de agua/hielo y bloques de color tipo hormigón/lana
que simulan el balasto, el agua bajo el puente o el cielo reflejado), muestreados
por nuestro propio generador de texturas, no texturas inventadas. No hay una lista
de bloques exacta en el mod base porque el mapa es externo al jar: los bloques
exactos solo se pueden enumerar inspeccionando el mundo del mapa en juego (leer
los `BlockState` de las columnas de `terrainTexture`/`trainTexture` en las franjas).

Por qué se ven **fijas** en nuestro mod: la capa del tren (`trainTexture`) se
genera una sola vez sobre todo `playArea` (toda la caja, incluidos los costados) y
se dibuja estática sobre el terreno, que sí se desplaza por UV
(`TrainMapTextures.terrainTexture`, con `terrainU0Px`). Además, dentro de la caja
el terreno ni siquiera se muestrea: en la generación del terreno, las columnas
`insideTrain` (con un margen de 1 bloque respecto a `box.minX/maxX/minZ/maxZ` en
`TrainMapTextures.java:143-145`) se dejan a `null` (transparentes). Resultado:
todo lo que cae dentro de `playArea` —vagones **y** franjas laterales— queda
congelado en la capa estática, aunque en el mundo real del mod base esas franjas
forman parte del exterior inerte (el tren no se mueve; ver §1).

## 4. Qué habría que cambiar para que solo los vagones sean la capa estática

Solo documentado, sin implementar:

1. **Recortar la caja de la capa estática.** `trainTexture()` debería generar solo
   la franja ocupada por los vagones reales (su caja en X/Z dentro de `playArea`),
   no todo `playArea`. Las franjas laterales quedan fuera de esa caja y por tanto
   las muestrea el terreno, que se desplaza por UV.
2. **Sustituir el criterio `insideTrain`.** Hoy el terreno deja hueco con un margen
   fijo de 1 bloque desde los bordes de `playArea`. Debería usar la misma caja
   recortada de vagones: hueco solo donde la capa estática dibuja, y muestreo
   normal (incluidas las franjas laterales) en el resto.
3. **La caja de vagones hay que fijarla con datos del mapa**, no con una constante
   del mod base (no existe en el jar): se determina inspeccionando en juego qué
   columnas Z ocupan los vagones en cada mapa/variante (`harpy_christmas`,
   variantes extendidas, etc.) y se deja como constante por variante o derivada de
   `resetTemplateArea` (10 en Z en el valor por defecto, indicio verificable del
   ancho útil de la plantilla del tren).
4. **Implicaciones en el código actual:** `trainTexture()` cambiaría su origen y
   tamaño (menos columnas estáticas, clave de caché distinta); el quad del tren en
   `HeldTrainMap.drawTablet()` debería anclarse a la nueva caja recortada en vez de
   a `box.minX/minZ` completo; y el hueco `insideTrain` del terreno pasaría a la
   misma caja para que tren y terreno no se solapen ni dejen huecos.

## 5. Cómo se desplaza el escenario exterior en 3D en el cliente (fórmula exacta)

Investigación posterior sobre el renderizador de cliente de wathe 1.4.1
(`libs/wathe-1.4.1-1.21.1.jar`, clases extraídas y leídas con `javap -c`; el jar de
harpy-express aporta los puentes `WatheClientMixin`/`WheelTrainTimeMixin`). La
ilusión del tren en movimiento **sí desplaza el escenario**, pero en tiempo de
renderizado, por sección de chunk, sin mover ni un solo bloque del mundo:

- `TrainWorldComponent` (CCA, wathe): `speed:int` (lo fija el mapa/comando
  `SetVisualCommand`) y `time:int`. En `clientTick()`/`serverTick()` llama a
  `tickTime()`: si `speed > 0`, `time++` (1 por tick de cliente); si `speed == 0`,
  `time = 0`. Es el mismo contador que usan las ruedas
  (`WheelBlockEntityRenderer`: ángulo = `(time + partialTick) * speed * 0.9`).
- `WatheClient.getTrainSpeed()` = `(float) trainComponent.getSpeed()`;
  `isTrainMoving()` = `trainComponent != null && getSpeed() > 0`.
- `SceneryWorldRendererMixin.wathe$renderScenery` (mixin cliente sobre
  `WorldRenderer.render`): si `!isTrainMoving()` no hace nada. Para cada sección
  de chunk (`class_846$class_851`) con origen `secPos`, sea
  `relX = secPos.getX()/16 - cameraChunkX` (en secciones):
  - `relX <= -8`: desplaza la sección `512+116` bloques en Y y `240` en Z
    (sinusoide hacia el jugador: primero hacia arriba, luego hacia abajo).
  - `relX >= 8`: desplaza `512-116` en Y y `-240` en Z.
  - `|relX| < 8`: sin desplazamiento salvo que la sección esté sobre la vía
    (`secPos.getZ() >= 4`, vía construida): entonces aplica el wrap en X.
  - El wrap en X (la parte que nos importa): con
    `t = trainComponent.getTime() + tickDelta(1)` y `speed = getTrainSpeed()`,
    `shiftX = wrap(centered)`, donde
    `centered = (xPart - 512) + (t / 73.8f) * speed` y
    `shiftX = centered - (centered % 1536) - 768` en el lado izquierdo
    (espejado con `+512` en el derecho). Es decir: **offset = ((t/73.8)*speed)
    envuelto módulo 1536 y recentrado en 768**, constante por sección: el
    scenery salta de un extremo al otro sin que el jugador lo note.
  - Solo dibuja la sección desplazada si `|shiftX| < 160` (u 320 en
    `TimeOfDay.SUNDOWN`); si no, la descarta.
- `DefaultChunkRendererMixin.wathe$offsetScenery` (compat Sodium): misma
  fórmula y mismas constantes (16, 15, 116, 32×16=512, 3×512=1536, 73.8f),
  aplicada reescribiendo la matriz de la sección antes del `MultiDraw`.
- `WorldRendererMixin`: oculta el cielo en movimiento, fuerza frustum siempre
  visible para el scenery y niebla de ventisca; no desplaza bloques.

Clave para el minimapa: el escenario que ve el jugador es el mundo real
desplazado en render por `offsetX(t, speed)` con wrap de 1536 bloques. Nuestro
scroll anterior (`System.currentTimeMillis() * 6.0`) es inventado y por eso el
bosque nevado con arco de caramelo que pasa en 3D no coincide con lo que muestra
la tablet: el puente de ladrillo aparece cuando no toca.

Nota de implementación (PR #52): el minimapa reproduce el offset con
`(time + partialTick) / 73.8 * speed` pero envuelve el fondo solo módulo
`loopSpan` (la ventana de chunks cargados), no módulo 1536: mezclar dos
módulos distintos cortaba el desplazamiento al cruzar el borde de carga. El
wrap de 1536 del cliente 3D sigue siendo el comportamiento real del scenery;
en la tablet manda no salir nunca de los chunks cargados.

## 6. Función inversa exacta implementada en el minimapa (PR #54)

Transformación directa de `SceneryWorldRendererMixin.wathe$renderScenery`
(verificada instrucción por instrucción con `javap -c` sobre wathe 1.4.1;
`DefaultChunkRendererMixin.wathe$offsetScenery` de Sodium usa las mismas
constantes). Por sección de chunk con origen `secPos` y cámara en
`(camX, camY, camZ)` (posiciones del jugador):

- `dxSection = secPos.x/16 - camX` en secciones (16 bloques = 1 sección).
- `speed = WatheClient.getTrainSpeed()`, `t = train.getTime() + partialTick`.
- Si `dxSection <= -8`: `renderedX = xPart - 512 + wrap(t/73.8*speed) - 768`,
  `renderedY = yPart + 116`, `renderedZ = zPart + 240`.
- Si `dxSection >= 8`: `renderedX = xPart + 512 + wrap(t/73.8*speed) - 768`,
  `renderedY = yPart - 116`, `renderedZ = zPart - 240`.
- Si `|dxSection| < 8`: sin desplazamiento, salvo que la sección esté sobre
  la vía (`secPos.z >= 4` en secciones): entonces solo el wrap en X sin el
  ±512. El wrap es `centered - (centered % 1536) - 768` repartido en dos
  ramas del bytecode; en conjunto:
  `shiftX = ((t/73.8)*speed) mod 1536 - 768`, constante por frame.
- Solo se dibuja si `|shiftX| < 160` (320 en `SUNDOWN`).

Inversa implementada en `TrainMapTextures.scenerySource(...)` (fuera de la
franja de vías, donde Wathe dibuja el escenario desplazado): dada la columna
visible `(worldX, worldZ)` del minimapa,

- `shiftX = floor(((t)/73.8)*speed) mod 1536 - 768` (0 si el tren no se mueve).
- `relX = (worldX - playerX)/16`: lado izquierdo si `relX <= -8`
  (fuente = `worldX + 512 - shiftX`, Z fuente = `worldZ - 240`),
  lado derecho si `relX >= 8` (fuente = `worldX - 512 - shiftX`,
  Z fuente = `worldZ + 240`), centro en caso contrario
  (fuente = `worldX - shiftX`, Z igual).
- Si el chunk fuente está cargado se muestrea ese bloque real; si no, se
  cae a la ventana local de chunks cargados (sin inventar scroll nuevo).
  Dentro de la franja de vías se mantiene el patrón de riel vacío del
  PR #50: ahí Wathe no desplaza las secciones centrales sobre la vía
  salvo el wrap, y el tren estático se dibuja encima.

Con esto el bosque nevado, el arco de caramelo o el puente que pasan en 3D
son los mismos bloques que muestra la tablet en la misma columna visible.
