# Sondes de transferència (només debug)

| Fitxer | Funció |
| --- | --- |
| [DataLayerProbeService.kt](DataLayerProbeService.kt) | El receptor envia un ping o el JSON sintètic de `debug/assets` als nodes connectats amb `MessageClient`; el servei registra `pong` i l'ACK de la sonda. |
| [RouteTransferDiagnosticsReceiver.kt](RouteTransferDiagnosticsReceiver.kt) | Llegeix els deu estats locals més recents i recomptes de GPS, trams i pols, sense incloure valors de les mostres. |

El manifest de [debug](../../../../../../README.md) registra aquests components. Són eines per a proves manuals i **no** equivalen a la transferència real, que fa servir DataItem amb Asset i un ACK persistent. Les ordres ADB i els resultats antics del fitxer `../PingInstructions.txt` són una referència de diagnòstic, no una configuració portable dels dispositius actuals.
