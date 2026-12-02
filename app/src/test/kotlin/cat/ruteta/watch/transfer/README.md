# `RoutePhoneTransferTest`

[RoutePhoneTransferTest.kt](RoutePhoneTransferTest.kt) prova el coordinador amb emmagatzematge i transport simulats. No necessita Data Layer ni un rellotge físic.

| Test | Comprovació |
| --- | --- |
| `publicationKeepsPendingAndDeletesTemporaryFile` | Publicar no confirma l'activitat i el fitxer temporal s'elimina. |
| `temporaryFailureAndCancellationReleaseTheExport` | Una fallada temporal o cancel·lació deixa `PENDING` i allibera l'exportació. |
| `invalidAcknowledgmentsNeverChangeRoomOrDeleteAnActivity` | ACK amb versió o identificador incorrectes no alteren l'estat ni eliminen dades. |
| `acknowledgmentIsDurableBeforeCleanupAndRepeatedAckIsHarmless` | Primer es desa l'ACK, la neteja fallida es reprèn i un ACK repetit no perjudica l'activitat. |
| `existingAckIsReconciledWithoutRepublishing` | Un ACK ja existent evita tornar a publicar. |
| `reconciliationCannotApplyAnAckForAnotherActivity` | No s'accepta un ACK d'un altre UUID. |
| `concurrentJobsNeverSubmitTheSameActivitySimultaneously` | El mutex impedeix enviaments simultanis del mateix coordinador. |
| `ackRequiresExactPathUuidAndIntegerVersion` | La ruta, l'UUID canònic i la versió de tipus `Int` han de coincidir exactament. |
| `byteLimitIsExactAndCountsUtf8InsteadOfCharacters` | Límit de 16 MiB i còmput de bytes UTF-8, no de caràcters. |

La [prova de compatibilitat de workers](work/README.md) és en un subpaquet separat.
