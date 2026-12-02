# Variant debug

`debug` afegeix eines per inspeccionar la comunicació amb el mòbil i previews Compose. No formen part del flux real d'exportació/ACK de la versió de producció.

| Peça | Funció |
| --- | --- |
| [AndroidManifest.xml](AndroidManifest.xml) | Registra receptors i servei de diagnòstic només a debug. Els receptors de broadcast requereixen `android.permission.DUMP`. |
| [DataLayerProbeService.kt](kotlin/cat/ruteta/watch/debug/transfer/DataLayerProbeService.kt) | `DataLayerProbeReceiver` envia un ping o un JSON sintètic per MessageClient; el servei registra les respostes de la sonda. |
| [RouteTransferDiagnosticsReceiver.kt](kotlin/cat/ruteta/watch/debug/transfer/RouteTransferDiagnosticsReceiver.kt) | Consulta de només lectura dels últims estats locals i recomptes, sense bolcar coordenades ni valors de pols. |
| [wear-activity-v1.json](assets/wear-activity-v1.json) | Payload sintètic per a la sonda Data Layer; no és una gravació de l'usuari. |
| [ScreenPreviews.kt](kotlin/cat/ruteta/watch/recording/ui/screens/ScreenPreviews.kt) | Previews de les pantalles de gravació a Android Studio. |
| [ruteta_brand.xml](res/values/ruteta_brand.xml) | Valors de marca utilitzats en debug. |

La sonda `MessageClient` i la transferència real d'activitats (DataItem amb Asset) usen rutes i comportaments diferents. El [procediment de transferència](../../../docs/WATCH_ACTIVITY_TRANSFER.md) explica les comprovacions manuals de la ruta real. El fitxer `kotlin/cat/ruteta/watch/debug/PingInstructions.txt` conserva ordres ADB i sortida d'una sessió anterior: substituïu els serials pels dels dispositius actuals abans d'usar-les.
