# `RoomRouteTransferStorageTest`

[RoomRouteTransferStorageTest.kt](RoomRouteTransferStorageTest.kt) fa servir una base Room en memòria i un directori temporal. Cada prova allibera la base i els fitxers en acabar.

| Test | Comprovació |
| --- | --- |
| `exportSpansPagesPreservesContractAndIsByteIdenticalOnRetry` | Més de 1.000 punts i lectures amb empats travessen pàgines; s'ordenen, conserven el contracte i produeixen els mateixos bytes en reintentar. |
| `emptyArraysAndKnownZeroTotalsAreValid` | Llistes buides i totals coneguts iguals a zero són vàlids. |
| `onlyCompletedPendingRowsCanBeExportedOrAcknowledged` | Només una activitat acabada i pendent es pot exportar o confirmar; es comprova també la marca de neteja i l'ACK repetit. |
| `oversizeAndInvalidDataReleaseTemporaryFilesAndKeepPending` | Un payload massa gran o metadades invàlides eliminen el fitxer temporal i conserven `PENDING`. |
| `eightHourPayloadStaysWithinTheAgreedLimit` | Una activitat sintètica de vuit hores amb GPS i pols a 1 Hz queda sota el límit de 16 MiB. |

La prova de vuit hores és una mesura sintètica de mida; no demostra l'autonomia de bateria ni el rendiment d'una gravació real.
