# Configuració de Gradle

| Fitxer | Funció |
| --- | --- |
| [libs.versions.toml](libs.versions.toml) | Catàleg central de versions de plugins i biblioteques utilitzat pels fitxers `build.gradle.kts`. |
| [gradle-daemon-jvm.properties](gradle-daemon-jvm.properties) | Criteri del JDK del procés de Gradle: versió 25, amb URLs de resolució per plataforma. |
| [wrapper/gradle-wrapper.properties](wrapper/gradle-wrapper.properties) | Versió Gradle 9.9.1 i suma de verificació de la distribució. |

Executeu el wrapper de l'arrel del projecte (`gradlew` o `gradlew.bat`) perquè l'equip faci servir la mateixa versió de Gradle. La compatibilitat de compilació Java/Kotlin de l'app es declara separadament a [app/build.gradle.kts](../app/build.gradle.kts).
