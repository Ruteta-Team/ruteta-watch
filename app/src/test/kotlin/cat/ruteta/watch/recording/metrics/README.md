# `MetricsTest`

[MetricsTest.kt](MetricsTest.kt) comprova les funcions pures de [recording/metrics](../../../../../../../main/kotlin/cat/ruteta/watch/recording/metrics/README.md).

| Test | Comprovació |
| --- | --- |
| `zoneBoundariesUseConfiguredMaximum` | Zones 1–5 als límits del 60, 70, 80 i 90 %, i adaptació quan canvia el màxim. |
| `missingOrInvalidMeasurementsNeverBecomeARealZone` | Absència de zona amb dades nulles, zero, infinites o invàlides. |
| `paceConvertsMetersPerSecondToMinutesPerKilometer` | Conversió de m/s a min/km i guió per lectures no utilitzables. |
| `distanceUsesCatalanDecimalCommaAndKilometers` | Conversió a km, coma decimal catalana, zero vàlid i dades invàlides. |
