# Pantalles de l'exercici

Cada fitxer defineix una vista Compose o una part de la vista. [RecordingNavigation.kt](../RecordingNavigation.kt) decideix quan mostrar-les i els passa les accions; aquestes pantalles no controlen directament Health Services.

| Fitxer | Què mostra |
| --- | --- |
| [SportSelectionScreen.kt](SportSelectionScreen.kt) | Selecció entre córrer i excursió. |
| [StartActivityScreen.kt](StartActivityScreen.kt) | Esport seleccionat, acció d'inici, estat d'espera/errors i accés als ajustos d'ubicació. |
| [ExercisePermissionsScreen.kt](ExercisePermissionsScreen.kt) | Explicació i sol·licitud de permisos, amb accés als ajustos de l'app després d'una denegació. |
| [RecordingScreen.kt](RecordingScreen.kt) | Ritme, distància, pols, zona cardíaca i capçalera d'hora; adapta la presentació al mode ambient. |
| [PausedActivityScreen.kt](PausedActivityScreen.kt) | Estat de pausa i accions de reprendre o acabar. |
| [FinishActivityScreen.kt](FinishActivityScreen.kt) | Diàleg que demana confirmar la finalització d'una activitat pausada. |

Les previews de Compose són a [ScreenPreviews.kt](../../../../../../../../debug/kotlin/cat/ruteta/watch/recording/ui/screens/ScreenPreviews.kt) i només entren a la variant debug.
