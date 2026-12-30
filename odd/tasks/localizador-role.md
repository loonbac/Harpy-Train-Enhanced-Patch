# Rol Localizador para Harpy Train (mod compañero)

Cuarto rol del mod compañero `harpy_train_enhanced`. A diferencia de Médico, Alertador e
Ingeniero, trae mecánica nueva: un mapa detallado del tren donde el Localizador ve a los
jugadores como puntos, sin nombres.

## Specs

- S1: «un nuevo rol con nueva mecanica, localizador - tiene un mapa del tren detallado y puede
  ver a jugadores como puntos (no ve sus nombres)».

## Tasks

- T1 (S1): Explorar qué reutilizar: pantallas/mapas existentes, registro de ítem simple, apertura de pantalla desde ítem, sincronización de posiciones en red — route: explore — commit: n/a
- T2 (S1): Rol Localizador gemelo: conteo en lobby (fila bajo Ingenieros), asignación y reserva como los demás roles — commit: (esta rama)
- T3 (S1): Ítem mapa + pantalla del mapa del tren + puntos de jugadores (sin nombres) vía payload del servidor — commit: (esta rama)
- T4 (S1): Verificación headless en el mundo del tren + entrega (PR/merge/release) — commit: (esta rama)

## Log

- L1: «esto va a ser lo mas dificil ahora, un nuevo rol con nueva mecanica, localizador - tiene un
  mapa del tren detallado y puede ver a jugadores como puntos (no ve sus nombres)»
- L2 (decisiones reversibles): rol pasajero inocente; cantidad configurable en el lobby y reserva
  por comando como los otros roles; recibe el ítem mapa al asignar (y al forzarlo en partida),
  abrirlo muestra el mapa; solo jugadores vivos aparecen como puntos y nunca con nombre.
- L3 (evidencia de exploración): no hay pantalla de mapa reutilizable; sí hay texturas
  `textures/gui/maps/*.png` por mapa y el área de juego (playArea) sincronizada vía
  `MapVariablesWorldComponent`. Diseño: ítem `train_map` propio que abre pantalla con la textura
  del mapa activo de fondo y puntos posicionados por (x,z) sobre la playArea; payload nuevo del
  servidor (solo Localizadores, cada 10 ticks) con posiciones de jugadores vivos (incluidos los
  de las ventilaciones, en su ancla) sin nombres; el propio punto se marca distinto.
- L4 (evidencia): headless con bots en el tren — reserva «será Localizador en la próxima partida»
  OK; forzado en partida entrega el ítem al instante; la pantalla abre con el fondo del mapa
  activo (probados candidatos `<id>_1`, `<id>`, …: la textura base no existe y salía magenta) y
  puntos vivos sin nombres (propio en cian). Pendiente del usuario: fila en lobby y lectura del
  mapa en partida real.
