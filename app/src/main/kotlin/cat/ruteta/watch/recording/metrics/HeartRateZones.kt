package cat.ruteta.watch.recording.metrics

/** Zones de visualització que fan servir un màxim de referència. */
object HeartRateZones {
    // Límits de la referència automàtica de Ruteta, sense valor de diagnòstic.
    internal const val PRESET_MAXIMUM_BPM = 190
    internal const val MAX_REFERENCE_BPM = 240

    /**
     * Calcula la zona de l'1 al 5 a partir del pols i la freqüència màxima configurada. Retorna null
     * quan les dades no són vàlides.
     */
    fun zone(heartRateBpm: Double?, maximumHeartRateBpm: Int?): Int? {
        if (heartRateBpm == null || !heartRateBpm.isFinite() || heartRateBpm <= 0.0 ||
            maximumHeartRateBpm == null || maximumHeartRateBpm <= 0) return null
        val percentage = heartRateBpm * 100.0 / maximumHeartRateBpm
        return when {
            percentage < 60.0 -> 1
            percentage < 70.0 -> 2
            percentage < 80.0 -> 3
            percentage < 90.0 -> 4
            else -> 5
        }
    }
}
