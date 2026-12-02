# Treballs persistents de transferència

WorkManager manté l'enviament i la confirmació fora de la vida d'una pantalla o del procés de l'app. Els treballs es creen per UUID amb noms únics; no exigeixen connexió a Internet perquè Data Layer també pot comunicar-se per Bluetooth.

| Fitxer | Funció |
| --- | --- |
| [RouteTransferScheduler.kt](RouteTransferScheduler.kt) | Encua l'enviament, l'ACK i la recuperació. Els reintents d'enviament i ACK tenen backoff exponencial. |
| [RouteTransferWorker.kt](RouteTransferWorker.kt) | Revisa un ACK existent, publica si cal i reintenta mentre l'activitat continuï pendent. Un payload invàlid acaba el treball amb error, però deixa Room en `PENDING`. |
| [RouteAcknowledgmentWorker.kt](RouteAcknowledgmentWorker.kt) | Aplica l'ACK independentment del backoff d'enviament i reintenta si falla la neteja. |
| [RouteTransferRecoveryWorker.kt](RouteTransferRecoveryWorker.kt) | En iniciar l'app, torna a encuar activitats pendents i neteges deixades a mig fer. |

[RutetaApplication.kt](../../RutetaApplication.kt) activa la recuperació a cada inici del procés. [LegacyTransferWorkers.kt](../../LegacyTransferWorkers.kt) preserva els noms de classe antics per als treballs ja guardats per WorkManager; la [prova de compatibilitat](../../../../../../../test/README.md) comprova que continuen carregables.
