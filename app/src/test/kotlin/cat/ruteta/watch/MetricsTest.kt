package cat.ruteta.watch

import org.junit.Assert.*
import org.junit.Test

class MetricsTest {
    @Test fun zoneBoundariesUseConfiguredMaximum() {
        assertEquals(1, HeartRateZones.zone(119.9, 200))
        assertEquals(2, HeartRateZones.zone(120.0, 200))
        assertEquals(3, HeartRateZones.zone(140.0, 200))
        assertEquals(4, HeartRateZones.zone(160.0, 200))
        assertEquals(5, HeartRateZones.zone(180.0, 200))
        assertEquals(5, HeartRateZones.zone(210.0, 200))
        assertEquals(3, HeartRateZones.zone(112.0, 160))
    }

    @Test fun missingOrInvalidMeasurementsNeverBecomeARealZone() {
        assertNull(HeartRateZones.zone(null, 200))
        assertNull(HeartRateZones.zone(0.0, 200))
        assertNull(HeartRateZones.zone(Double.NaN, 200))
        assertNull(HeartRateZones.zone(Double.POSITIVE_INFINITY, 200))
        assertNull(HeartRateZones.zone(120.0, null))
        assertNull(HeartRateZones.zone(120.0, 0))
    }

    @Test fun paceConvertsMetersPerSecondToMinutesPerKilometer() {
        assertEquals("4:48", MetricFormat.pace(1000.0 / 288))
        assertEquals("—", MetricFormat.pace(null))
        assertEquals("—", MetricFormat.pace(0.0))
        assertEquals("—", MetricFormat.pace(Double.NaN))
    }

    @Test fun distanceUsesCatalanDecimalCommaAndKilometers() {
        assertEquals("21,8", MetricFormat.distance(21800.0))
        assertEquals("0,0", MetricFormat.distance(0.0))
        assertEquals("—", MetricFormat.distance(null))
        assertEquals("—", MetricFormat.distance(-1.0))
    }
}
