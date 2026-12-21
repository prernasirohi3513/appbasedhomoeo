package com.example.astrology

import androidx.compose.runtime.Immutable
import com.example.astrology.AstroHomeopathyCatalog.bhav
import com.example.astrology.AstroHomeopathyCatalog.dignity
import com.example.astrology.AstroHomeopathyCatalog.grah
import com.example.astrology.AstroHomeopathyCatalog.rashiTheme
import com.example.astrology.AstroVisitOutlookEngine.formatPrettyIso
import com.example.astrology.AstroVisitOutlookEngine.grahFriendlyEn
import com.example.astrology.AstroVisitOutlookEngine.grahFriendlyHi
import com.example.astrology.AstroVisitOutlookEngine.plainBhavEn
import com.example.astrology.AstroVisitOutlookEngine.plainBhavHi
import com.example.domain.model.ChartVersion
import com.example.domain.model.ComputedChart
import com.example.domain.model.GrahPosition
import com.example.domain.model.TimeAccuracy
import java.time.LocalDate
import java.time.Period
import java.util.Locale

@Immutable
data class ChartTrigger(
    val tag: String,
    val detail: BiText
)

@Immutable
data class CorrelatedRemedy(
    val profile: HomeoRemedyProfile,
    val relevanceScore: Int,
    val triggers: List<ChartTrigger>,
    val primaryFocusAreas: BiText,
    val simpleSummary: BiText,
    val reasonPoints: List<BiText>,
    val howItHelps: BiText,
    val chartReason: BiText
)

enum class FocusLevel(val en: String, val hi: String) {
    HIGHER("Higher chance to watch", "अधिक ध्यान देने योग्य"),
    MODERATE("Moderate focus", "मध्यम ध्यान"),
    GENERAL("Mild / general balance", "सामान्य / हल्का")
}

enum class PeriodPhase(val en: String, val hi: String) {
    PAST("Past", "बीता हुआ"),
    CURRENT("Current Age", "वर्तमान आयु"),
    UPCOMING("Upcoming", "आगामी")
}

@Immutable
data class PeriodRemedySuggestion(
    val remedy: HomeoRemedyProfile,
    val reason: BiText
)

@Immutable
data class SubPeriodGuidance(
    val mahadashaLordId: String,
    val antardashaLordId: String,
    val startDate: String,
    val endDate: String,
    val ageRange: BiText,
    val phase: PeriodPhase,
    val endedBeforeBirth: Boolean,
    val focusLevel: FocusLevel,
    val chartRole: BiText,
    val healthThemes: BiText,
    val remedies: List<PeriodRemedySuggestion>,
    val upaayHint: BiText
)

@Immutable
data class AgePeriodGuidance(
    val lordId: String,
    val years: Int,
    val startDate: String,
    val endDate: String,
    val ageRange: BiText,
    val phase: PeriodPhase,
    val focusLevel: FocusLevel,
    val lordChartRole: BiText,
    val healthThemes: BiText,
    val bodySystems: BiText,
    val remedies: List<PeriodRemedySuggestion>,
    val upaayPractice: BiText,
    val upaayWhyForAge: BiText,
    val subPeriods: List<SubPeriodGuidance>
)

@Immutable
data class SuggestedUpaay(
    val id: String,
    val grahId: String,
    val title: BiText,
    val triggerLabel: BiText,
    val dayAndSymbol: BiText,
    val practice: BiText,
    val whyItHelps: BiText,
    val agePeriodContext: BiText?
)

@Immutable
data class AstroHomeopathyReport(
    val chartVersionNumber: Int,
    val isUnknownTime: Boolean,
    val timeAccuracy: TimeAccuracy,
    val dateOfBirth: String,
    val targetDateIso: String,
    val currentAgeLabel: BiText?,
    val currentDashaSummary: BiText?,
    val possibleNakshatras: List<Int>,
    val outlook: VisitDateOutlook,
    val remedies: List<CorrelatedRemedy>,
    val agePeriods: List<AgePeriodGuidance>,
    val lifetimeUpaays: List<SuggestedUpaay>,
    val ageUpaays: List<SuggestedUpaay>
)

/**
 * Deterministic engine that derives traditional astro-homeopathy study correlations,
 * age/date-wise Vimshottari health-sensitivity themes, and safe cultural/spiritual upaay
 * strictly from a computed [ChartVersion].
 *
 * Never reads clinical notes/symptoms, never substitutes noon when birth time is UNKNOWN,
 * never outputs potency/dose, and never claims medical diagnosis or guaranteed outcomes.
 */
object AstroHomeopathyEngine {

    private data class ScoredReason(
        val weight: Int,
        val trigger: ChartTrigger,
        val reasonEn: String,
        val reasonHi: String,
        val focusEn: String,
        val focusHi: String
    )

    private val cacheLock = Any()
    private val reportCache = object : LinkedHashMap<String, AstroHomeopathyReport>(20, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AstroHomeopathyReport>?): Boolean = size > 16
    }

    private fun cacheKey(chart: ChartVersion, today: LocalDate): String =
        "${chart.id}|${chart.versionNumber}|${chart.createdAtMillis}|${chart.settings}|$today"

    /** Returns an already-computed report immediately if cached, avoiding any UI flicker on tab switches. */
    fun getCached(chart: ChartVersion, today: LocalDate = LocalDate.now()): AstroHomeopathyReport? =
        synchronized(cacheLock) { reportCache[cacheKey(chart, today)] }

    fun analyze(
        chart: ChartVersion,
        today: LocalDate = LocalDate.now()
    ): AstroHomeopathyReport {
        val key = cacheKey(chart, today)
        synchronized(cacheLock) { reportCache[key] }?.let { return it }

        val computedReport = analyzeUncached(chart, today)
        synchronized(cacheLock) { reportCache[key] = computedReport }
        return computedReport
    }

    private fun analyzeUncached(
        chart: ChartVersion,
        today: LocalDate
    ): AstroHomeopathyReport {
        val c = chart.computed
        val dob = runCatching { VedicAstrologyEngine.parseDate(chart.birthDetails.dateOfBirth) }.getOrNull()
        val currentAgeLabel = dob?.let { formatSingleAge(it, today) }
        val outlook = AstroVisitOutlookEngine.analyze(chart, today)

        if (c.timeAccuracy == TimeAccuracy.UNKNOWN || c.lagna == null) {
            return analyzeUnknownTime(chart, c, today, currentAgeLabel, outlook)
        }

        val todayStr = today.toString()
        val activeDasha = VedicAstrologyEngine.findActiveDasha(c.dasha, today)
        val activeMdLord = activeDasha?.first?.lordId
        val activeAdLord = activeDasha?.second?.lordId
        val currentDashaSummary = activeDasha?.let { (md, ad) ->
            val mdG = VedicConstants.grah(md.lordId)
            val adG = ad?.let { VedicConstants.grah(it.lordId) }
            BiText(
                en = if (adG != null) "${mdG.sanskrit} MD → ${adG.sanskrit} AD (till ${formatPrettyIso(ad.endDate)})"
                else "${mdG.sanskrit} MD (till ${formatPrettyIso(md.endDate)})",
                hi = if (adG != null) "${mdG.hindi} महादशा → ${adG.hindi} अंतर्दशा (${formatPrettyIso(ad.endDate)} तक)"
                else "${mdG.hindi} महादशा (${formatPrettyIso(md.endDate)} तक)"
            )
        }

        val grahById = c.grahas.associateBy { it.id }
        val ruledBhavs = buildMap<String, MutableList<Int>> {
            c.bhavs.forEach { b -> getOrPut(b.lordId) { mutableListOf() }.add(b.bhavNumber) }
        }

        // 1. Score and explain chart-correlated remedies
        val acc = mutableMapOf<String, MutableList<ScoredReason>>()
        fun addGrahWeight(
            grahId: String,
            primaryW: Int,
            secondaryW: Int,
            tag: String,
            detailEn: String,
            detailHi: String,
            reasonEn: String,
            reasonHi: String,
            extraFocusEn: String? = null,
            extraFocusHi: String? = null
        ) {
            val profile = grah(grahId) ?: return
            val fEn = extraFocusEn ?: profile.organsAndSystems.en
            val fHi = extraFocusHi ?: profile.organsAndSystems.hi
            val trigger = ChartTrigger(tag, BiText(detailEn, detailHi))
            profile.primaryRemedyIds.forEach { rId ->
                acc.getOrPut(rId) { mutableListOf() }.add(ScoredReason(primaryW, trigger, reasonEn, reasonHi, fEn, fHi))
            }
            if (secondaryW > 0) {
                profile.secondaryRemedyIds.forEach { rId ->
                    acc.getOrPut(rId) { mutableListOf() }.add(ScoredReason(secondaryW, trigger, reasonEn, reasonHi, fEn, fHi))
                }
            }
        }

        // Lagna & Lagna lord (overall constitution)
        val lagnaRashi = VedicConstants.rashi(c.lagna.rashiIndex)
        val lagnesh = VedicConstants.grah(lagnaRashi.lordId)
        val lagnaTheme = rashiTheme(c.lagna.rashiIndex)
        addGrahWeight(
            grahId = lagnesh.id,
            primaryW = 30,
            secondaryW = 14,
            tag = "LAGNA",
            detailEn = "Lagna ${lagnaRashi.sanskrit} (Lord ${lagnesh.sanskrit})",
            detailHi = "लग्न ${lagnaRashi.hindi} (स्वामी ${lagnesh.hindi})",
            reasonEn = "Rising sign (Lagna): Your chart starts in ${lagnaRashi.sanskrit} (${lagnaRashi.english}), ruled by ${grahFriendlyEn(lagnesh.id)}. This sets your basic body nature — ${lagnaTheme.en.replaceFirstChar { it.lowercase(Locale.US) }}.",
            reasonHi = "लग्न (Rising sign): आपकी कुंडली ${lagnaRashi.hindi} लग्न की है, जिसके स्वामी ${lagnesh.hindi} हैं। यही आपके शरीर की मूल प्रकृति तय करते हैं — ${lagnaTheme.hi}।",
            extraFocusEn = bhav(1)?.anatomicalArea?.en,
            extraFocusHi = bhav(1)?.anatomicalArea?.hi
        )

        // Chandra (mind, fluids, Janma Rashi & Nakshatra)
        grahById[VedicConstants.CHANDRA]?.let { moon ->
            val mr = VedicConstants.rashi(moon.rashiIndex)
            val mn = VedicConstants.nakshatra(moon.nakshatraIndex)
            val moonRole = describePlacement(moon, ruledBhavs[moon.id].orEmpty())
            addGrahWeight(
                grahId = VedicConstants.CHANDRA,
                primaryW = 24,
                secondaryW = 10,
                tag = "CHANDRA",
                detailEn = "Chandra in ${mr.sanskrit} · ${mn.nameEn} P${moon.pada}",
                detailHi = "चन्द्र ${mr.hindi} में · ${mn.nameHi} पाद ${moon.pada}",
                reasonEn = "Moon sign (Chandra): ${moonRole.en}. In simple terms, the Moon guides mind, mood, sleep quality, and body fluids.",
                reasonHi = "चन्द्र राशि: ${moonRole.hi}। सरल शब्दों में, चन्द्र मन, भावना, नींद और शरीर में जल संतुलन का संकेत देता है।"
            )
            if (mr.lordId != VedicConstants.CHANDRA) {
                val rLord = VedicConstants.grah(mr.lordId)
                addGrahWeight(
                    grahId = rLord.id,
                    primaryW = 12,
                    secondaryW = 0,
                    tag = "RASHI LORD",
                    detailEn = "Moon sign lord ${grahFriendlyEn(rLord.id)}",
                    detailHi = "जन्म राशि स्वामी ${rLord.hindi}",
                    reasonEn = "Moon sign lord: Your Moon sign (${mr.sanskrit}) is ruled by ${grahFriendlyEn(rLord.id)}, shaping everyday stress and emotional comfort.",
                    reasonHi = "राशि स्वामी: आपकी जन्म राशि (${mr.hindi}) के स्वामी ${rLord.hindi} हैं, जो मानसिक स्वभाव और तनाव प्रतिक्रिया को प्रभावित करते हैं।"
                )
            }
        }

        // Surya (core vitality)
        grahById[VedicConstants.SURYA]?.let { sun ->
            val sr = VedicConstants.rashi(sun.rashiIndex)
            val houseEn = sun.bhav?.let { plainBhavEn(it) } ?: "your chart"
            val houseHi = sun.bhav?.let { plainBhavHi(it) } ?: "कुंडली"
            addGrahWeight(
                grahId = VedicConstants.SURYA,
                primaryW = 16,
                secondaryW = 6,
                tag = "SURYA",
                detailEn = "Surya in ${sr.sanskrit} · Bhav ${sun.bhav ?: "?"}",
                detailHi = "सूर्य ${sr.hindi} में · भाव ${sun.bhav ?: "?"}",
                reasonEn = "Sun (Surya): Placed in ${sr.sanskrit} in the $houseEn. The Sun shows overall energy, stamina, and body heat.",
                reasonHi = "सूर्य: ${sr.hindi} राशि में आपके $houseHi में हैं। सूर्य शरीर की ऊर्जा, ताक़त और गर्मी को दर्शाता है।"
            )
        }

        // Active Mahadasha & Antardasha lords
        activeMdLord?.let { mdId ->
            val g = VedicConstants.grah(mdId)
            val role = grahById[mdId]?.let { describePlacement(it, ruledBhavs[mdId].orEmpty()) }
                ?: BiText(grahFriendlyEn(mdId), g.hindi)
            addGrahWeight(
                grahId = mdId,
                primaryW = 28,
                secondaryW = 12,
                tag = "ACTIVE MD",
                detailEn = "Running ${grahFriendlyEn(mdId)} main period",
                detailHi = "वर्तमान ${g.hindi} महादशा",
                reasonEn = "Current main period (Mahadasha): You are currently in ${grahFriendlyEn(mdId)} Mahadasha (${role.en}), so complaints linked to this planet are more noticeable right now.",
                reasonHi = "वर्तमान मुख्य अवधि (महादशा): अभी ${g.hindi} महादशा चल रही है (${role.hi}), इसलिए इस ग्रह से जुड़ी संवेदनशीलता अधिक दिख सकती है।"
            )
        }
        if (activeAdLord != null && activeAdLord != activeMdLord) {
            val g = VedicConstants.grah(activeAdLord)
            val role = grahById[activeAdLord]?.let { describePlacement(it, ruledBhavs[activeAdLord].orEmpty()) }
                ?: BiText(grahFriendlyEn(activeAdLord), g.hindi)
            addGrahWeight(
                grahId = activeAdLord,
                primaryW = 20,
                secondaryW = 8,
                tag = "ACTIVE AD",
                detailEn = "Running ${grahFriendlyEn(activeAdLord)} sub-period",
                detailHi = "वर्तमान ${g.hindi} अंतर्दशा",
                reasonEn = "Current sub-period (Antardasha): ${grahFriendlyEn(activeAdLord)} is the active sub-period right now (${role.en}), which closely triggers day-to-day health patterns.",
                reasonHi = "वर्तमान उप-अवधि (अंतर्दशा): अभी ${g.hindi} की अंतर्दशा चल रही है (${role.hi}), जो रोज़मर्रा के लक्षणों को सक्रिय करती है।"
            )
        }

        // Dusthana (6, 8, 12) lords & occupants
        listOf(6 to 22, 8 to 18, 12 to 15).forEach { (bNum, w) ->
            val bInfo = c.bhavs.firstOrNull { it.bhavNumber == bNum } ?: return@forEach
            val bTheme = bhav(bNum) ?: return@forEach
            val lord = VedicConstants.grah(bInfo.lordId)
            addGrahWeight(
                grahId = lord.id,
                primaryW = w,
                secondaryW = w / 2,
                tag = "BHAV $bNum LORD",
                detailEn = "Lord of Bhav $bNum: ${lord.sanskrit}",
                detailHi = "भाव $bNum स्वामी: ${lord.hindi}",
                reasonEn = "Health house rule: ${grahFriendlyEn(lord.id)} rules your ${plainBhavEn(bNum)}. Planets ruling this house are always checked first for recurring health issues.",
                reasonHi = "स्वास्थ्य भाव संबंध: ${lord.hindi} आपके ${plainBhavHi(bNum)} के स्वामी हैं, इसलिए बार-बार होने वाली तकलीफों में इन्हें प्रमुखता से देखा जाता है।",
                extraFocusEn = bTheme.anatomicalArea.en,
                extraFocusHi = bTheme.anatomicalArea.hi
            )
            bInfo.occupantIds.forEach { occId ->
                val occ = VedicConstants.grah(occId)
                addGrahWeight(
                    grahId = occId,
                    primaryW = w,
                    secondaryW = w / 2,
                    tag = "IN BHAV $bNum",
                    detailEn = "${occ.sanskrit} in Bhav $bNum",
                    detailHi = "${occ.hindi} भाव $bNum में",
                    reasonEn = "Planet in sensitive house: ${grahFriendlyEn(occId)} sits directly inside your ${plainBhavEn(bNum)}, linking ${grah(occId)?.organsAndSystems?.en?.lowercase(Locale.US)} with that area.",
                    reasonHi = "संवेदनशील भाव में ग्रह: ${occ.hindi} सीधे आपके ${plainBhavHi(bNum)} में बैठे हैं, जिससे ${bTheme.anatomicalArea.hi} पर ध्यान देना उपयोगी है।",
                    extraFocusEn = bTheme.anatomicalArea.en,
                    extraFocusHi = bTheme.anatomicalArea.hi
                )
            }
        }

        // Debilitated or retrograde grahas
        c.grahas.forEach { gp ->
            val dig = dignity(gp.id, gp.rashiIndex)
            val gm = VedicConstants.grah(gp.id)
            val rm = VedicConstants.rashi(gp.rashiIndex)
            if (dig == PlanetaryDignity.DEBILITATED) {
                addGrahWeight(
                    grahId = gp.id,
                    primaryW = 18,
                    secondaryW = 8,
                    tag = "NEECHA",
                    detailEn = "${gm.sanskrit} weak in ${rm.sanskrit}",
                    detailHi = "${gm.hindi} ${rm.hindi} में नीच",
                    reasonEn = "Weak planet placement (Neecha): ${grahFriendlyEn(gp.id)} is weak in ${rm.sanskrit}, so the body areas it represents (${grah(gp.id)?.organsAndSystems?.en?.lowercase(Locale.US)}) tend to need extra care.",
                    reasonHi = "कमज़ोर (नीच) ग्रह: ${gm.hindi} ${rm.hindi} राशि में नीच हैं, इसलिए उनसे जुड़े अंगों (${grah(gp.id)?.organsAndSystems?.hi}) पर अतिरिक्त देखभाल उपयोगी है।"
                )
            }
            if (gp.isRetrograde && gp.id != VedicConstants.RAHU && gp.id != VedicConstants.KETU) {
                addGrahWeight(
                    grahId = gp.id,
                    primaryW = 10,
                    secondaryW = 0,
                    tag = "VAKRI",
                    detailEn = "${gm.sanskrit} retrograde · Bhav ${gp.bhav ?: "?"}",
                    detailHi = "${gm.hindi} वक्री · भाव ${gp.bhav ?: "?"}",
                    reasonEn = "Retrograde planet (Vakri): ${grahFriendlyEn(gp.id)} appears moving backward in the chart — in Jyotish this often points to issues that return off and on or clear slowly.",
                    reasonHi = "वक्री ग्रह: ${gm.hindi} कुंडली में वक्री हैं — ज्योतिष में यह रुक-रुक कर आने वाली या धीरे ठीक होने वाली प्रवृत्ति का संकेत माना जाता है।"
                )
            }
        }

        // Rashi affinity bonus for Lagna & Chandra
        AstroHomeopathyCatalog.REMEDIES.values.forEach { rem ->
            if (c.lagna.rashiIndex in rem.relatedRashis && acc.containsKey(rem.id)) {
                acc.getValue(rem.id).add(
                    ScoredReason(
                        8,
                        ChartTrigger("RASHI", BiText("Lagna ${lagnaRashi.sanskrit}", "लग्न ${lagnaRashi.hindi}")),
                        "Matches your rising sign: Fits the overall natural temperament of ${lagnaRashi.sanskrit} (${lagnaRashi.english}) Lagna.",
                        "लग्न से मेल: यह ${lagnaRashi.hindi} लग्न की स्वाभाविक प्रकृति से मेल खाती है।",
                        lagnaTheme.en,
                        lagnaTheme.hi
                    )
                )
            }
        }

        val remedies = acc.entries.mapNotNull { (remedyId, reasons) ->
            val profile = AstroHomeopathyCatalog.REMEDIES[remedyId] ?: return@mapNotNull null
            val sorted = reasons.sortedByDescending { it.weight }
            val topTriggers = sorted.map { it.trigger }.distinctBy { it.tag + it.detail.en }.take(4)
            val distinctReasonsEn = sorted.map { it.reasonEn }.distinct().take(3)
            val distinctReasonsHi = sorted.map { it.reasonHi }.distinct().take(3)
            val points = distinctReasonsEn.indices.map { i ->
                BiText(distinctReasonsEn[i], distinctReasonsHi.getOrElse(i) { distinctReasonsEn[i] })
            }
            val focusEn = sorted.map { it.focusEn }.distinct().take(2).joinToString(" · ")
            val focusHi = sorted.map { it.focusHi }.distinct().take(2).joinToString(" · ")
            val simpleSummary = BiText(
                "Strong match for this Kundli (linked via ${topTriggers.take(2).joinToString(" and ") { it.detail.en }}).",
                "इस कुंडली से अच्छा मेल (${topTriggers.take(2).joinToString(" और ") { it.detail.hi }})।"
            )
            val howItHelps = BiText(
                "In homeopathy study, ${profile.name} is chosen for ${profile.affinitySummary.en.replaceFirstChar { it.lowercase(Locale.US) }} — which aligns directly with those chart points.",
                "होम्योपैथी अध्ययन में ${profile.name} को ${profile.affinitySummary.hi} के लिए देखा जाता है — जो इन कुंडली संकेतों से सीधे मेल खाता है।"
            )
            val combinedEn = "${simpleSummary.en} ${distinctReasonsEn.joinToString(" ")} ${howItHelps.en}"
            val combinedHi = "${simpleSummary.hi} ${distinctReasonsHi.joinToString(" ")} ${howItHelps.hi}"
            CorrelatedRemedy(
                profile = profile,
                relevanceScore = sorted.sumOf { it.weight },
                triggers = topTriggers,
                primaryFocusAreas = BiText(focusEn, focusHi),
                simpleSummary = simpleSummary,
                reasonPoints = points,
                howItHelps = howItHelps,
                chartReason = BiText(combinedEn, combinedHi)
            )
        }.sortedByDescending { it.relevanceScore }.take(12)

        // 2. Date-wise & age-period-wise Vimshottari Mahadasha + Antardasha timeline
        val agePeriods = c.dasha?.mahadashas.orEmpty().map { md ->
            val mdProfile = grah(md.lordId)
            val mdGrah = VedicConstants.grah(md.lordId)
            val mdPos = grahById[md.lordId]
            val mdRuled = ruledBhavs[md.lordId].orEmpty()
            val mdRole = if (mdPos != null) describePlacement(mdPos, mdRuled) else BiText(mdGrah.sanskrit, mdGrah.hindi)
            val mdFocus = computeFocusLevel(mdPos, mdRuled)
            val mdPhase = classifyPhase(todayStr, md.startDate, md.endDate)
            val mdAgeRange = formatAgeRange(dob, md.startDate, md.endDate)
            val mdBhavThemes = buildHouseSensitivityText(mdPos?.bhav, mdRuled)
            val mdHealthEn = listOfNotNull(
                mdProfile?.healthSensitivityThemes?.en,
                mdBhavThemes.en.takeIf(String::isNotBlank)
            ).joinToString(". ")
            val mdHealthHi = listOfNotNull(
                mdProfile?.healthSensitivityThemes?.hi,
                mdBhavThemes.hi.takeIf(String::isNotBlank)
            ).joinToString("। ")

            val mdRemedies = pickRemediesForPeriod(
                primaryLordId = md.lordId,
                secondaryLordId = null,
                contextEn = "${mdGrah.sanskrit} Mahadasha (${mdRole.en})",
                contextHi = "${mdGrah.hindi} महादशा (${mdRole.hi})",
                limit = 3
            )

            val subPeriods = md.antardashas.map { ad ->
                val adGrah = VedicConstants.grah(ad.lordId)
                val adProfile = grah(ad.lordId)
                val adPos = grahById[ad.lordId]
                val adRuled = ruledBhavs[ad.lordId].orEmpty()
                val adRole = if (adPos != null) describePlacement(adPos, adRuled) else BiText(adGrah.sanskrit, adGrah.hindi)
                val adFocus = maxOf(mdFocus, computeFocusLevel(adPos, adRuled), compareBy { focusRank(it) })
                val adPhase = if (ad.endedBeforeBirth) PeriodPhase.PAST else classifyPhase(todayStr, ad.startDate, ad.endDate)
                val adBhavThemes = buildHouseSensitivityText(adPos?.bhav, adRuled)
                val subHealthEn = listOfNotNull(
                    adProfile?.healthSensitivityThemes?.en,
                    adBhavThemes.en.takeIf(String::isNotBlank)
                ).joinToString(". ")
                val subHealthHi = listOfNotNull(
                    adProfile?.healthSensitivityThemes?.hi,
                    adBhavThemes.hi.takeIf(String::isNotBlank)
                ).joinToString("। ")
                SubPeriodGuidance(
                    mahadashaLordId = md.lordId,
                    antardashaLordId = ad.lordId,
                    startDate = ad.startDate,
                    endDate = ad.endDate,
                    ageRange = if (ad.endedBeforeBirth) BiText("Pre-birth", "जन्म-पूर्व") else formatAgeRange(dob, ad.startDate, ad.endDate),
                    phase = adPhase,
                    endedBeforeBirth = ad.endedBeforeBirth,
                    focusLevel = adFocus,
                    chartRole = adRole,
                    healthThemes = BiText(subHealthEn, subHealthHi),
                    remedies = pickRemediesForPeriod(
                        primaryLordId = ad.lordId,
                        secondaryLordId = md.lordId.takeIf { it != ad.lordId },
                        contextEn = "${mdGrah.sanskrit} MD / ${adGrah.sanskrit} AD (${adRole.en})",
                        contextHi = "${mdGrah.hindi} महादशा / ${adGrah.hindi} अंतर्दशा (${adRole.hi})",
                        limit = 2
                    ),
                    upaayHint = adProfile?.upaayPractice ?: BiText("", "")
                )
            }

            AgePeriodGuidance(
                lordId = md.lordId,
                years = md.years,
                startDate = md.startDate,
                endDate = md.endDate,
                ageRange = mdAgeRange,
                phase = mdPhase,
                focusLevel = mdFocus,
                lordChartRole = mdRole,
                healthThemes = BiText(mdHealthEn, mdHealthHi),
                bodySystems = mdProfile?.organsAndSystems ?: BiText("", ""),
                remedies = mdRemedies,
                upaayPractice = mdProfile?.upaayPractice ?: BiText("", ""),
                upaayWhyForAge = BiText(
                    en = "${mdProfile?.upaayAgePeriodBenefit?.en.orEmpty()} In your chart, ${mdRole.en}.",
                    hi = "${mdProfile?.upaayAgePeriodBenefit?.hi.orEmpty()} आपकी कुंडली में ${mdRole.hi}।"
                ),
                subPeriods = subPeriods
            )
        }

        // 3. Automated Kundli-based Upaay (lifetime + age-period)
        val seenLifetime = mutableSetOf<String>()
        val lifetimeUpaays = mutableListOf<SuggestedUpaay>()
        fun addLifetimeUpaay(grahId: String, triggerEn: String, triggerHi: String, extraEn: String, extraHi: String) {
            if (!seenLifetime.add(grahId)) return
            val p = grah(grahId) ?: return
            val gm = VedicConstants.grah(grahId)
            lifetimeUpaays += SuggestedUpaay(
                id = "life_$grahId",
                grahId = grahId,
                title = BiText("${gm.sanskrit} (${gm.english}) Harmony Upaay", "${gm.hindi} संतुलन उपाय"),
                triggerLabel = BiText(triggerEn, triggerHi),
                dayAndSymbol = p.upaayDayAndSymbol,
                practice = p.upaayPractice,
                whyItHelps = BiText("${p.upaayRationale.en} $extraEn".trim(), "${p.upaayRationale.hi} $extraHi".trim()),
                agePeriodContext = BiText("General lifelong support", "सामान्य आजीवन सहयोग")
            )
        }

        addLifetimeUpaay(
            lagnesh.id,
            "Lagna lord · ${lagnaRashi.sanskrit}",
            "लग्न स्वामी · ${lagnaRashi.hindi}",
            "Supporting the Lagna lord traditionally anchors overall steadiness across all life stages.",
            "लग्न स्वामी का संतुलन सभी आयु चरणों में सामान्य स्थिरता के लिए पारंपरिक रूप से उपयोगी माना जाता है।"
        )
        grahById[VedicConstants.CHANDRA]?.let { moon ->
            addLifetimeUpaay(
                VedicConstants.CHANDRA,
                "Janma Chandra · ${VedicConstants.rashi(moon.rashiIndex).sanskrit}",
                "जन्म चन्द्र · ${VedicConstants.rashi(moon.rashiIndex).hindi}",
                "Supports calm emotional tone and restful sleep rhythm throughout life.",
                "जीवन भर शांत भावनात्मक संतुलन और नियमित नींद के लिए सहायक माना जाता है।"
            )
        }
        // Highlight debilitated or Bhav 6/8/12 planets
        c.grahas.filter { gp ->
            dignity(gp.id, gp.rashiIndex) == PlanetaryDignity.DEBILITATED || gp.bhav in setOf(6, 8, 12)
        }.forEach { gp ->
            val gm = VedicConstants.grah(gp.id)
            val role = describePlacement(gp, ruledBhavs[gp.id].orEmpty())
            val isDeb = dignity(gp.id, gp.rashiIndex) == PlanetaryDignity.DEBILITATED
            addLifetimeUpaay(
                gp.id,
                if (isDeb) "${gm.sanskrit} debilitated (Neecha)" else "${gm.sanskrit} in Bhav ${gp.bhav}",
                if (isDeb) "${gm.hindi} नीच स्थिति" else "${gm.hindi} भाव ${gp.bhav} में",
                "In your chart, ${role.en}, so gentle traditional balancing practices are especially noted here.",
                "आपकी कुंडली में ${role.hi}, इसलिए इस ग्रह से जुड़े सहज पारंपरिक अभ्यास विशेष रूप से उपयोगी माने जाते हैं।"
            )
        }

        val ageUpaays = agePeriods.mapNotNull { ap ->
            val p = grah(ap.lordId) ?: return@mapNotNull null
            val gm = VedicConstants.grah(ap.lordId)
            SuggestedUpaay(
                id = "md_${ap.lordId}_${ap.startDate}",
                grahId = ap.lordId,
                title = BiText("${gm.sanskrit} Mahadasha Upaay", "${gm.hindi} महादशा उपाय"),
                triggerLabel = BiText("${ap.ageRange.en} · ${ap.phase.en}", "${ap.ageRange.hi} · ${ap.phase.hi}"),
                dayAndSymbol = p.upaayDayAndSymbol,
                practice = p.upaayPractice,
                whyItHelps = ap.upaayWhyForAge,
                agePeriodContext = BiText("${ap.startDate} → ${ap.endDate} (${ap.years}y)", "${ap.startDate} → ${ap.endDate} (${ap.years} वर्ष)")
            )
        }

        return AstroHomeopathyReport(
            chartVersionNumber = chart.versionNumber,
            isUnknownTime = false,
            timeAccuracy = c.timeAccuracy,
            dateOfBirth = chart.birthDetails.dateOfBirth,
            targetDateIso = today.toString(),
            currentAgeLabel = currentAgeLabel,
            currentDashaSummary = currentDashaSummary,
            possibleNakshatras = emptyList(),
            outlook = outlook,
            remedies = remedies,
            agePeriods = agePeriods,
            lifetimeUpaays = lifetimeUpaays,
            ageUpaays = ageUpaays
        )
    }

    private fun analyzeUnknownTime(
        chart: ChartVersion,
        c: ComputedChart,
        today: LocalDate,
        currentAgeLabel: BiText?,
        outlook: VisitDateOutlook
    ): AstroHomeopathyReport {
        // Strictly date-invariant grahas only — never substitutes noon.
        val acc = mutableMapOf<String, MutableList<ScoredReason>>()
        val lifetimeUpaays = mutableListOf<SuggestedUpaay>()

        c.unknownTimeRanges.forEach { range ->
            val gm = VedicConstants.grah(range.id)
            val r1 = VedicConstants.rashi(range.startRashiIndex)
            val profile = grah(range.id) ?: return@forEach
            val baseW = when (range.id) {
                VedicConstants.CHANDRA -> 22
                VedicConstants.SURYA -> 20
                else -> 10
            }
            val dig = if (!range.rashiChangesDuringDay) dignity(range.id, range.startRashiIndex) else PlanetaryDignity.NEUTRAL
            val w = baseW + if (dig == PlanetaryDignity.DEBILITATED) 14 else 0
            val labelEn = if (range.rashiChangesDuringDay) "${gm.sanskrit} (sign changes on birth date)" else "${gm.sanskrit} in ${r1.sanskrit} (all day)"
            val labelHi = if (range.rashiChangesDuringDay) "${gm.hindi} (जन्म तिथि पर राशि परिवर्तन)" else "${gm.hindi} ${r1.hindi} में (पूरा दिन)"
            val trigger = ChartTrigger("DATE SPAN", BiText(labelEn, labelHi))
            val reasonEn = "${grahFriendlyEn(range.id)} on birth date: $labelEn — linked with ${profile.organsAndSystems.en.lowercase(Locale.US)}."
            val reasonHi = "जन्म तिथि पर ${gm.hindi}: $labelHi — ${profile.organsAndSystems.hi} से संबंधित।"
            profile.primaryRemedyIds.take(2).forEach { rId ->
                acc.getOrPut(rId) { mutableListOf() }.add(
                    ScoredReason(w, trigger, reasonEn, reasonHi, profile.organsAndSystems.en, profile.organsAndSystems.hi)
                )
            }
            if (range.id == VedicConstants.SURYA || range.id == VedicConstants.CHANDRA || dig == PlanetaryDignity.DEBILITATED) {
                lifetimeUpaays += SuggestedUpaay(
                    id = "life_unk_${range.id}",
                    grahId = range.id,
                    title = BiText("${gm.sanskrit} (${gm.english}) Harmony Upaay", "${gm.hindi} संतुलन उपाय"),
                    triggerLabel = BiText(labelEn, labelHi),
                    dayAndSymbol = profile.upaayDayAndSymbol,
                    practice = profile.upaayPractice,
                    whyItHelps = profile.upaayRationale,
                    agePeriodContext = BiText("General (exact birth time needed for Dasha periods)", "सामान्य (दशा अवधि हेतु सटीक जन्म समय आवश्यक)")
                )
            }
        }

        val remedies = acc.entries.mapNotNull { (id, reasons) ->
            val profile = AstroHomeopathyCatalog.REMEDIES[id] ?: return@mapNotNull null
            val sorted = reasons.sortedByDescending { it.weight }
            val rEn = sorted.map { it.reasonEn }.distinct().take(2)
            val rHi = sorted.map { it.reasonHi }.distinct().take(2)
            val points = rEn.indices.map { i -> BiText(rEn[i], rHi.getOrElse(i) { rEn[i] }) }
            val simpleSummary = BiText(
                "Broad birth-date match (add birth time to refine with Lagna, houses, and Dasha).",
                "जन्म-तिथि पर आधारित सामान्य मेल (सटीक मिलान के लिए जन्म समय जोड़ें)।"
            )
            val howItHelps = BiText(
                "In homeopathy study, ${profile.name} is linked with ${profile.affinitySummary.en.replaceFirstChar { it.lowercase(Locale.US) }}.",
                "होम्योपैथी अध्ययन में ${profile.name} ${profile.affinitySummary.hi} से संबंधित माना जाता है।"
            )
            CorrelatedRemedy(
                profile = profile,
                relevanceScore = sorted.sumOf { it.weight },
                triggers = sorted.map { it.trigger }.distinctBy { it.detail.en }.take(3),
                primaryFocusAreas = BiText(sorted.first().focusEn, sorted.first().focusHi),
                simpleSummary = simpleSummary,
                reasonPoints = points,
                howItHelps = howItHelps,
                chartReason = BiText(
                    "${simpleSummary.en} ${rEn.joinToString(" ")} ${howItHelps.en}",
                    "${simpleSummary.hi} ${rHi.joinToString(" ")} ${howItHelps.hi}"
                )
            )
        }.sortedByDescending { it.relevanceScore }.take(8)

        return AstroHomeopathyReport(
            chartVersionNumber = chart.versionNumber,
            isUnknownTime = true,
            timeAccuracy = TimeAccuracy.UNKNOWN,
            dateOfBirth = chart.birthDetails.dateOfBirth,
            targetDateIso = today.toString(),
            currentAgeLabel = currentAgeLabel,
            currentDashaSummary = null,
            possibleNakshatras = c.unknownTimePossibleNakshatras,
            outlook = outlook,
            remedies = remedies,
            agePeriods = emptyList(),
            lifetimeUpaays = lifetimeUpaays.distinctBy { it.grahId },
            ageUpaays = emptyList()
        )
    }

    private fun pickRemediesForPeriod(
        primaryLordId: String,
        secondaryLordId: String?,
        contextEn: String,
        contextHi: String,
        limit: Int
    ): List<PeriodRemedySuggestion> {
        val ids = linkedSetOf<String>()
        grah(primaryLordId)?.primaryRemedyIds?.let { ids.addAll(it) }
        secondaryLordId?.let { sId -> grah(sId)?.primaryRemedyIds?.firstOrNull()?.let { ids.add(it) } }
        grah(primaryLordId)?.secondaryRemedyIds?.let { ids.addAll(it) }
        val pProf = grah(primaryLordId)
        return ids.take(limit).mapNotNull { id ->
            val rem = AstroHomeopathyCatalog.REMEDIES[id] ?: return@mapNotNull null
            PeriodRemedySuggestion(
                remedy = rem,
                reason = BiText(
                    en = "In $contextEn, care focuses on ${pProf?.organsAndSystems?.en?.lowercase(Locale.US)}. ${rem.name} fits because it is studied for ${rem.affinitySummary.en.replaceFirstChar { it.lowercase(Locale.US) }}.",
                    hi = "$contextHi में मुख्य ध्यान ${pProf?.organsAndSystems?.hi} पर रहता है। ${rem.name} उपयोगी माना जाता है क्योंकि यह ${rem.affinitySummary.hi} से जुड़ा है।"
                )
            )
        }
    }

    private fun describePlacement(gp: GrahPosition, ruledBhavs: List<Int>): BiText {
        val gm = VedicConstants.grah(gp.id)
        val rm = VedicConstants.rashi(gp.rashiIndex)
        val dig = dignity(gp.id, gp.rashiIndex)
        val digEn = when (dig) {
            PlanetaryDignity.DEBILITATED -> ", weak/Neecha"
            PlanetaryDignity.EXALTED -> ", strong/exalted"
            PlanetaryDignity.OWN_SIGN -> ", own sign"
            PlanetaryDignity.NEUTRAL -> ""
        }
        val digHi = if (dig != PlanetaryDignity.NEUTRAL) ", ${dig.hi}" else ""
        val retroEn = if (gp.isRetrograde && gp.id != VedicConstants.RAHU && gp.id != VedicConstants.KETU) ", retrograde" else ""
        val retroHi = if (gp.isRetrograde && gp.id != VedicConstants.RAHU && gp.id != VedicConstants.KETU) ", वक्री" else ""
        val rulesEn = if (ruledBhavs.isNotEmpty()) " and rules ${ruledBhavs.sorted().joinToString(" & ") { "house $it" }}" else ""
        val rulesHi = if (ruledBhavs.isNotEmpty()) " और भाव ${ruledBhavs.sorted().joinToString(" व ")} के स्वामी हैं" else ""
        val housePartEn = gp.bhav?.let { plainBhavEn(it) } ?: "unknown house"
        return BiText(
            en = "${grahFriendlyEn(gp.id)} sits in ${rm.sanskrit} in your $housePartEn$digEn$retroEn$rulesEn",
            hi = "${gm.hindi} ${rm.hindi} (${gp.bhav?.let { plainBhavHi(it) } ?: "अज्ञात भाव"}$digHi$retroHi) में स्थित हैं$rulesHi"
        )
    }

    private fun buildHouseSensitivityText(occupiedBhav: Int?, ruledBhavs: List<Int>): BiText {
        val all = buildList {
            occupiedBhav?.let { add(it) }
            addAll(ruledBhavs.sorted())
        }.distinct()
        val en = all.mapNotNull { b -> bhav(b)?.let { "Bhav $b (${it.anatomicalArea.en})" } }.joinToString(", ")
        val hi = all.mapNotNull { b -> bhav(b)?.let { "भाव $b (${it.anatomicalArea.hi})" } }.joinToString(", ")
        return BiText(
            en = if (en.isNotBlank()) "Activated house areas: $en" else "",
            hi = if (hi.isNotBlank()) "सक्रिय भाव क्षेत्र: $hi" else ""
        )
    }

    private fun computeFocusLevel(gp: GrahPosition?, ruledBhavs: List<Int>): FocusLevel {
        val dusthana = setOf(6, 8, 12)
        val hasDusthana = (gp?.bhav in dusthana) || ruledBhavs.any { it in dusthana }
        val isDeb = gp != null && dignity(gp.id, gp.rashiIndex) == PlanetaryDignity.DEBILITATED
        val isRetro = gp != null && gp.isRetrograde && gp.id != VedicConstants.RAHU && gp.id != VedicConstants.KETU
        return when {
            hasDusthana || isDeb -> FocusLevel.HIGHER
            isRetro || gp?.bhav in setOf(2, 7) || ruledBhavs.any { it in setOf(2, 7) } -> FocusLevel.MODERATE
            else -> FocusLevel.GENERAL
        }
    }

    private fun focusRank(level: FocusLevel): Int = when (level) {
        FocusLevel.GENERAL -> 0
        FocusLevel.MODERATE -> 1
        FocusLevel.HIGHER -> 2
    }

    private fun classifyPhase(todayIso: String, startIso: String, endIso: String): PeriodPhase = when {
        todayIso < startIso -> PeriodPhase.UPCOMING
        todayIso >= endIso -> PeriodPhase.PAST
        else -> PeriodPhase.CURRENT
    }

    internal fun formatAgeRange(dob: LocalDate?, startIso: String, endIso: String): BiText {
        if (dob == null) return BiText("$startIso – $endIso", "$startIso – $endIso")
        val s = runCatching { LocalDate.parse(startIso) }.getOrNull() ?: return BiText("", "")
        val e = runCatching { LocalDate.parse(endIso) }.getOrNull() ?: return BiText("", "")
        val a1 = ageShort(dob, s)
        val a2 = ageShort(dob, e)
        return BiText("Age ${a1.first} – ${a2.first}", "आयु ${a1.second} – ${a2.second}")
    }

    internal fun formatSingleAge(dob: LocalDate, date: LocalDate): BiText {
        val p = if (date.isBefore(dob)) Period.ZERO else Period.between(dob, date)
        return BiText("${p.years}y ${p.months}m", "${p.years} वर्ष ${p.months} माह")
    }

    private fun ageShort(dob: LocalDate, target: LocalDate): Pair<String, String> {
        if (target.isBefore(dob)) return "0y" to "0 वर्ष"
        val p = Period.between(dob, target)
        return if (p.months == 0) {
            "${p.years}y" to "${p.years} वर्ष"
        } else {
            "${p.years}y ${p.months}m" to "${p.years}व ${p.months}मा"
        }
    }
}
