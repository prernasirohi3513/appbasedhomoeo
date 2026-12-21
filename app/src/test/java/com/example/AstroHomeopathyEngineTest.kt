package com.example

import com.example.astrology.AstroHomeopathyCatalog
import com.example.astrology.AstroHomeopathyEngine
import com.example.astrology.AstroHomeopathyReport
import com.example.astrology.PeriodPhase
import com.example.astrology.VedicAstrologyEngine
import com.example.astrology.VedicConstants
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.ChartVersion
import com.example.domain.model.TimeAccuracy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AstroHomeopathyEngineTest {

    private val referenceDate: LocalDate = LocalDate.of(2026, 6, 15)

    private fun buildChartVersion(
        id: String,
        birth: BirthDetails,
        settings: CalculationSettings = CalculationSettings()
    ): ChartVersion {
        val computed = VedicAstrologyEngine.calculate(birth, settings)
        return ChartVersion(
            id = id,
            caseId = "TEST-CASE",
            versionNumber = 1,
            birthDetails = birth,
            settings = settings,
            computed = computed,
            createdAtMillis = 1_700_000_000_000L
        )
    }

    private val jaipurChart: ChartVersion by lazy {
        buildChartVersion(
            id = "c1",
            birth = BirthDetails(
                dateOfBirth = "1989-07-14",
                localTime = "06:42:00",
                timeAccuracy = TimeAccuracy.EXACT,
                locationName = "Jaipur, India",
                latitude = 26.9124,
                longitude = 75.7873,
                timeZoneId = "Asia/Kolkata",
                locationConfirmed = true
            )
        )
    }

    private val mumbaiChart: ChartVersion by lazy {
        buildChartVersion(
            id = "c2",
            birth = BirthDetails(
                dateOfBirth = "1995-02-18",
                localTime = "19:15:00",
                timeAccuracy = TimeAccuracy.EXACT,
                locationName = "Mumbai, India",
                latitude = 19.0760,
                longitude = 72.8777,
                timeZoneId = "Asia/Kolkata",
                locationConfirmed = true
            )
        )
    }

    private val unknownTimeChart: ChartVersion by lazy {
        buildChartVersion(
            id = "c3",
            birth = BirthDetails(
                dateOfBirth = "1995-08-20",
                localTime = "",
                timeAccuracy = TimeAccuracy.UNKNOWN,
                locationName = "New Delhi, India",
                latitude = 28.6139,
                longitude = 77.2090,
                timeZoneId = "Asia/Kolkata",
                locationConfirmed = true
            )
        )
    }

    @Test
    fun catalogGrahRemedyReferencesAllResolve() {
        assertTrue(AstroHomeopathyCatalog.REMEDIES.size >= 20)
        val navagrahas = listOf(
            VedicConstants.SURYA,
            VedicConstants.CHANDRA,
            VedicConstants.MANGAL,
            VedicConstants.BUDH,
            VedicConstants.GURU,
            VedicConstants.SHUKRA,
            VedicConstants.SHANI,
            VedicConstants.RAHU,
            VedicConstants.KETU
        )
        navagrahas.forEach { grahId ->
            val profile = AstroHomeopathyCatalog.grah(grahId)
            assertNotNull("Missing GrahChikitsaProfile for $grahId", profile)
            profile!!.primaryRemedyIds.forEach { rId ->
                assertNotNull("Missing primary remedy $rId for $grahId", AstroHomeopathyCatalog.REMEDIES[rId])
            }
            profile.secondaryRemedyIds.forEach { rId ->
                assertNotNull("Missing secondary remedy $rId for $grahId", AstroHomeopathyCatalog.REMEDIES[rId])
            }
        }
        (1..12).forEach { b ->
            assertNotNull("Missing BhavHealthTheme for Bhav $b", AstroHomeopathyCatalog.bhav(b))
        }
    }

    @Test
    fun differentChartsProduceDifferentCorrelationsAndReasons() {
        val r1 = AstroHomeopathyEngine.analyze(jaipurChart, referenceDate)
        val r2 = AstroHomeopathyEngine.analyze(mumbaiChart, referenceDate)

        assertFalse(r1.isUnknownTime)
        assertFalse(r2.isUnknownTime)
        assertTrue(r1.remedies.isNotEmpty())
        assertTrue(r2.remedies.isNotEmpty())
        assertTrue(r1.agePeriods.isNotEmpty())
        assertTrue(r2.agePeriods.isNotEmpty())
        assertTrue(r1.lifetimeUpaays.isNotEmpty())
        assertTrue(r2.lifetimeUpaays.isNotEmpty())
        assertEquals(r1.agePeriods.size, r1.ageUpaays.size)
        assertEquals(r2.agePeriods.size, r2.ageUpaays.size)

        val lagna1 = VedicConstants.rashi(jaipurChart.computed.lagna!!.rashiIndex).sanskrit
        val lagna2 = VedicConstants.rashi(mumbaiChart.computed.lagna!!.rashiIndex).sanskrit
        assertNotEquals("Test fixtures should have different Lagnas", lagna1, lagna2)

        assertTrue(
            "Chart 1 triggers should reference its actual Lagna ($lagna1)",
            r1.remedies.any { rem -> rem.triggers.any { it.tag == "LAGNA" && it.detail.en.contains(lagna1) } }
        )
        assertTrue(
            "Chart 2 triggers should reference its actual Lagna ($lagna2)",
            r2.remedies.any { rem -> rem.triggers.any { it.tag == "LAGNA" && it.detail.en.contains(lagna2) } }
        )

        val moon1 = VedicConstants.rashi(jaipurChart.computed.grahas.first { it.id == VedicConstants.CHANDRA }.rashiIndex).sanskrit
        assertTrue(
            "Chart 1 triggers should reference its actual Chandra rashi ($moon1)",
            r1.remedies.any { rem -> rem.triggers.any { it.tag == "CHANDRA" && it.detail.en.contains(moon1) } }
        )

        val ids1 = r1.remedies.map { it.profile.id }
        val ids2 = r2.remedies.map { it.profile.id }
        assertNotEquals("Distinct charts should produce distinct ranked remedy lists", ids1, ids2)
        assertNotEquals(
            "Distinct charts should produce distinct personalized reasons",
            r1.remedies.first().chartReason.en,
            r2.remedies.first().chartReason.en
        )
    }

    @Test
    fun agePeriodsComputeValidAgesAndSingleCurrentPeriod() {
        val report = AstroHomeopathyEngine.analyze(jaipurChart, referenceDate)

        assertNotNull(report.currentDashaSummary)
        assertEquals("36y 11m", report.currentAgeLabel?.en)

        val currentMds = report.agePeriods.filter { it.phase == PeriodPhase.CURRENT }
        assertEquals("Expected exactly one current Mahadasha", 1, currentMds.size)

        report.agePeriods.forEach { md ->
            assertTrue("Expected age range to start with 'Age ': ${md.ageRange.en}", md.ageRange.en.startsWith("Age "))
            assertTrue(md.healthThemes.en.isNotBlank())
            assertTrue(md.healthThemes.hi.isNotBlank())
            assertTrue(md.remedies.isNotEmpty())
            assertTrue(md.upaayPractice.en.isNotBlank())
            assertTrue(md.upaayWhyForAge.en.isNotBlank())
        }

        val activeMd = currentMds.single()
        val liveSubs = activeMd.subPeriods.filterNot { it.endedBeforeBirth }
        assertEquals("Expected exactly one current Antardasha", 1, liveSubs.count { it.phase == PeriodPhase.CURRENT })
        liveSubs.forEach { sub ->
            assertTrue(sub.remedies.isNotEmpty())
            assertTrue(sub.remedies.all { it.reason.en.isNotBlank() && it.reason.hi.isNotBlank() })
        }
    }

    @Test
    fun unknownBirthTimeNeverSubstitutesNoon() {
        val report = AstroHomeopathyEngine.analyze(unknownTimeChart, referenceDate)

        assertTrue(report.isUnknownTime)
        assertEquals(TimeAccuracy.UNKNOWN, report.timeAccuracy)
        assertNull(report.currentDashaSummary)
        assertTrue(report.agePeriods.isEmpty())
        assertTrue(report.ageUpaays.isEmpty())
        assertTrue(report.possibleNakshatras.isNotEmpty())
        assertTrue(report.remedies.isNotEmpty())
        assertTrue(
            "Unknown-time remedies must only use DATE SPAN triggers",
            report.remedies.all { rem -> rem.triggers.all { it.tag == "DATE SPAN" } }
        )
        assertTrue(report.lifetimeUpaays.isNotEmpty())
    }

    @Test
    fun neverOutputsPotencyOrDosingInstructions() {
        val caseInsensitiveDosing = Regex(
            """\b(6c|30c|200c|6x|12x|drops|globules|pills|twice daily|thrice daily|mg|ml)\b""",
            RegexOption.IGNORE_CASE
        )
        val uppercasePotency = Regex("""\b(1M|10M|CM|Q)\b""")

        fun collectTexts(report: AstroHomeopathyReport): List<String> = buildList {
            report.remedies.forEach { r ->
                add(r.profile.name)
                add(r.chartReason.en); add(r.chartReason.hi)
                add(r.simpleSummary.en); add(r.simpleSummary.hi)
                r.reasonPoints.forEach { pt -> add(pt.en); add(pt.hi) }
                add(r.howItHelps.en); add(r.howItHelps.hi)
                add(r.primaryFocusAreas.en); add(r.primaryFocusAreas.hi)
            }
            report.agePeriods.forEach { md ->
                add(md.healthThemes.en); add(md.healthThemes.hi)
                add(md.upaayPractice.en); add(md.upaayPractice.hi)
                add(md.upaayWhyForAge.en); add(md.upaayWhyForAge.hi)
                md.remedies.forEach { s -> add(s.reason.en); add(s.reason.hi) }
                md.subPeriods.forEach { ad ->
                    add(ad.healthThemes.en); add(ad.healthThemes.hi)
                    add(ad.upaayHint.en); add(ad.upaayHint.hi)
                    ad.remedies.forEach { s -> add(s.reason.en); add(s.reason.hi) }
                }
            }
            (report.lifetimeUpaays + report.ageUpaays).forEach { u ->
                add(u.practice.en); add(u.practice.hi)
                add(u.whyItHelps.en); add(u.whyItHelps.hi)
            }
            val outlook = report.outlook
            add(outlook.headline.en); add(outlook.headline.hi)
            outlook.activePeriodSummary?.let { add(it.en); add(it.hi) }
            outlook.activePratyantarLine?.let { add(it.en); add(it.hi) }
            outlook.likelyComplaints.forEach { c ->
                add(c.title.en); add(c.title.hi)
                add(c.everydaySymptoms.en); add(c.everydaySymptoms.hi)
                c.whySteps.forEach { w -> add(w.en); add(w.hi) }
                c.suggestedRemedies.forEach { s ->
                    add(s.remedy.name)
                    add(s.reason.en); add(s.reason.hi)
                }
            }
            outlook.activeTransits.forEach { t ->
                add(t.headline.en); add(t.headline.hi)
                add(t.simpleMeaning.en); add(t.simpleMeaning.hi)
            }
            outlook.todayUpaay?.let { u ->
                add(u.title.en); add(u.title.hi)
                add(u.practice.en); add(u.practice.hi)
                add(u.whyItHelps.en); add(u.whyItHelps.hi)
            }
        }

        listOf(jaipurChart, mumbaiChart, unknownTimeChart).forEach { chart ->
            val report = AstroHomeopathyEngine.analyze(chart, referenceDate)
            collectTexts(report).forEach { text ->
                assertNull(
                    "Unexpected dosing/potency match in: $text",
                    caseInsensitiveDosing.find(text)?.value
                )
                assertNull(
                    "Unexpected potency match in: $text",
                    uppercasePotency.find(text)?.value
                )
            }
        }
    }
    @Test
    fun visitDateOutlookComputesPratyantarTransitsAndComplaints() {
        val report = AstroHomeopathyEngine.analyze(jaipurChart, referenceDate)
        val outlook = report.outlook

        assertEquals("2026-06-15", outlook.dateIso)
        assertEquals("2026-06-15", report.targetDateIso)
        assertFalse(outlook.isUnknownTime)
        assertNotNull(outlook.activePeriodSummary)
        assertNotNull(outlook.activePratyantarLine)
        assertEquals(6, outlook.activeTransits.size)
        assertTrue(outlook.likelyComplaints.isNotEmpty())
        assertTrue(outlook.headline.en.isNotBlank() && outlook.headline.hi.isNotBlank())
        assertNotNull(outlook.todayUpaay)

        outlook.likelyComplaints.forEach { complaint ->
            assertTrue(complaint.whySteps.isNotEmpty())
            assertTrue(complaint.whySteps.all { it.en.isNotBlank() && it.hi.isNotBlank() })
            assertTrue(complaint.suggestedRemedies.isNotEmpty())
        }
        report.remedies.forEach { rem ->
            assertTrue(rem.simpleSummary.en.isNotBlank() && rem.simpleSummary.hi.isNotBlank())
            assertTrue(rem.reasonPoints.isNotEmpty())
            assertTrue(rem.howItHelps.en.isNotBlank() && rem.howItHelps.hi.isNotBlank())
        }
    }

    @Test
    fun outlookHandlesUnknownBirthTimeWithoutNoonSubstitution() {
        val report = AstroHomeopathyEngine.analyze(unknownTimeChart, referenceDate)
        val outlook = report.outlook

        assertTrue(outlook.isUnknownTime)
        assertNull(outlook.activePeriodSummary)
        assertNull(outlook.activePratyantarLine)
        assertTrue(outlook.activeTransits.all { it.bhavFromLagna == null })
        assertTrue(outlook.likelyComplaints.isNotEmpty())
        assertNotNull(outlook.todayUpaay)
    }

    @Test
    fun reportCacheReturnsSameInstanceForSameChartAndDate() {
        val first = AstroHomeopathyEngine.analyze(jaipurChart, referenceDate)
        val cached = AstroHomeopathyEngine.getCached(jaipurChart, referenceDate)
        assertSame(first, cached)

        val second = AstroHomeopathyEngine.analyze(jaipurChart, referenceDate)
        assertSame(first, second)

        val laterDate = referenceDate.plusMonths(6)
        val later = AstroHomeopathyEngine.analyze(jaipurChart, laterDate)
        assertNotSame(first, later)
        assertEquals(laterDate.toString(), later.outlook.dateIso)
    }
}
