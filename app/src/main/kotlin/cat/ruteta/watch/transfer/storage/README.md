# Exportació des de Room

| Fitxer | Funció |
| --- | --- |
| [RoomRouteTransferStorage.kt](RoomRouteTransferStorage.kt) | Obre una instantània d'una activitat `COMPLETED/PENDING`, valida les dades i escriu el JSON v1 a un fitxer temporal. Llegeix GPS i pols per pàgines de 500 per limitar l'ús de memòria. També aplica l'ACK i les marques de neteja a Room. |
| [LimitedPayloadOutputStream.kt](LimitedPayloadOutputStream.kt) | Compta els bytes ja codificats en UTF-8 i rebutja una exportació abans de superar el límit establert. |

L'exportació conserva l'ordre de punts i pols, els `null`, els zeros coneguts i les llistes buides. Reintentar una activitat finalitzada genera el mateix contingut. El propietari de `RoutePhoneExport` ha de tancar-lo: així es retira el fitxer temporal també després d'un error o cancel·lació. Un JSON invàlid o massa gran deixa l'activitat `PENDING` per poder investigar-la sense perdre la gravació.

Les [proves instrumentades](../../../../../../../androidTest/README.md) cobreixen la paginació, el contracte, la repetició, el límit i la neteja de fitxers.
