package com.example

import com.example.astrology.VedicAstrologyEngine
import com.example.astrology.VedicConstants
import com.example.domain.model.AyanamsaType
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.DashaYearMode
import com.example.domain.model.HouseConvention
import com.example.domain.model.NodeMode
import com.example.domain.model.TimeAccuracy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

class VedicAstrologyEngineTest {

    @Test
    fun lahiri_ayanamsa_matches_reference_at_j2000_and_2026() {
        val j2000 = VedicAstrologyEngine.toAstroTime(Instant.parse("2000-01-01T12:00:00Z"))
        val meanJ2000 = VedicAstrologyEngine.computeMeanAyanamsaDegrees(j2000, AyanamsaType.LAHIRI_CHITRAPAKSHA)
        val trueJ2000 = VedicAstrologyEngine.computeTrueAyanamsaDegrees(j2000, AyanamsaType.LAHIRI_CHITRAPAKSHA)
        // Expected: mean ~23°51'25.5" (23.8571°), true ~23°51'11.6" (23.8532°)
        assertEquals(23.8571, meanJ2000, 0.0005)
        assertEquals(23.8532, trueJ2000, 0.001)

        val t2026 = VedicAstrologyEngine.toAstroTime(Instant.parse("2026-01-01T00:00:00Z"))
        val true2026 = VedicAstrologyEngine.computeTrueAyanamsaDegrees(t2026, AyanamsaType.LAHIRI_CHITRAPAKSHA)
        // Expected: ~24°13'13" (24.220°) ± 0.01°
        assertEquals(24.220, true2026, 0.01)
    }

    @Test
    fun true_chitra_spica_matches_lahiri_closely_at_j2000() {
        val j2000 = VedicAstrologyEngine.toAstroTime(Instant.parse("2000-01-01T12:00:00Z"))
        val lahiri = VedicAstrologyEngine.computeTrueAyanamsaDegrees(j2000, AyanamsaType.LAHIRI_CHITRAPAKSHA)
        val chitra = VedicAstrologyEngine.computeTrueAyanamsaDegrees(j2000, AyanamsaType.TRUE_CHITRA)
        assertTrue("True Chitra ($chitra) should be within 0.05° of Lahiri ($lahiri)", abs(chitra - lahiri) < 0.05)
    }

    @Test
    fun vernal_equinox_sun_tropical_longitude_is_near_zero() {
        // March equinox 2026 occurs ~2026-03-20 14:46 UTC
        val t = VedicAstrologyEngine.toAstroTime(Instant.parse("2026-03-20T14:46:00Z"))
        val sunLon = VedicAstrologyEngine.computeTropicalLongitude(VedicConstants.SURYA, t, NodeMode.MEAN)
        val dist = minOf(sunLon, 360.0 - sunLon)
        assertTrue("Expected Sun near 0° tropical at equinox, got $sunLon", dist < 0.05)
    }

    @Test
    fun j2000_greenwich_sun_moon_and_nodes_match_ephemeris() {
        val birth = BirthDetails(
            dateOfBirth = "2000-01-01",
            localTime = "12:00:00",
            timeAccuracy = TimeAccuracy.EXACT,
            locationName = "Greenwich, UK",
            latitude = 51.4769,
            longitude = 0.0,
            timeZoneId = "UTC",
            locationConfirmed = true
        )
        val chart = VedicAstrologyEngine.calculate(birth, CalculationSettings())
        val sun = chart.grahas.first { it.id == VedicConstants.SURYA }
        val moon = chart.grahas.first { it.id == VedicConstants.CHANDRA }
        val rahu = chart.grahas.first { it.id == VedicConstants.RAHU }
        val ketu = chart.grahas.first { it.id == VedicConstants.KETU }

        // Sun J2000.0 tropical ~280.37° -> sidereal ~256.5° (Dhanu, rashi 8)
        assertEquals(280.37, sun.tropicalLongitude, 0.1)
        assertEquals(8, sun.rashiIndex)
        // Moon J2000.0 tropical ~223.3° -> sidereal ~199.4° (Tula, rashi 6, Swati = 14)
        assertEquals(223.3, moon.tropicalLongitude, 0.5)
        assertEquals(6, moon.rashiIndex)
        assertEquals(14, moon.nakshatraIndex)
        val mars = chart.grahas.first { it.id == VedicConstants.MANGAL }
        val jupiter = chart.grahas.first { it.id == VedicConstants.GURU }
        val saturn = chart.grahas.first { it.id == VedicConstants.SHANI }
        // Apparent geocentric tropical longitudes at J2000.0 (JPL DE405 / Swiss Ephemeris reference)
        assertEquals(327.9, mars.tropicalLongitude, 0.2)
        assertEquals(25.25, jupiter.tropicalLongitude, 0.2)
        assertEquals(40.4, saturn.tropicalLongitude, 0.2)
        assertEquals(125.04, rahu.tropicalLongitude, 0.1)
        // Ketu is exactly 180° opposite Rahu
        assertEquals(VedicConstants.normalize360(rahu.siderealLongitude + 180.0), ketu.siderealLongitude, 1e-6)
        val lagna = requireNotNull(chart.lagna)
        // At 12:00 UTC on Jan 1 at Greenwich (local solar noon, GAST ~18h41m -> 280°), Lagna is near Aries (0) / Taurus (1)
        assertTrue("Expected Lagna in Aries/Taurus at Greenwich noon J2000, got ${lagna.rashiIndex}", lagna.rashiIndex in listOf(0, 1))
    }

    @Test
    fun demo_jaipur_chart_has_expected_sun_and_lagna() {
        val birth = BirthDetails(
            dateOfBirth = "1989-07-14",
            localTime = "06:42:00",
            timeAccuracy = TimeAccuracy.EXACT,
            locationName = "Jaipur, India",
            latitude = 26.9124,
            longitude = 75.7873,
            timeZoneId = "Asia/Kolkata",
            locationConfirmed = true
        )
        val chart = VedicAstrologyEngine.calculate(birth, CalculationSettings())
        val sun = chart.grahas.first { it.id == VedicConstants.SURYA }
        val lagna = chart.lagna!!
        // July 14 is ~2 days before Karka Sankranti -> Sun in late Mithuna (rashi 2, ~27°-28°)
        assertEquals(2, sun.rashiIndex)
        assertTrue("Expected Sun ~27°-29° Mithuna, got ${sun.degreeInRashi}", sun.degreeInRashi in 26.5..29.5)
        // 06:42 IST in Jaipur is ~1 hr after sunrise -> Lagna has moved into Karka (rashi 3)
        assertEquals(3, lagna.rashiIndex)
        // True node Ketu = Rahu + 180
        val trueNodeChart = VedicAstrologyEngine.calculate(birth, CalculationSettings(nodeMode = NodeMode.TRUE))
        val rTrue = trueNodeChart.grahas.first { it.id == VedicConstants.RAHU }
        val kTrue = trueNodeChart.grahas.first { it.id == VedicConstants.KETU }
        assertEquals(VedicConstants.normalize360(rTrue.siderealLongitude + 180.0), kTrue.siderealLongitude, 1e-6)
    }

    @Test
    fun unknown_birth_time_never_substitutes_noon() {
        val birth = BirthDetails(
            dateOfBirth = "1995-08-20",
            localTime = "",
            timeAccuracy = TimeAccuracy.UNKNOWN,
            locationName = "New Delhi, India",
            latitude = 28.6139,
            longitude = 77.2090,
            timeZoneId = "Asia/Kolkata",
            locationConfirmed = true
        )
        val chart = VedicAstrologyEngine.calculate(birth, CalculationSettings())
        assertEquals(TimeAccuracy.UNKNOWN, chart.timeAccuracy)
        assertNull("Lagna must be null when time is unknown", chart.lagna)
        assertNull("Dasha must be null when time is unknown", chart.dasha)
        assertTrue("Exact graha list must be empty when time is unknown", chart.grahas.isEmpty())
        assertTrue("Bhav list must be empty when time is unknown", chart.bhavs.isEmpty())
        assertEquals(9, chart.unknownTimeRanges.size)
        assertTrue(chart.unknownTimePossibleNakshatras.isNotEmpty())
        assertTrue(chart.uncertaintyNotes.any { it.contains("Noon has NOT been substituted", ignoreCase = true) })
    }

    @Test
    fun approximate_birth_time_computes_drift_check() {
        val birth = BirthDetails(
            dateOfBirth = "1992-04-10",
            localTime = "10:15:00",
            timeAccuracy = TimeAccuracy.APPROXIMATE,
            uncertaintyMinutes = 45,
            locationName = "Mumbai, India",
            latitude = 19.0760,
            longitude = 72.8777,
            timeZoneId = "Asia/Kolkata",
            locationConfirmed = true
        )
        val chart = VedicAstrologyEngine.calculate(birth, CalculationSettings())
        assertNotNull(chart.approximateDriftCheck)
        assertEquals(45, chart.approximateDriftCheck!!.windowMinutes)
        assertTrue(chart.uncertaintyNotes.any { it.contains("Approximate", ignoreCase = true) })
    }

    @Test
    fun vimshottari_dasha_sums_to_120_years_and_clips_prebirth_antardashas() {
        // Place Moon halfway through Ashwini (6° 40' = 6.666667°): Ketu 7y -> 3.5y balance
        val birthInstant = Instant.parse("2000-01-01T00:00:00Z")
        val dasha = VedicAstrologyEngine.computeVimshottariDasha(
            moonSiderealLon = 360.0 / 54.0,
            birthInstant = birthInstant,
            zone = ZoneId.of("UTC"),
            daysPerYear = DashaYearMode.GREGORIAN_365_2425.daysPerYear
        )
        assertEquals(0, dasha.startingNakshatraIndex)
        assertEquals(VedicConstants.KETU, dasha.startingLordId)
        assertEquals(0.5, dasha.balanceRemainingFraction, 1e-6)
        assertEquals(120, dasha.mahadashas.sumOf { it.years })
        val firstMd = dasha.mahadashas.first()
        assertEquals("2000-01-01", firstMd.startDate)
        assertTrue("Some antardashas should have ended prior to birth", firstMd.antardashas.any { it.endedBeforeBirth })
        assertTrue("One antardasha should start at birth", firstMd.antardashas.any { it.startsAtBirth })
    }

    @Test
    fun all_house_conventions_produce_12_bhavs() {
        val birth = BirthDetails(
            dateOfBirth = "1985-11-03",
            localTime = "21:30:00",
            timeAccuracy = TimeAccuracy.EXACT,
            locationName = "Bengaluru, India",
            latitude = 12.9716,
            longitude = 77.5946,
            timeZoneId = "Asia/Kolkata",
            locationConfirmed = true
        )
        HouseConvention.entries.forEach { conv ->
            val chart = VedicAstrologyEngine.calculate(birth, CalculationSettings(houseConvention = conv))
            assertEquals(12, chart.bhavs.size)
            assertTrue(chart.grahas.all { it.bhav in 1..12 })
        }
    }
}
