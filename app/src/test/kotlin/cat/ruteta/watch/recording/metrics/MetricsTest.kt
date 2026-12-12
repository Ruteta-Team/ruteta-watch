package cat.ruteta.watch.recording.metrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MetricsTest {
    @Test fun speedConvertsToKilometersPerHour() {
        assertEquals("36,0", MetricFormat.speed(10.0))
        assertEquals("0,0", MetricFormat.speed(0.0))
        for (invalid in listOf(null, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals("—", MetricFormat.speed(invalid))
        }
    }

    /** Comprova que els límits de les zones s'adapten a la freqüència màxima configurada. */
    @Test fun zoneBoundariesUseConfiguredMaximum() {
        assertEquals(1, HeartRateZones.zone(119.9, 200))
        assertEquals(2, HeartRateZones.zone(120.0, 200))
        assertEquals(3, HeartRateZones.zone(140.0, 200))
        assertEquals(4, HeartRateZones.zone(160.0, 200))
        assertEquals(5, HeartRateZones.zone(180.0, 200))
        assertEquals(5, HeartRateZones.zone(210.0, 200))
        assertEquals(3, HeartRateZones.zone(112.0, 160))
    }

    /** Comprova que les lectures absents o invàlides no produeixen cap zona. */
    @Test fun missingOrInvalidMeasurementsNeverBecomeARealZone() {
        assertNull(HeartRateZones.zone(null, 200))
        assertNull(HeartRateZones.zone(0.0, 200))
        assertNull(HeartRateZones.zone(Double.NaN, 200))
        assertNull(HeartRateZones.zone(Double.POSITIVE_INFINITY, 200))
        assertNull(HeartRateZones.zone(120.0, null))
        assertNull(HeartRateZones.zone(120.0, 0))
    }

    /** Comprova la conversió de m/s a min/km i el marcador que es mostra amb velocitats invàlides. */
    @Test fun paceConvertsMetersPerSecondToMinutesPerKilometer() {
        assertEquals("4:48", MetricFormat.pace(1000.0 / 288))
        assertEquals("—", MetricFormat.pace(null))
        assertEquals("—", MetricFormat.pace(0.0))
        assertEquals("—", MetricFormat.pace(Double.NaN))
    }

    /**
     * Comprova la conversió a quilòmetres, l'ús de la coma decimal i el tractament de distàncies
     * invàlides.
     */
    @Test fun distanceUsesCatalanDecimalCommaAndKilometers() {
        assertEquals("21,8", MetricFormat.distance(21800.0))
        assertEquals("0,0", MetricFormat.distance(0.0))
        assertEquals("—", MetricFormat.distance(null))
        assertEquals("—", MetricFormat.distance(-1.0))
    }
}
