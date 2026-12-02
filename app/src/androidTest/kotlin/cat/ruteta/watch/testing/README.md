# Runner instrumentat

[RouteTransferTestRunner.kt](RouteTransferTestRunner.kt) substitueix `RutetaApplication` per una `Application` bàsica durant les proves. Així, l'inici de les proves no programa la recuperació de transferències ni processa gravacions que hi pugui haver al dispositiu.

El manifest de test el selecciona a [build.gradle.kts](../../../../../../../build.gradle.kts) com a `testInstrumentationRunner`. Per executar-lo i consultar els grups de proves, vegeu el [README d'androidTest](../../../../../README.md).
