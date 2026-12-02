# Transferència d'activitats del rellotge al mòbil

El rellotge conserva la gravació a Room i publica el JSON v1 com a Asset a
`/ruteta/activities/v1/<uuid>`, sota la clau `payload`. El límit acordat és
**16 MiB (16.777.216 bytes UTF-8)**. El mòbil ha d'aplicar el mateix límit durant la lectura.

L'acceptació de Play Services manté `PENDING`. Només un ACK de
`/ruteta/activity-acks/v1/<uuid>`, amb `activityId: String` coincident i
`schemaVersion: Int = 1`, permet passar a `ACKNOWLEDGED`.

## Etapes revisables a Android Studio

1. **Room i exportació:** `ActivityDao`, `ActivityRepository`, `ActivityEntity`,
   `RouteDatabase`, `RoomRouteTransferStorage`, `LimitedPayloadOutputStream`.
   La migració automàtica 2 → 3 afegeix `transferCleanupPending = false` sense esborrar dades.
2. **Publicació i recuperació:** `RoutePhoneTransfer`, `WearRoutePhoneTransport`,
   els workers de `transfer/work`, `RouteRecording`, `ExerciseService` i el manifest principal.
3. **Confirmació i validació:** `RouteAcknowledgmentService`, proves locals i instrumentades,
   i `RouteTransferDiagnosticsReceiver` exclusiu de debug.

Els canvis de dependències són a `app/build.gradle.kts`: Wearable passa a main;
s'afegeixen WorkManager, l'adaptador de coroutines per a Tasks i les eines de proves.
El BOM de Serialization 1.8.1 alinea core/json entre l'app i room-testing; AGP resol
el runtime dels tests de manera consistent amb el de l'app.

## Classes, funcions i interaccions

| Peça | Funcions principals | Responsabilitat |
| --- | --- | --- |
| `RouteRecording` | `onExerciseUpdate` | Desa activitat i mostres en una transacció. Retorna l'UUID només després del commit COMPLETED/PENDING. |
| `ExerciseService` | `handleExerciseUpdate` | Encua l'UUID finalitzat. Un error d'encuament no invalida una gravació ja desada. |
| `RutetaApplication` | `onCreate` | Programa la recuperació en cada inici del procés. |
| `RouteTransferScheduler` | `send`, `acknowledge`, `recover` | Crea treballs persistents i únics per UUID. No exigeix Internet per a Bluetooth. |
| `RouteTransferRuntime` | `get` | Compon manualment Room, emmagatzematge, transport i coordinador; una instància per procés. |
| `RouteTransferRecoveryWorker` | `doWork` | Recupera PENDING i ACKNOWLEDGED amb neteja pendent des de Room. |
| `RouteTransferWorker` | `doWork` | Reconeix ACK existents, publica i reintenta amb backoff mentre falta confirmació. |
| `RoutePhoneTransfer` | `sendPendingActivity`, `synchronize`, `onPhoneAcknowledged` | Coordina les interfícies i serialitza operacions amb un mutex. Desa ACK abans de retirar el DataItem. |
| `RoomRouteTransferStorage` | `openPendingExport`, `markAcknowledged`, `markCleaned` | Exporta una instantània consistent per pàgines de 500; aplica actualitzacions condicionals i conserva la neteja pendent. |
| `LimitedPayloadOutputStream` | `write` | Compta bytes codificats i talla abans de superar el límit. |
| `RoutePhoneExport` | `close` | Retira el fitxer temporal quan acaba l'enviament o falla. |
| `WearRoutePhoneTransport` | `submit`, `findAcknowledgment`, `removeActivity` | Publica l'Asset des d'un descriptor, consulta ACK persistents i retira només l'activitat del node local. |
| `RouteAcknowledgmentService` | `onDataChanged` | Valida els ACK abans que caduqui el buffer i n'espera l'encuament durable. |
| `RouteAcknowledgmentWorker` | `doWork` | Aplica l'ACK independentment del backoff de l'enviament i reprèn una neteja fallida. |
| `RouteTransferProtocol` | `isActivityId`, `acknowledgment` | Centralitza rutes, claus, versió, límit i validació estricta dels UUID i tipus. |

```mermaid
sequenceDiagram
    participant E as ExerciseService
    participant DB as Room
    participant W as WorkManager
    participant T as RoutePhoneTransfer
    participant DL as Data Layer
    participant P as Mòbil
    E->>DB: COMMIT COMPLETED + PENDING + mostres
    E->>W: send(uuid)
    W->>T: synchronize(uuid)
    T->>DL: Consulta ACK existent
    T->>DB: Exporta instantània per pàgines
    T->>DL: Publica Asset JSON v1
    DL->>P: Sincronitza activitat
    P->>P: Valida i confirma transacció Room
    P->>DL: Publica ACK persistent
    DL->>W: Servei valida i encua ACK
    W->>T: onPhoneAcknowledged
    T->>DB: PENDING → ACKNOWLEDGED + cleanupPending
    T->>DL: Retira activitat local
    T->>DB: cleanupPending = false
```

L'exportació conserva nuls, zeros coneguts, temps Unix, seqüències, segmentIndex i pols
decimal. El pols s'ordena per temps i per clau monotònica com a desempat; aquesta clau
no apareix al JSON. GPS i pols admeten llistes buides. Cada reintent genera el mateix
contingut a partir de dades finalitzades immutables, sense afegir marques variables.

El fitxer privat es tanca i es retira també en errors i cancel·lacions. Les restes d'un
procés mort es netegen abans de la següent exportació. El descriptor d'Asset continua
obert fins que Play Services acaba de copiar-lo. Els buffers de Data Layer s'alliberen.
Si el procés mor després del commit de l'ACK, la marca de Room permet reprendre la retirada.
Els ACK del mòbil es conserven; cal acordar-ne la retenció abans d'ampliar el desplegament.

Un payload invàlid o massa gran queda PENDING; el worker finalitza amb error i ho registra.
Es podrà tornar a intentar en recuperar pendents a l'inici. Els errors temporals reintenten
amb backoff. No s'envien fragments ni s'eliminen mostres per encaixar en el límit.

## Proves reproduïbles

Des de l'arrel del projecte, a PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug --console=plain
$watchSerial = "SERIAL_DEL_RELLOTGE"
adb -s $watchSerial install -r app/build/outputs/apk/debug/app-debug.apk
adb -s $watchSerial install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s $watchSerial shell am instrument -w cat.ruteta.phone.test/cat.ruteta.watch.testing.RouteTransferTestRunner
```

El runner substitueix l'Application de producció perquè les proves no activin la
recuperació de gravacions reals. Les proves de Room fan servir una base en memòria;
la prova de migració crea una base separada a partir de l'esquema v2.

Les proves locals cobreixen publicació sense ACK, errors, cancel·lació, duplicats,
UUID/versió/ruta/tipus incorrectes, exclusió mútua, recuperació i límit exacte de bytes.
Les instrumentades cobreixen paginació amb empats, JSON idèntic en reintents, nuls,
zeros, llistes buides, estats condicionals, neteja de fitxers, límit i migració 2 → 3.
Una prova addicional mesura un JSON sintètic de vuit hores a 1 Hz per GPS i pols.

## Prova conjunta amb el mòbil

Instal·lar els dos APK amb `cat.ruteta.phone` i el mateix certificat, un únic
rellotge i un únic mòbil emparellats. El mòbil ha de limitar la lectura de l'Asset
a 16 MiB abans de carregar-lo complet i ha de deixar la pujada al backend pendent.

1. Obrir Ruteta i acabar una gravació real. A Logcat, amb etiqueta `RutetaTransfer`,
   comprovar el commit COMPLETED/PENDING i apuntar l'UUID.
2. Cotejar amb el mòbil l'UUID i els recomptes GPS, segments i pols. La publicació
   de Play Services per si sola no ha de canviar l'estat a ACKNOWLEDGED.
3. Quan el mòbil confirmi Room, comprovar ACKNOWLEDGED i cleanup=0 al rellotge.
   Comprovar que el DataItem d'activitat ha desaparegut i que l'ACK continua disponible.
4. Reenviar el mateix contingut des del rellotge abans de l'ACK o repetir la importació
   al mòbil; ha de conservar una única activitat i respondre amb el mateix ACK.
5. Repetir finalitzant amb el mòbil desconnectat i reconnectant-lo després, també
   sense Internet al mòbil però amb la connexió Data Layer disponible.
6. Amb el banc de proves del mòbil, publicar ACK de versió incorrecta, UUID de ruta
   diferent o tipus de versió String/Long. L'activitat correcta ha de continuar PENDING.
7. Tancar/reobrir el rellotge amb l'ACK ja existent per comprovar la reconciliació
   sense necessitat d'un esdeveniment nou.

Diagnòstic de només lectura, protegit pel permís DUMP i disponible només a debug:

```powershell
adb -s $watchSerial shell am broadcast -a cat.ruteta.debug.TRANSFER_STATUS -n cat.ruteta.phone/cat.ruteta.watch.debug.transfer.RouteTransferDiagnosticsReceiver
adb -s $watchSerial logcat -d -s RutetaTransfer
```

No s'aboquen coordenades ni mostres de pols als logs. El backend correspon al hito següent.

## Resultats verificats el 30 de novembre de 2026

- Compilació debug i APK de proves correctes; `testDebugUnitTest` i `lintDebug` correctes.
- 6 proves instrumentades correctes al Samsung SM-R940, inclosa la migració 2 → 3.
- Activitat sintètica de 8 hores: 28.800 punts GPS + 28.800 mostres de pols;
  **4.597.141 bytes**, per sota dels 16 MiB acordats.
- `git diff --check` sense errors d'espais.
- Aplicació i APK de proves instal·lats al rellotge; dependències sincronitzades amb Android Studio.

| Prova real | UUID | GPS | Segments | Pols | JSON | Resultat |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| Mòbil connectat | daa6b292-c2c1-4eb1-ba9c-c2e9a1d9c890 | 61 | 1 | 0 | 7.847 bytes | COMPLETED/PENDING a les 20:18:19; publicació a les 20:18:21; ACKNOWLEDGED a les 20:18:22; cleanup=0. |
| Mòbil desconnectat en finalitzar, amb pausa i represa | 8df0385a-8992-4f5e-83c5-bf2c416c91fa | 13 | 2 | 0 | 1.862 bytes | COMPLETED/PENDING a les 20:23:34; publicació i reintent amb els mateixos bytes; continua PENDING a les 20:23:46; ACKNOWLEDGED a les 20:24:27 després de reconnectar Bluetooth; cleanup=0. |

A la segona prova, el mòbil tenia Wi-Fi i Bluetooth apagats i cap xarxa activa
(`Active default network: none`). Es va reactivar només Bluetooth: l'ACK va arribar
a les 20:24:27. Abans de restaurar Wi-Fi i dades, a les 20:28, el mòbil encara no
tenia xarxa activa. Finalment s'han restaurat Wi-Fi, dades i Bluetooth al seu estat inicial.

La primera recepció també es va corroborar al log del mòbil amb el mateix UUID
i `result=ACK_STORED`. Al rellotge, els dos registres continuen COMPLETED/ACKNOWLEDGED
amb cleanup=0 després de les proves.

El rellotge estava carregant: no hi ha hagut lectures reals de pols. La preservació
del pols decimal s'ha comprovat amb les proves sintètiques. UUID i versió incorrectes
s'han comprovat en les proves locals i de Room al rellotge; queda pendent la injecció
d'un ACK incorrecte des del dispositiu mòbil i el coteig independent dels recomptes
de les dues gravacions a la base real del mòbil. Tampoc s'ha forçat una mort de procés
exactament entre commit d'ACK i retirada; aquesta recuperació està coberta amb fakes.

## Ruteta Wear Pre-release 1.0

Primera versió MVP per distribuir com a APK signat exclusivament dins de l’equip.
La transferència del rellotge al mòbil és local. La prova de segmentació després
d’una pausa queda pendent i no bloqueja aquesta distribució interna.

Abans de la primera versió pública, generar una clau de signatura de producció amb un certificat nou. Els APK del mòbil i del rellotge han de compartir el certificat de signatura de l’app perquè Data Layer funcioni. Planificar el pas des de la pre-release: Android només permet actualitzar sobre la instal·lació existent amb una signatura compatible.

## Prova amb l’APK de release del 2 de desembre de 2026

- **Transferència verificada:** el mòbil va desar 404 punts GPS i 1.399 mostres de pols. Logcat confirma que el rellotge va passar de `COMPLETED/PENDING` a `ACKNOWLEDGED` per al mateix UUID.
- **Segmentació després d’una pausa — prova incompleta:** els 404 punts corresponen a un sol segment. La primera part es va fer en interiors i és possible que encara no hi hagués cap posició GPS vàlida abans de la pausa. Per completar la prova, cal repetir-la amb punts vàlids abans de pausar i després de reprendre. Aquesta comprovació queda pendent i no bloqueja la primera release.

## Referències

- [Esdeveniments i filtres de WearableListenerService](https://developer.android.com/training/wearables/data/events)
- [DataClient i consultes literals](https://developers.google.com/android/reference/com/google/android/gms/wearable/DataClient)
- [Cicle de vida del descriptor d'Asset](https://developers.google.com/android/reference/com/google/android/gms/wearable/Asset)
- [Treballs únics de WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/manage-work)
