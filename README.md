# Harpy Train Enhanced

Mod compañero para **The Last Voyage of the Harpy Express (Wathe)** y su addon navideño **Harpy Express**. No modifica los mods originales: es un jar independiente que se suma a la instancia y agrega **cuatro roles nuevos** con su configuración en el lobby, igual que Asesino y Vigilante.

> Estado: probado en partida con la instancia «El ultimo viaje del Harpy Express Navidad Addon 1.0.0» (Minecraft 1.21.1, Fabric). Los jars de Wathe/Harpy Express **no** se incluyen en este repositorio: debes tenerlos instalados en tu instancia.

## Roles

### Médico 🩺

- Pasajero inocente que **al activarse desactiva la compra de la tableta de signos vitales**: nadie puede comprarla en la tienda durante la partida.
- Recibe la **tableta de signos vitales al empezar** (la única en la partida).
- Cantidad configurable en el lobby (`0 - Apagado` / `N - Activo`, 0 a 7).
- Reservable antes de la partida con el comando de forzar rol; también se puede forzar en plena partida (recibe la tableta al instante).
- **Controles**: usar la tableta de signos vitales abre la pantalla de signos vitales del juego, como siempre.

### Alertador ☎️

- Pasajero inocente que **nace con un teléfono móvil**, como el Médico con su tableta.
- **Al morir**, envía un mensaje por el sistema de teléfonos a **todos los jugadores que tengan un teléfono en ese momento** (a su bandeja del teléfono, no al chat general).
- Cantidad configurable en el lobby y reserva por comando, igual que el Médico.

### Ingeniero 🔧

- Pasajero inocente **sin features de asesino** (sin tienda de asesino, sin sabotajes, sin teléfono falso): su única ventaja es poder **entrar y moverse por las alcantarillas** (sistema de ventilación), igual que un asesino.
- Cantidad configurable en el lobby y reserva por comando. Sin ítem de inicio.

### Localizador 🗺️

- Pasajero inocente que recibe la **tablet del mapa del tren**: la lleva en la mano (como el teléfono en una videollamada) y en su pantalla ve el tren desde arriba, en vivo.
- El mapa es un **render cenital real del mundo**: textura de cada bloque (16×16 del atlas, con tinte de bioma), interiores de los vagones visibles sin techo, relieve por altura, rejilla de chunks, brújula y caja de info (mapa, coordenadas y bioma).
- Los jugadores vivos aparecen como **puntos sin nombres** (el tuyo en cian), actualizados en tiempo real con interpolación — nada de saltos de bloque en bloque.
- El terreno **fluye en movimiento** bajo el tren fijo y alineado, para sentir que el tren avanza.
- **Controles** (con la tablet en la mano): **clic derecho** la sube/baja, **Tab mantenido** la oculta un rato para ver el juego y vuelve al soltar, **+ / −** hacen zoom. Todo el mundo jugado lo necesita instalado también (incluye la sincronización de puntos).
- Cantidad configurable en el lobby y reserva por comando.

## Configuración en el lobby

En **Configurar partida → Partida**, debajo de Impostores y Vigilantes, hay una fila por rol nuevo:

```
Médicos        < 0 - Apagado >
Alertadores    < 0 - Apagado >
Ingenieros     < 0 - Apagado >
Localizadores  < 0 - Apagado >
```

Con `0` el rol queda apagado; con `1` o más muestra `N - Activo` y al iniciar la partida se asigna esa cantidad (máximo 7). Los jugadores reservados con el comando de forzar rol tienen prioridad y se asignan aunque el conteo sea 0.

## Comandos

| Comando | Descripción |
| :--- | :--- |
| `/wathe forceRole medico <jugador>` | Reserva Médico para la próxima partida (o lo asigna al instante si la partida ya empezó). |
| `/wathe forceRole alertador <jugador>` | Igual, para Alertador. |
| `/wathe forceRole ingeniero <jugador>` | Igual, para Ingeniero. |
| `/wathe forceRole localizador <jugador>` | Igual, para Localizador. |

El mismo comando sirve para forzar el rol en plena partida.

## Requisitos e instalación

1. Instancia de PrismLauncher (o Fabric) con **Minecraft 1.21.1** y estos mods ya instalados:
   - Wathe `1.4.1-1.21.1`
   - Harpy Express `1.0.18` (probado también con la instancia que ya lo trae)
   - Fabric API y el resto de dependencias de esos mods
2. Copia `harpy-train-enhanced-0.1.0.jar` en la carpeta `mods` de la instancia.
3. **Todos los jugadores de la partida deben tener el mod instalado** (la configuración viaja en el payload del lobby y los puntos del Localizador los envía el servidor).

Descarga directa desde la [release](https://github.com/loonbac/Harpy-Train-Enhanced-Patch/releases/tag/medico-v0.1.0).

## Probar los roles en solitario

Una partida con un solo jugador no arranca (pide mínimo de jugadores). Con **Fabric Carpet** (ya incluido en la instancia) puedes crear bots y probarlo todo sin más gente:

```
/player Bot1 spawn        (repetir Bot2, Bot3… hasta completar el mínimo)
/wathe forceRole localizador LoonBac21   (o el rol que quieras probar)
```

Para probar lo que hace cada rol en partida:

- **Médico**: tu tienda ya no muestra la tableta de signos vitales; tú la llevas en el inventario.
- **Alertador**: dale un teléfono a otro jugador (`/give <jugador> wathe:phone`), fuerza Alertador a un bot y mátalo con `/bots kill <bot>` — al jugador con teléfono le llega el aviso por el teléfono.
- **Ingeniero**: con el rol asignado, acércate a una rejilla de ventilación y entra en las alcantarillas.
- **Localizador**: lleva la tablet en la mano principal y mira la pantalla; Tab mantenido la oculta un rato, `+`/`−` cambian el zoom.

> Nota: `/kill` y `/damage` de vanilla **no** cuentan como muerte de juego para el aviso del Alertador; usa armas del juego o `/bots kill <bot>`, que sí pasan por el sistema de muertes de Wathe.

## Desarrollo

Requisitos: **JDK 21** y los jars originales en `libs/` (no están en el repo por licencia; cópialos de tu instancia):

```
libs/wathe-1.4.1-1.21.1.jar
libs/harpy-express-1.0.18.jar
```

Comandos:

```bash
./gradlew build          # compila y genera el jar en build/libs
./gradlew runClient      # cliente de prueba (necesita los mods base en runtime)
```

### Estructura

El código sigue la arquitectura modular de `AGENTS.md`: una rebanada por rol bajo `src/main/java/enhanced/harpy/<rol>/`, con los mixins compartidos en `mixin/` y la infraestructura de red/cliente en `network/` y `client/`. La especificación de cada rol vive en `odd/tasks/` (`medico-role.md`, `alertador-role.md`, `ingeniero-role.md`, `localizador-role.md`).

### Notas para quien modifica el código

- Los conteos viajan al final del payload de lobby de Harpy (`LobbyHostPayload`), guardados con guarda de lectura para que un cliente sin el mod no rompa la conexión.
- Los mixins sobre clases de Wathe/Harpy usan `remap = false` con descriptores en nombres intermediary donde el objetivo es de otro mod; los objetivos de Minecraft sí se remapean vía el refmap generado.
- `reference/decompiled/` (salida de CFR de los jars originales) está en `.gitignore` por la licencia ARR de los mods base: es evidencia de lectura local, no código del proyecto, y se regenera desde los jars de la instancia.
- La verificación es compilación (`./gradlew build`) + arranque en la instancia; no hay suite de tests.

## Licencia y créditos

- Este mod es un trabajo personal sin licencia abierta declarada (reserva de derechos).
- Depende de Wathe (de doctor4t) y Harpy Express (de AQUINO y datta), cuyos jars **no** se redistribuyen aquí; respeta sus licencias (ARR) al usar este proyecto.
