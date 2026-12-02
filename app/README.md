# Mòdul `app`

És l'únic mòdul Gradle de `ruteta-watch` (`:app`). Genera l'APK Wear OS amb Jetpack Compose per a Wear, Health Services, Room, WorkManager i Google Play Services Wearable.

## Configuració

La configuració és a [build.gradle.kts](build.gradle.kts). El `namespace` és `cat.ruteta.watch` i l'`applicationId` és `cat.ruteta.phone`: la coincidència de l'identificador i la signatura amb l'app mòbil és necessària per a Data Layer. Els identificadors de paquet de les classes del rellotge continuen sent `cat.ruteta.watch`.

La compilació apunta a SDK 37, l'API mínima és 30 i el codi fa servir Java 17. El catàleg de versions és a [libs.versions.toml](../gradle/libs.versions.toml). L'esquema de la base de dades Room es genera a [schemas/](schemas/README.md).

## Fonts i variants

| Carpeta | Contingut |
| --- | --- |
| [src/main/](src/main/README.md) | Aplicació instal·lable: manifest, Kotlin i recursos. |
| [src/debug/](src/debug/README.md) | Diagnòstics, proves manuals de Data Layer i previews, només en debug. |
| [src/test/](src/test/README.md) | Proves JVM de mètriques i transferència. |
| [src/androidTest/](src/androidTest/README.md) | Proves instrumentades de Room, exportació i migració. |
| [schemas/](schemas/README.md) | Esquemes exportats de la base de dades per validar migracions. |

La variant `release` no ofusca el codi actualment. Aquesta configuració no implica que la versió prèvia ja estigui llesta per publicar-se.
