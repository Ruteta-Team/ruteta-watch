# ruteta-watch

Aplicació de Ruteta per a Wear OS. Enregistra activitats de córrer i d'excursionisme amb Health Services, desa les dades al rellotge i envia les activitats acabades a l'aplicació mòbil mitjançant Wear OS Data Layer.

> **Estat:** Ruteta Wear Pre-release 1.0, MVP per distribuir com a APK signat dins de l’equip.

## Pre-release 1.0

- **Verificat en un rellotge real:** transferència al mòbil des de l’APK de release, amb punts GPS, mostres de pols i confirmació de recepció al rellotge.
- **Prova incompleta:** separació dels segments GPS després d’una pausa. Cal repetir-la amb posicions vàlides abans de pausar i després de reprendre. Queda pendent i no bloqueja la distribució interna.
- **Millores pendents:** preparar el GPS i el sensor de pols abans de començar i avisar quan el rellotge obté la primera posició GPS vàlida. [Notes de millora](docs/PROJECT_STRUCTURE.md)
- **Signatura:** els APK del rellotge i del mòbil han de compartir l’identificador d’aplicació i el certificat de signatura per a Data Layer. Abans de la primera versió pública, cal generar una clau i un certificat de producció nous i planificar com conservar les gravacions en el pas des de la pre-release.

Els passos i resultats detallats són a [Transferència rellotge–mòbil](docs/WATCH_ACTIVITY_TRANSFER.md).

## Funcions implementades

- Inici, pausa, represa i finalització d'una activitat; mostra de ritme, distància i freqüència cardíaca, amb zones de pols basades en el màxim configurat o registrat.
- Enregistrament de punts GPS i mostres de pols durant els intervals actius. Les pauses i els buits llargs de GPS separen els trams de la ruta.
- Persistència local amb Room, inclosa la conservació d'activitats interrompudes i la recuperació d'una sessió que Health Services encara manté activa.
- Exportació JSON v1 de les activitats completades. WorkManager gestiona els intents i Data Layer els envia al mòbil. L'activitat continua pendent fins que arriba una confirmació vàlida d'emmagatzematge al mòbil.

La recepció al mòbil i la pujada al servidor pertanyen als projectes respectius. El rellotge conserva les dades locals després de la confirmació; no hi ha una política d'esborrat automàtic de les gravacions.

## Obrir i provar

1. Obriu aquesta carpeta, `ruteta-watch`, com a projecte a Android Studio i espereu la sincronització de Gradle.
2. Configureu l'Android SDK amb la plataforma 37. El projecte fixa Java 25 per al procés de Gradle i Java 17 per al codi Kotlin/Android; el resolutor Foojay pot obtenir el JDK del procés de Gradle.
3. Trieu un dispositiu Wear OS amb Google Play Services. L'app declara API mínima 30 i necessita ubicació precisa, reconeixement d'activitat i permís de freqüència cardíaca. Per provar la transferència, aparelleu-lo amb un mòbil que tingui l'app de Ruteta instal·lada amb el mateix identificador d'aplicació i certificat de signatura.
4. Executeu la configuració `app` d'Android Studio. Els permisos es demanen des de la interfície abans d'iniciar una activitat.

Des de PowerShell, a l'arrel d'aquest projecte:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain
.\gradlew.bat :app:assembleDebugAndroidTest --console=plain
```

Les proves instrumentades necessiten un rellotge o emulador Wear OS. El runner és `cat.ruteta.watch.testing.RouteTransferTestRunner`; vegeu [les proves instrumentades](app/src/androidTest/README.md) per executar-les. Les proves de lògica local són a [les proves unitàries](app/src/test/README.md).

## On és cada peça

| Ruta | Responsabilitat |
| --- | --- |
| [app/](app/README.md) | Únic mòdul Gradle de l'aplicació, variants i proves. |
| [gravació](app/src/main/kotlin/cat/ruteta/watch/recording/README.md) | Health Services, estat de la sessió i acceptació de mostres. |
| [dades](app/src/main/kotlin/cat/ruteta/watch/data/README.md) | Entitats, DAO i transaccions de Room. |
| [transferència](app/src/main/kotlin/cat/ruteta/watch/transfer/README.md) | JSON v1, Data Layer, confirmacions i treballs persistents. |
| [interfície](app/src/main/kotlin/cat/ruteta/watch/ui/README.md) | Components visuals i tema de Wear OS. |
| [docs/](docs/README.md) | Estructura i procediment tècnic de transferència. |
| [profiler/](profiler/README.md) | Captures i anàlisi de rendiment de la versió en proves. |

## Documentació i estat de les proves

- [Estructura del codi](docs/PROJECT_STRUCTURE.md): organització per funcionalitat i compatibilitat de workers.
- [Transferència rellotge–mòbil](docs/WATCH_ACTIVITY_TRANSFER.md): protocol, recuperació, procediments i resultats datats. Consulteu aquest document per a les comprovacions manuals encara pendents.

Quan canviï el comportament, actualitzeu el README del paquet afectat i les instruccions de prova en el mateix canvi. No inclogueu dades personals de rutes ni secrets a les captures, exemples o logs.
