# Mètriques de pantalla

Aquest paquet transforma lectures de Health Services en valors de visualització; no és la font persistent de la ruta.

| Fitxer | Funció |
| --- | --- |
| [HeartRateZones.kt](HeartRateZones.kt) | Classifica el pols en cinc zones segons el percentatge d'una freqüència màxima de referència. Retorna cap zona per a dades absents o invàlides. |
| [MetricFormat.kt](MetricFormat.kt) | Mostra el ritme en min/km i la distància en km amb format català; usa `—` quan la lectura no és utilitzable. |

El màxim de referència automàtic és 190 BPM; les zones són indicadors de la interfície, no una interpretació mèdica. [MetricsTest](../../../../../../../test/kotlin/cat/ruteta/watch/recording/metrics/MetricsTest.kt) comprova límits, entrades invàlides i format.
