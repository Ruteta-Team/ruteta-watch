# `LegacyTransferWorkersTest`

[LegacyTransferWorkersTest.kt](LegacyTransferWorkersTest.kt) conté `queuedWorkerClassNamesRemainLoadable`. Comprova que els tres noms antics (`RouteTransferWorker`, `RouteAcknowledgmentWorker` i `RouteTransferRecoveryWorker` al paquet base) encara es poden carregar i tenen el constructor que WorkManager necessita.

Això protegeix els treballs ja guardats abans de moure les implementacions a [transfer/work](../../../../../../../main/kotlin/cat/ruteta/watch/transfer/work/README.md).
