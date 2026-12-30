# Rol Alertador para Harpy Train (mod compañero)

Segundo rol del mod compañero `harpy_train_enhanced`, hermano del Médico (`medico-role.md`):
mismo molde de configuración, reserva y entrega de ítem al asignar.

## Specs

- S1: «otro rol, Alertador - spawnea con un telefono movil asi como el medico y cuando se muere
  envia un mensaje usando el telefono a todos los jugadores que tienen telefono en ese momento».

## Tasks

- T1 (S1): Explorar el sistema de teléfonos de Harpy Express y el punto de muerte en servidor — route: explore — commit: n/a
- T2 (S1): Registrar rol Alertador (ítem teléfono al asignar por conteo, por reserva y al forzar en partida) — inline/delegado — commit: pendiente
- T3 (S1): Configuración en lobby: fila Alertadores bajo Médicos (`0 - Apagado` / `N - Activo`) — delegado — commit: pendiente
- T4 (S1): Al morir el Alertador, enviar mensaje por teléfono a todos los jugadores con teléfono en ese momento — delegado — commit: pendiente
- T5 (S1): Reserva con el comando de forzar rol y anuncio del rol — delegado — commit: pendiente
- T6 (S1): Verificación headless en el mundo del tren + entrega (issue/PR/merge/release) — delegado — commit: pendiente

## Log (continuación)

- L3 (evidencia): implementación gemela del Médico (rol, conteo en payload/lobby, fila bajo
  Médicos, asignación forzada+aleatoria con teléfono, reserva por comando, anuncio). Muerte:
  inyección tras `MatchResults.recordDeath` en `HarpyGameFunctions.killPlayer`; entrega con
  `PhoneService.deliver` (invoker) a cada jugador con teléfono (`hasPhone`), excluido el propio
  Alertador. Headless (Xvfb, copia del save del tren): título y mundo cargan sin errores; se
  detectó y corrigió un conflicto de nombres de helpers entre mixins (`harpyEnhanced$names/roleName`).
  Pendiente del usuario: ver la fila Alertadores y probar reserva/muerte en partida real.
- L4 (evidencia): prueba en solitario con bots de Carpet (headless, mundo del tren): la partida
  arrancó con 4 bots; `/wathe forceRole alertador BotX` asigna en partida; al matar a un bot
  Alertador con `/bots kill` (camino del juego), el cliente con teléfono recibe el aviso
  `[Teléfono] Bot3: Bot3 ha muerto.` con su notificación en pantalla. Ojo: `/kill` y `/damage`
  de vanilla NO pasan por `killPlayer` y no disparan el aviso — en partida real las muertes por
  arma/cuchillo sí pasan por ese camino. Cómo probar en solitario: `/player <nombre> spawn`
  (Carpet) para completar el mínimo, `/wathe forceRole medico|alertador <jugador>` para reservar
  o forzar, `/give <jugador> wathe:phone|wathe:vitals_tablet`, `/bots kill <bot>` para la muerte.

## Log

- L1: «ademas ahora necesito otro rol, Alertador - spawnea con un telefono movil asi como el medico
  y cuando se muere envia un mensaje usando el telefono a todos los jugadores que tienen telefono
  en ese momento, dale»
- L2 (decisiones reversibles, «asi como el medico»): cantidad configurable en el lobby con fila
  propia bajo Médicos; reserva por comando de forzar rol; el teléfono se entrega al asignar por
  conteo/reserva y también al forzar en partida; rol pasajero inocente. El mensaje de muerte se
  envía por el sistema de teléfonos a cada jugador que tenga un teléfono en ese instante.
