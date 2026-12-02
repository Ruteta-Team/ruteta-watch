# Transport Wear OS Data Layer

| Fitxer | Funció |
| --- | --- |
| [WearRoutePhoneTransport.kt](WearRoutePhoneTransport.kt) | Publica el JSON com a `Asset` a `/ruteta/activities/v1/<uuid>` sota la clau `payload`, cerca ACK persistents i retira el DataItem local de l'activitat després de confirmar-la. |
| [RouteAcknowledgmentService.kt](RouteAcknowledgmentService.kt) | Rep canvis Data Layer a `/ruteta/activity-acks/v1/<uuid>`, valida l'ACK i n'espera l'encuament persistent abans de sortir del callback. |

L'ACK conté `activityId` i `schemaVersion = 1`; ruta, UUID i tipus han de coincidir exactament. El transport conserva el DataItem d'ACK del mòbil perquè un procés reiniciat pugui reconciliar-lo. La publicació d'un Asset només indica que Play Services l'ha acceptat: el canvi a `ACKNOWLEDGED` depèn del commit al mòbil i de la confirmació rebuda.

La identitat Data Layer requereix el mateix `applicationId` i certificat de signatura als dos dispositius. Els missatges de sonda de la variant [debug](../../../../../../../debug/README.md) són eines de prova separades del flux real d'activitats.
