# Esquemes de Room

KSP exporta aquí els esquemes de `cat.ruteta.watch.data.RouteDatabase`. Els fitxers `1.json`, `2.json` i `3.json` descriuen versions successives de la base `ruteta-routes.db`.

Room declara migracions automàtiques 1 → 2 i 2 → 3 a [RouteDatabase.kt](../src/main/kotlin/cat/ruteta/watch/data/RouteDatabase.kt). La [prova instrumentada de migració](../src/androidTest/README.md) crea una base v2, la migra a v3 i comprova que l'activitat pendent es conserva i que `transferCleanupPending` comença a `false`.

Conserveu els esquemes anteriors quan canvieu la base: permeten comprovar les migracions sense esborrar gravacions existents.
