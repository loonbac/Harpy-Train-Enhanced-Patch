# Rol Médico para Harpy Train (mod compañero)

Parche en forma de mod compañero independiente: no modifica los jars originales de Wathe ni de
Harpy Express. Decompilación acotada en `reference/decompiled/` (fuera de git: licencia ARR).

## Specs

- S1: «crear un nuevo rol llamado Medico» sin modificar «los mods originales», como extras del juego.
- S2: «al activarlo deshabilite la compra de el item de signos vitales de la partida» (tableta de signos vitales).
- S3: «configurable como los demas roles de asesion y vigilante en cuanto a la cantidad».
- S4: «ahi abajo de impostores vigilantes que salga medico 0 - Apagado y si le doy para poner 1 que salga 1 - Activo y puedo aumentar y asi».
- S5: «el medico deberia tener la tableta al iniciar la partida, solo el la tendra» — la tableta de
  signos vitales se entrega al Médico al empezar y nadie más la tiene (sin kit ni poderes extra).
- S6: «deberia funcionar esto tabien para reservar» — el Médico también se puede reservar antes de
  la partida con el comando de forzar rol, igual que killer, shapeshifter y vigilante.

## Tasks

- T1 (S1-S3): Feature doc ODD + mapa AGENTS.md §0 — route: inline — commit: 205433f
- T2 (S1-S3): Decompilar clases acotadas de wathe-1.4.1 y harpy-express-1.0.18 a reference/decompiled/ — inline — commit: n/a (reference/ en .gitignore, licencia ARR)
- T3 (S1): Esqueleto del mod compañero (Gradle/Loom, compileOnly contra ambos jars) — inline + subagente acotado — commit: 5a5fa8a
- T4 (S1, S5): Registro del rol Médico, idioma, anuncio, HUD y entrega de la tableta al asignar — inline — commit: 5a5fa8a
- T5 (S3, S4): Fila Médico en Configurar partida, bajo Vigilantes: `0 - Apagado`, `1 - Activo`, incrementable — inline — commit: 5a5fa8a
- T6 (S3): Asignación de Médicos al iniciar la partida según cantidad — inline — commit: 5a5fa8a
- T7 (S2): Bloqueo de compra de la tableta de signos vitales cuando hay Médico activo — inline — commit: 5a5fa8a
- T8 (S1-S4): Compilación, verificación en runtime y commits de unidad — compilación y arranque headless verificados; comprobación visual en partida pendiente del usuario (jar en la instancia) — commit: 93fcc4c
- T9 (S6): Reserva del Médico con el comando de forzar rol (forcedMedicos) — commit: fb894e3 (+ corrección d60dbe3)

Ruta: trabajo inline en el padre. Un solo comportamiento (el rol Médico de punta a punta);
las piezas dependen entre sí, así que no aplica el Writer rule (sin unidades independientes).

## Log

- L1: «necesito la decompilacion de los mods de la instancia de harpy train ya que quiero agregar
  unos parches que no modifiquen los mods originales para crear extras en el juego, en primer lugar
  necesito crear un nuevo rol llamado Medico que al activarlo deshabilite la compra de el item de
  signos vitales de la partida, configurable como los demas roles de asesion y vigilante en cuanto
  a la cantidad, revisa que cosas serian necesarias decompilar para poder crear este parche,
  siguiendo las reglas de agents md»
- L2: «claro, esas opciones hay que mostrarlas tambien en la interfaz, [Image#1] ahi abajo de
  impostores vigilantes que salga medico 0 - Apagado y si le doy para poner 1 que salga 1 - Activo
  y puedo aumentar y asi» — fila en «Configurar partida» bajo Impostores/Vigilantes; 0 = Apagado,
  ≥1 = Activo; sin autoescala (se revisó la propuesta previa con autoescala y queda sustituida).
- L3 (decisión reversible): el bloqueo de la compra es global para la partida cuando hay ≥1 Médico
  (nadie puede comprar la tableta), no solo el Médico.
- L4: «el medico deberia tener la tableta al iniciar la partida, solo el la tendra» — S5: al
  asignar el rol, el jugador recibe 1 tableta de signos vitales. Sin kit ni poderes extra para el rol.
- L5 (evidencia): compilación OK (`./gradlew build`). El primer arranque real en la instancia
  falló por falta de refmap (`@Shadow field_22787 was not located... LobbyScreen`); corregido con
  `remap = false` en inyecciones sobre métodos Wathe/Harpy y AP clásico de mixins generando
  `harpy_train_enhanced.refmap.json`. Jar actualizado copiado a la carpeta `mods` de la instancia
  y verificado su contenido sin lanzar el juego. Pendiente: prueba del usuario en partida
  (fila Médicos en el lobby, entrega de tableta y tienda sin tableta).
- L6 (evidencia): el usuario abrió el juego y crasheó al iniciar (`crash-2026-12-29_21.07.52`):
  `MurderGameModeMedicoMixin` escaneó 0 objetivos porque el descriptor de su `@At` usaba el nombre
  de desarrollo `ServerWorld` con `remap = false`. Corregido escribiendo los descriptores en
  nombres intermediary (`Lnet/minecraft/class_3218;`) en ambos mixins de asignación
  (commits bd6e8a6 y 8837798); jar recompilado y recopiado a la instancia. Reintento pendiente
  del usuario.
- L7 (evidencia): segundo intento — el juego abrió pero crasheó al entrar al mundo
  (`crash-2026-12-29_21.14.25`): `@Shadow field field_22787 was not located` en
  `LobbyScreenMedicoMixin`, aun con refmap. Los `@Shadow` heredados de `Screen` no resuelven
  contra LobbyScreen; eliminados: `client` sustituido por `MinecraftClient.getInstance()` y
  `hostRows` por acceso reflexivo al campo propio (commit 59f456e). Jar recopiado a la instancia;
  tercer intento pendiente del usuario.
- L8 (evidencia): tercer intento — crasheó al entrar al mundo (`crash-2026-12-29_21.24.12`):
  firma inválida en el handler de `tabOf` (`Object` donde se exige el record privado `HostRow`).
  Sustituido por registro de la pestaña en el propio `HOST_TAB_OF` vía inyector `<clinit>`
  (commit 93fcc4c). Verificación headless (Xvfb + Prism aislado en /tmp, sin tocar la pantalla
  del usuario): título alcanzado, mundo nuevo creado y cargado, pantalla de lobby cargada sin
  errores de `harpy_train_enhanced`. Pendiente solo la comprobación visual del usuario:
  fila Médicos en el lobby, entrega de tableta y tienda sin tableta.
- L9 (evidencia): verificación headless en el MUNDO DEL TREN (copia aislada del save `world`
  en Xvfb, pantalla real intacta): título, entrada al mundo «The Harpy Express» y carga de
  `LobbyScreen` sin errores de `harpy_train_enhanced` en dos ejecuciones. La pantalla
  «CONFIGURAR PARTIDA» no se abrió en headless porque `LobbyClient.active()` exige una sesión
  de lobby real (host), inalcanzable en solitario headless; la fila Médicos queda para la
  comprobación visual del usuario en su partida (jar ya instalado en la instancia).
- L10 (evidencia): el usuario vio la fila en su partida real (decía «Medics»: faltaba el idioma
  `es_mx`, corregido en 7898315). Jar publicado como release de GitHub `medico-v0.1.0` y enlazado
  en el chat `admin-chat` de KoroSoft Community. Rama `medico-role` pusheada; revisión RDD, issue,
  PR y merge según la secuencia de entrega de AGENTS.md.
- L11 (evidencia): el crash al iniciar partida era el descriptor de `assignShapeshifters` con el
  orden de parámetros cambiado (0 objetivos). Revisión RDD: linaje 1 escalado (el validador
  confirmó el arreglo del payload pero rechazó el descriptor por fuera del hallazgo congelado);
  linaje 2 sobre el candidato completo con reserva — corrección `shift = AFTER` tras
  `assignShapeshifters` — **aprobada** (authority burned). Entrega: issue + PR + merge; el asset
  de la release `medico-v0.1.0` se reemplaza con el jar que incluye reserva y correcciones.
