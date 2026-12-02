# Persistència local (`data`)

Room desa les activitats, els intervals actius, els punts GPS i les mostres de freqüència cardíaca a `ruteta-routes.db`. Aquest paquet és compartit per la gravació i l'exportació. Les actualitzacions relacionades es fan en transaccions des d'`ActivityRepository`.

| Fitxer | Responsabilitat |
| --- | --- |
| [ActivityEntity.kt](ActivityEntity.kt) | Metadades, esport, totals, estat de gravació i estat de transferència d'una activitat. `NOT_READY`, `PENDING` i `ACKNOWLEDGED` són independents de l'estat de gravació. |
| [RouteSegment.kt](RouteSegment.kt) | Interval actiu amb inici inclòs i final exclòs, en temps transcorregut des de l'arrencada. |
| [TrackPointEntity.kt](TrackPointEntity.kt) | Punt GPS amb seqüència, tram de dibuix, temps i precisió/altitud opcionals. |
| [HeartRateSampleEntity.kt](HeartRateSampleEntity.kt) | Mostra de pols identificada pel temps monotònic dins de l'activitat. |
| [ActivityDao.kt](ActivityDao.kt) | Consultes i escriptures SQL de Room: gravació, exportació paginada, ACK i neteja. |
| [ActivityRepository.kt](ActivityRepository.kt) | Operacions transaccionals, instantània d'exportació i accés paginat a les mostres. |
| [RouteDatabase.kt](RouteDatabase.kt) | Base de dades de procés, versió 3 i migracions automàtiques 1 → 2 → 3. |

Una activitat acabada normalment queda `COMPLETED/PENDING`. Només un ACK vàlid de l'activitat acabada la passa a `ACKNOWLEDGED`. `transferCleanupPending` permet reprendre la retirada del DataItem si el procés s'atura després de desar l'ACK. Les activitats interrompudes conserven les seves mostres locals.

Els [esquemes exportats](../../../../../../../schemas/README.md) i la [prova de migració](../../../../../../androidTest/README.md) protegeixen les gravacions de versions anteriors.
