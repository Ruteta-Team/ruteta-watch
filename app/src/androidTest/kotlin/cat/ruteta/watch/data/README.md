# `RouteDatabaseMigrationTest`

[RouteDatabaseMigrationTest.kt](RouteDatabaseMigrationTest.kt) conté `versionTwoRecordingsSurviveAndCleanupDefaultsToFalse`. Crea una base amb l'esquema v2, hi desa una activitat `COMPLETED/PENDING`, executa la migració a v3 i comprova que l'activitat continua pendent i que `transferCleanupPending` és `false`.

La prova fa servir els [esquemes exportats](../../../../../../../schemas/README.md) i una base de prova separada; no ha de migrar una gravació real de l'usuari.
