package cat.ruteta.watch.recording.metrics



object MetricFormat {
    /** Converteix m/s a km/h amb format català; rebutja lectures absents o invàlides. */
    fun speed(metersPerSecond: Double?): String =
        if (metersPerSecond == null || !metersPerSecond.isFinite() || metersPerSecond < 0 ||
            !(metersPerSecond * 3.6).isFinite()) "—"
        else "%.1f".format(java.util.Locale.forLanguageTag("ca"), metersPerSecond * 3.6)

    /**
     * Converteix una velocitat en m/s a minuts i segons per quilòmetre. Mostra un guió per a lectures
     * absents, no finites o massa baixes.
     */
    fun pace(speed: Double?): String {
        if (speed == null || !speed.isFinite() || speed <= 0.1) return "—"
        val seconds = (1000 / speed).toInt()
        return "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
    }
    /**
     * Converteix metres a quilòmetres amb un decimal i format català. Mostra un guió si la distància
     * és absent o invàlida.
     */
    fun distance(meters: Double?): String =
        if (meters == null || !meters.isFinite() || meters < 0) "—"
        else "%.1f".format(java.util.Locale.forLanguageTag("ca"), meters / 1000)
}
