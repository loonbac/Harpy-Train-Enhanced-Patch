# Rol Ingeniero para Harpy Train (mod compañero)

Tercer rol del mod compañero `harpy_train_enhanced`, hermano de Médico y Alertador: el Ingeniero
puede moverse por las alcantarillas (sistema de ventilación del juego).

## Specs

- S1: «otro rol, ingeniero - ir por las alcantarillas, simple».

## Tasks

- T1 (S1): Explorar el acceso a las ventilaciones: quién puede entrar hoy y dónde se decide en servidor — route: explore — commit: n/a
- T2 (S1): Registrar rol Ingeniero + conteo en lobby (fila bajo Alertadores) + asignación y reserva como los otros roles — delegado — commit: pendiente
- T3 (S1): Permitir al Ingeniero entrar en las alcantarillas (y solo a él además de quienes ya pueden) — delegado — commit: pendiente
- T4 (S1): Verificación headless en el mundo del tren + entrega (PR/merge/release) — delegado — commit: pendiente

## Log

- L1: «ahora necesito otro rol, ingeniero - ir por las alcantarillas, simple»
- L2 (decisiones reversibles, «como los otros roles»): rol pasajero inocente; cantidad configurable
  en el lobby con fila propia bajo Alertadores; reserva por comando de forzar rol; sin ítem de
  inicio (su efecto es el acceso a las alcantarillas).
- L3 (evidencia): acceso a ventilaciones verificado por código — `VentService.canUse` es la única
  puerta (entrada, movimiento y permanencia); el mixin suma el rol Ingeniero repitiendo las demás
  condiciones (vivo, partida en curso, ventilaciones activas) sin tocar `canUseKiller`, así el
  Ingeniero no gana tienda/sabotajes/teléfono de asesino. Headless (Xvfb, copia del tren, bots
  hasta llenar el lobby 16/16): `/wathe forceRole ingeniero LoonBac21` aplicado
  («LoonBac21 ahora es Ingeniero»), cero errores del mod en el log. La entrada visual a una
  rejilla queda para la partida del usuario.
