# Navegació de l'exercici

[RecordingNavigation.kt](RecordingNavigation.kt) defineix `RutetaApp`: observa `ExerciseSession`, decideix la pàgina visible, demana permisos, envia ordres a `ExerciseService` i associa les accions de la tecla física Enrere. La interfície no rep directament mostres GPS ni escriu punts a Room.

Les pàgines implementades són selecció d'esport, preparació/inici, gravació, pausa i permisos. La confirmació de finalització es presenta com un diàleg sobre la pausa. Quan acaba la sessió, la navegació torna a la selecció. La pantalla de gravació pot continuar en mode ambient.

Les composables de cada vista són a [screens/](screens/README.md); els components compartits i els colors són a [ui/](../../ui/README.md).
