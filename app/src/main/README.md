# Fonts principals

`main` conté tot el que entra a l'APK normal i a l'APK de debug: el [manifest](AndroidManifest.xml), el [codi Kotlin](kotlin/cat/ruteta/watch/README.md) i els recursos Android de `res/`.

El manifest declara un dispositiu tipus rellotge, els permisos de localització, activitat física, pols, notificacions i servei en primer pla. Registra `MainActivity`, `ExerciseService` i el servei que rep les confirmacions de Data Layer. Els permisos d'exercici que es demanen en temps d'execució es decideixen a [ExercisePermissions.kt](kotlin/cat/ruteta/watch/recording/ExercisePermissions.kt).

Els recursos de `res/` inclouen el logotip i les icones d'inici, el nom de l'aplicació, el tema Android i les regles d'extracció/còpia de seguretat. La lògica de la interfície Compose és al paquet Kotlin, no en fitxers XML de pantalla.
