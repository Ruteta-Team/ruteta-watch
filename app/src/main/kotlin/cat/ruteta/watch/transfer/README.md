# Transferència al mòbil (`transfer`)

Aquest paquet envia una activitat completada des de Room al mòbil. Publicar-la a Google Play Services **no** confirma que el mòbil l'hagi desada: l'estat local continua `PENDING` fins a rebre un ACK vàlid. La pujada posterior al servidor correspon al mòbil.

| Fitxer | Responsabilitat |
| --- | --- |
| [RouteTransferProtocol.kt](RouteTransferProtocol.kt) | Versió 1, rutes i claus Data Layer, límit de 16 MiB de JSON UTF-8 i validació exacta de ruta, UUID i tipus de l'ACK. |
| [RoutePhoneTransfer.kt](RoutePhoneTransfer.kt) | Coordina exportació, publicació, cerca d'ACK i neteja sota un mutex. Desa l'ACK a Room abans de retirar el DataItem del rellotge. |
| [RouteTransferRuntime.kt](RouteTransferRuntime.kt) | Compon repositori Room, exportador i transport una vegada per procés. |

## Subpaquets

- [storage/](storage/README.md): genera el fitxer JSON temporal per pàgines i limita els bytes.
- [wear/](wear/README.md): publica l'Asset i rep ACK per Wear OS Data Layer.
- [work/](work/README.md): programa intents, confirmacions i recuperació amb WorkManager.

El JSON v1 conté metadades (`id`, esport, temps i totals), punts GPS ordenats amb `seq` i `segmentIndex`, i lectures de pols ordenades pel temps. Les llistes poden ser buides i una dada desconeguda pot ser `null`; zero és un valor conegut. Vegeu [el procediment tècnic](../../../../../../../../docs/WATCH_ACTIVITY_TRANSFER.md) per al detall del contracte, els casos de fallada i les proves conjuntes amb el mòbil.
