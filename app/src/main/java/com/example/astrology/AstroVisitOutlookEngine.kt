package com.example.astrology

import androidx.compose.runtime.Immutable
import com.example.astrology.AstroHomeopathyCatalog.dignity
import com.example.astrology.AstroHomeopathyCatalog.grah
import com.example.astrology.VedicConstants.BUDH
import com.example.astrology.VedicConstants.CHANDRA
import com.example.astrology.VedicConstants.GURU
import com.example.astrology.VedicConstants.KETU
import com.example.astrology.VedicConstants.MANGAL
import com.example.astrology.VedicConstants.RAHU
import com.example.astrology.VedicConstants.SHANI
import com.example.astrology.VedicConstants.SHUKRA
import com.example.astrology.VedicConstants.SURYA
import com.example.domain.model.AntardashaPeriod
import com.example.domain.model.ChartVersion
import com.example.domain.model.GrahPosition
import com.example.domain.model.TimeAccuracy
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToLong

@Immutable
data class LikelyComplaint(
    val id: String,
    val title: BiText,
    val everydaySymptoms: BiText,
    val likelihood: FocusLevel,
    val score: Int,
    val whySteps: List<BiText>,
    val suggestedRemedies: List<PeriodRemedySuggestion>
)

@Immutable
data class TransitHighlight(
    val grahId: String,
    val transitRashiIndex: Int,
    val bhavFromLagna: Int?,
    val bhavFromMoon: Int?,
    val headline: BiText,
    val simpleMeaning: BiText,
    val isSensitive: Boolean
)

@Immutable
data class PratyantardashaSlice(
    val lordId: String,
    val startDate: String,
    val endDate: String
)

@Immutable
data class VisitDateOutlook(
    val dateIso: String,
    val datePretty: String,
    val isToday: Boolean,
    val isUnknownTime: Boolean,
    val ageOnDate: BiText?,
    val activePeriodSummary: BiText?,
    val activePratyantarLine: BiText?,
    val headline: BiText,
    val likelyComplaints: List<LikelyComplaint>,
    val activeTransits: List<TransitHighlight>,
    val todayUpaay: SuggestedUpaay?
)

/**
 * Computes a plain-language, date-specific Kundli health outlook ("what illness or complaint
 * the patient may most likely present with around this date") using:
 * 1. Active Vimshottari Mahadasha, Antardasha, and Pratyantardasha on [targetDate].
 * 2. Real sidereal planetary transits (Gochar) computed via [VedicAstrologyEngine] for [targetDate].
 * 3. Natal chart house placements, lordships, and dignity (exalted/debilitated/retrograde).
 *
 * Strictly a traditional Jyotish study & preparation guide — never a medical diagnosis,
 * guaranteed disease forecast, or prescription. Zero potency or dose is ever output.
 * When birth time is UNKNOWN, noon is NEVER substituted for birth time; only date-safe
 * transit and natal date-span themes are shown.
 */
object AstroVisitOutlookEngine {

    private val PRETTY_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val TRANSIT_GRAHAS = listOf(SHANI, RAHU, KETU, GURU, MANGAL, SURYA)

    private data class ComplaintBucket(
        val id: String,
        val title: BiText,
        val everydaySymptoms: BiText,
        val remedyIds: List<String>,
        val grahWeights: Map<String, Int>,
        val bhavWeights: Map<Int, Int>,
        val simpleHelpEn: String,
        val simpleHelpHi: String
    )

    private val BUCKETS: List<ComplaintBucket> = listOf(
        ComplaintBucket(
            id = "digestion",
            title = BiText("Stomach & Digestion", "पेट और पाचन की परेशानी"),
            everydaySymptoms = BiText(
                "acidity, gas, bloating, indigestion, heaviness after meals, or constipation",
                "एसिडिटी, गैस, पेट फूलना, अपच, भोजन के बाद भारीपन या कब्ज़"
            ),
            remedyIds = listOf("nux_vomica", "lycopodium", "chelidonium", "bryonia", "sulphur"),
            grahWeights = mapOf(MANGAL to 2, GURU to 2, BUDH to 1, SURYA to 1, SHANI to 1),
            bhavWeights = mapOf(5 to 3, 6 to 3, 8 to 1),
            simpleHelpEn = "commonly studied for stomach discomfort, gas, acidity, and slow digestion",
            simpleHelpHi = "पेट की तकलीफ, गैस, एसिडिटी और धीमे पाचन के लिए सामान्यतः पढ़ी जाती है"
        ),
        ComplaintBucket(
            id = "head_sleep_stress",
            title = BiText("Headache, Stress & Sleep", "सिरदर्द, तनाव और नींद की कमी"),
            everydaySymptoms = BiText(
                "headache, eye strain, overthinking, emotional heaviness, or poor sleep",
                "सिरदर्द, आँखों में थकान, अधिक सोचना, मन भारी रहना या नींद पूरी न होना"
            ),
            remedyIds = listOf("nat_mur", "kali_phos", "ignatia", "gelsemium", "belladonna"),
            grahWeights = mapOf(CHANDRA to 3, SURYA to 2, BUDH to 2, RAHU to 2),
            bhavWeights = mapOf(1 to 3, 12 to 3, 4 to 1),
            simpleHelpEn = "often studied when stress, headaches, or disturbed sleep are the main concerns",
            simpleHelpHi = "तनाव, सिरदर्द या नींद की कमी मुख्य समस्या होने पर अक्सर अध्ययन की जाती है"
        ),
        ComplaintBucket(
            id = "cold_throat_breathing",
            title = BiText("Cold, Throat & Breathing", "सर्दी-जुकाम, गला और सांस"),
            everydaySymptoms = BiText(
                "cold, cough, sinus, blocked nose, sore throat, or chest heaviness",
                "सर्दी-जुकाम, खांसी, साइनस, बंद नाक, गले में खराश या छाती में भारीपन"
            ),
            remedyIds = listOf("pulsatilla", "calc_carb", "phosphorus", "ferrum_phos", "bryonia"),
            grahWeights = mapOf(CHANDRA to 3, BUDH to 2, SHUKRA to 1, RAHU to 1),
            bhavWeights = mapOf(2 to 2, 3 to 3, 4 to 3),
            simpleHelpEn = "frequently studied for seasonal colds, mucus, throat irritation, and chest heaviness",
            simpleHelpHi = "मौसमी सर्दी, कफ, गले की खराश और छाती के भारीपन के लिए अक्सर अध्ययन की जाती है"
        ),
        ComplaintBucket(
            id = "joints_back_body",
            title = BiText("Joints, Back & Body Pain", "जोड़ों, कमर और शरीर का दर्द"),
            everydaySymptoms = BiText(
                "knee stiffness, lower back pain, neck or shoulder ache, and body tiredness",
                "घुटनों में जकड़न, कमर दर्द, गर्दन या कंधे का दर्द और शरीर में थकान"
            ),
            remedyIds = listOf("rhus_tox", "bryonia", "calc_fluor", "causticum", "silicea"),
            grahWeights = mapOf(SHANI to 3, MANGAL to 2, SURYA to 1),
            bhavWeights = mapOf(10 to 3, 7 to 2, 9 to 2, 3 to 1, 11 to 2),
            simpleHelpEn = "classically studied for joint stiffness, muscle aches, and slow-moving body pain",
            simpleHelpHi = "जोड़ों की जकड़न, मांसपेशियों के दर्द और शरीर की थकान के लिए पारंपरिक रूप से पढ़ी जाती है"
        ),
        ComplaintBucket(
            id = "skin_allergy",
            title = BiText("Skin & Seasonal Allergies", "त्वचा और मौसमी एलर्जी"),
            everydaySymptoms = BiText(
                "dry skin, itching, rashes, skin flare-ups, or dust and weather allergy",
                "रूखी त्वचा, खुजली, दाने या चकत्ते, या धूल व मौसम से एलर्जी"
            ),
            remedyIds = listOf("sulphur", "graphites", "arsenicum", "thuja", "silicea"),
            grahWeights = mapOf(BUDH to 2, RAHU to 3, SHANI to 2, SHUKRA to 1, KETU to 1),
            bhavWeights = mapOf(6 to 2, 8 to 2, 7 to 1),
            simpleHelpEn = "commonly reviewed for itching, dryness, skin sensitivity, and allergic flare-ups",
            simpleHelpHi = "खुजली, रूखापन, त्वचा संवेदनशीलता और एलर्जी के लिए सामान्यतः देखी जाती है"
        ),
        ComplaintBucket(
            id = "heat_bp_vitality",
            title = BiText("Body Heat, BP & Low Energy", "गर्मी, बीपी और ऊर्जा में कमी"),
            everydaySymptoms = BiText(
                "feeling overheated, sun sensitivity, eye strain, BP swings, or sudden weakness",
                "अधिक गर्मी लगना, धूप से परेशानी, आँखों में जलन, बीपी उतार-चढ़ाव या कमजोरी"
            ),
            remedyIds = listOf("ferrum_phos", "aurum_met", "belladonna", "nat_mur", "lachesis"),
            grahWeights = mapOf(SURYA to 3, MANGAL to 3, GURU to 1),
            bhavWeights = mapOf(1 to 2, 4 to 2, 6 to 2, 11 to 1),
            simpleHelpEn = "studied when body heat, mild inflammation, or sudden dips in stamina stand out",
            simpleHelpHi = "शरीर की गर्मी, हल्की सूजन या ऊर्जा में अचानक कमी के लिए अध्ययन की जाती है"
        ),
        ComplaintBucket(
            id = "hormonal_urinary",
            title = BiText("Hormonal, Cycle & Urinary", "हार्मोनल, मासिक व मूत्र संबंधी"),
            everydaySymptoms = BiText(
                "irregular cycles, hormonal shifts, urinary discomfort, or mild swelling",
                "अनियमित मासिक धर्म, हार्मोनल बदलाव, मूत्र में असुविधा या हल्की सूजन"
            ),
            remedyIds = listOf("sepia", "pulsatilla", "lachesis", "calc_carb", "thuja"),
            grahWeights = mapOf(SHUKRA to 3, CHANDRA to 2, GURU to 2),
            bhavWeights = mapOf(7 to 3, 8 to 3, 11 to 1),
            simpleHelpEn = "traditionally studied for cyclic, hormonal, fluid, and urinary balance themes",
            simpleHelpHi = "चक्रीय, हार्मोनल, जल और मूत्र संतुलन के विषयों के लिए पारंपरिक रूप से पढ़ी जाती है"
        ),
        ComplaintBucket(
            id = "nerves_fatigue",
            title = BiText("Restlessness & Lingering Fatigue", "घबराहट और लगातार कमजोरी"),
            everydaySymptoms = BiText(
                "worry, restlessness, low motivation, fluctuating complaints, or slow recovery",
                "चिंता, बेचैनी, मन न लगना, बार-बार बदलते लक्षण या ठीक होने में समय लगना"
            ),
            remedyIds = listOf("arsenicum", "arg_nit", "acid_phos", "kali_phos", "gelsemium"),
            grahWeights = mapOf(RAHU to 3, KETU to 3, SHANI to 2, BUDH to 1),
            bhavWeights = mapOf(8 to 2, 12 to 3, 6 to 1),
            simpleHelpEn = "studied when a person feels drained, anxious, restless, or slow to bounce back",
            simpleHelpHi = "जब व्यक्ति थका हुआ, बेचैन, चिंतित या धीरे ठीक होता महसूस करे तब पढ़ी जाती है"
        )
    )

    internal fun formatPrettyDate(isoOrDate: LocalDate): String = isoOrDate.format(PRETTY_DATE)

    internal fun formatPrettyIso(iso: String): String =
        runCatching { LocalDate.parse(iso).format(PRETTY_DATE) }.getOrDefault(iso)

    internal fun grahFriendlyEn(id: String): String {
        val g = VedicConstants.grah(id)
        return "${g.sanskrit} (${g.english})"
    }

    internal fun grahFriendlyHi(id: String): String = VedicConstants.grah(id).hindi

    internal fun plainBhavEn(bhav: Int): String = when (bhav) {
        1 -> "1st house (overall health & head)"
        2 -> "2nd house (throat, eyes & face)"
        3 -> "3rd house (shoulders, ears & upper airways)"
        4 -> "4th house (chest, lungs & peace of mind)"
        5 -> "5th house (stomach & digestion)"
        6 -> "6th house (daily illness & immunity)"
        7 -> "7th house (lower back & kidneys)"
        8 -> "8th house (long-term & hidden issues)"
        9 -> "9th house (hips, thighs & liver)"
        10 -> "10th house (knees, joints & work strain)"
        11 -> "11th house (legs & circulation)"
        12 -> "12th house (sleep, feet & rest)"
        else -> "house $bhav"
    }

    internal fun plainBhavHi(bhav: Int): String = when (bhav) {
        1 -> "प्रथम भाव (संपूर्ण स्वास्थ्य और सिर)"
        2 -> "द्वितीय भाव (गला, आँखें और चेहरा)"
        3 -> "तृतीय भाव (कंधे, कान और ऊपरी श्वसन)"
        4 -> "चतुर्थ भाव (छाती, फेफड़े और मन)"
        5 -> "पंचम भाव (पेट और पाचन)"
        6 -> "षष्ठ भाव (दैनिक रोग और प्रतिरोधक क्षमता)"
        7 -> "सप्तम भाव (कमर और गुर्दे)"
        8 -> "अष्टम भाव (दीर्घकालिक या छिपी समस्या)"
        9 -> "नवम भाव (कूल्हे, जाँघें और यकृत)"
        10 -> "दशम भाव (घुटने, जोड़ और कार्य-तनाव)"
        11 -> "एकादश भाव (पैर और रक्तसंचार)"
        12 -> "द्वादश भाव (नींद, पैर और विश्राम)"
        else -> "भाव $bhav"
    }

    internal fun computeActivePratyantardasha(ad: AntardashaPeriod, onDate: LocalDate): PratyantardashaSlice? {
        val start = runCatching { LocalDate.parse(ad.startDate) }.getOrNull() ?: return null
        val end = runCatching { LocalDate.parse(ad.endDate) }.getOrNull() ?: return null
        val totalDays = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1)
        val cycle = VedicConstants.VIMSHOTTARI_CYCLE
        val startIdx = cycle.indexOfFirst { it.lordId == ad.lordId }.coerceAtLeast(0)
        var cursorDays = 0.0
        for (i in cycle.indices) {
            val lord = cycle[(startIdx + i) % cycle.size]
            val spanDays = totalDays * (lord.years / 120.0)
            val sliceStart = if (i == 0) start else start.plusDays(cursorDays.roundToLong())
            val sliceEnd = if (i == cycle.lastIndex) end else start.plusDays((cursorDays + spanDays).roundToLong())
            if (!onDate.isBefore(sliceStart) && onDate.isBefore(sliceEnd)) {
                return PratyantardashaSlice(lord.lordId, sliceStart.toString(), sliceEnd.toString())
            }
            cursorDays += spanDays
        }
        val lastLord = cycle[(startIdx + cycle.lastIndex) % cycle.size]
        return PratyantardashaSlice(lastLord.lordId, start.toString(), end.toString())
    }

    fun analyze(
        chart: ChartVersion,
        targetDate: LocalDate,
        systemToday: LocalDate = LocalDate.now()
    ): VisitDateOutlook {
        val c = chart.computed
        val dob = runCatching { VedicAstrologyEngine.parseDate(chart.birthDetails.dateOfBirth) }.getOrNull()
        val ageOnDate = dob?.let { AstroHomeopathyEngine.formatSingleAge(it, targetDate) }
        val isToday = targetDate == systemToday
        val dateIso = targetDate.toString()
        val datePretty = formatPrettyDate(targetDate)
        val isUnknown = c.timeAccuracy == TimeAccuracy.UNKNOWN || c.lagna == null

        val lagnaRashiIdx = c.lagna?.rashiIndex
        val fixedMoonRashiIdx: Int? = if (!isUnknown) {
            c.grahas.firstOrNull { it.id == CHANDRA }?.rashiIndex
        } else {
            c.unknownTimeRanges.firstOrNull { it.id == CHANDRA && !it.rashiChangesDuringDay }?.startRashiIndex
        }

        val transits = computeTransits(chart, targetDate, lagnaRashiIdx, fixedMoonRashiIdx)
        val grahById = c.grahas.associateBy { it.id }
        val ruledBhavs = buildMap<String, MutableList<Int>> {
            c.bhavs.forEach { b -> getOrPut(b.lordId) { mutableListOf() }.add(b.bhavNumber) }
        }

        val scores = BUCKETS.associate { it.id to 0 }.toMutableMap()
        val reasons = BUCKETS.associate { it.id to mutableListOf<Pair<Int, BiText>>() }.toMutableMap()

        fun vote(bucketId: String, points: Int, en: String, hi: String) {
            if (points <= 0) return
            scores[bucketId] = (scores[bucketId] ?: 0) + points
            reasons.getValue(bucketId).add(points to BiText(en, hi))
        }

        var activePeriodSummary: BiText? = null
        var activePratyantarLine: BiText? = null
        var primaryUpaayLordId: String? = null
        var primaryUpaayContext: BiText? = null

        if (!isUnknown) {
            val active = VedicAstrologyEngine.findActiveDasha(c.dasha, targetDate)
            if (active != null) {
                val (md, ad) = active
                val pd = ad?.let { computeActivePratyantardasha(it, targetDate) }
                val mdNameEn = grahFriendlyEn(md.lordId)
                val mdNameHi = grahFriendlyHi(md.lordId)
                activePeriodSummary = if (ad != null) {
                    BiText(
                        "$mdNameEn main period → ${grahFriendlyEn(ad.lordId)} sub-period (till ${formatPrettyIso(ad.endDate)})",
                        "$mdNameHi महादशा → ${grahFriendlyHi(ad.lordId)} अंतर्दशा (${formatPrettyIso(ad.endDate)} तक)"
                    )
                } else {
                    BiText(
                        "$mdNameEn main period (till ${formatPrettyIso(md.endDate)})",
                        "$mdNameHi महादशा (${formatPrettyIso(md.endDate)} तक)"
                    )
                }
                activePratyantarLine = pd?.let {
                    BiText(
                        "Short active phase: ${grahFriendlyEn(it.lordId)} (${formatPrettyIso(it.startDate)} – ${formatPrettyIso(it.endDate)})",
                        "लघु सक्रिय अवधि (प्रत्यंतर): ${grahFriendlyHi(it.lordId)} (${formatPrettyIso(it.startDate)} – ${formatPrettyIso(it.endDate)})"
                    )
                }

                // Weight MD, AD, PD lords and their natal chart houses
                applyPlanetInfluence(
                    grahId = md.lordId,
                    baseWeight = 14,
                    gp = grahById[md.lordId],
                    ruled = ruledBhavs[md.lordId].orEmpty(),
                    roleLabelEn = "Main period (Mahadasha)",
                    roleLabelHi = "मुख्य अवधि (महादशा)",
                    untilIso = md.endDate,
                    vote = ::vote
                )
                if (ad != null) {
                    applyPlanetInfluence(
                        grahId = ad.lordId,
                        baseWeight = 18,
                        gp = grahById[ad.lordId],
                        ruled = ruledBhavs[ad.lordId].orEmpty(),
                        roleLabelEn = "Current sub-period (Antardasha)",
                        roleLabelHi = "वर्तमान उप-अवधि (अंतर्दशा)",
                        untilIso = ad.endDate,
                        vote = ::vote
                    )
                    primaryUpaayLordId = ad.lordId
                    primaryUpaayContext = BiText(
                        "${grahFriendlyEn(ad.lordId)} sub-period · till ${formatPrettyIso(ad.endDate)}",
                        "${grahFriendlyHi(ad.lordId)} अंतर्दशा · ${formatPrettyIso(ad.endDate)} तक"
                    )
                } else {
                    primaryUpaayLordId = md.lordId
                }
                if (pd != null && pd.lordId != ad.lordId) {
                    applyPlanetInfluence(
                        grahId = pd.lordId,
                        baseWeight = 9,
                        gp = grahById[pd.lordId],
                        ruled = ruledBhavs[pd.lordId].orEmpty(),
                        roleLabelEn = "Short phase right now",
                        roleLabelHi = "अभी की लघु अवधि",
                        untilIso = pd.endDate,
                        vote = ::vote
                    )
                }
            }
        } else {
            // Unknown birth time: never invent Lagna/Dasha; use only date-invariant natal Surya & Chandra + slow transits
            listOf(SURYA to 10, CHANDRA to 10).forEach { (gId, w) ->
                val p = grah(gId)
                BUCKETS.forEach { b ->
                    val gw = b.grahWeights[gId] ?: 0
                    if (gw > 0) {
                        vote(
                            b.id,
                            w * gw,
                            "Birth-date theme: ${grahFriendlyEn(gId)} is linked with ${p?.organsAndSystems?.en?.lowercase(Locale.US)}.",
                            "जन्म-तिथि संकेत: ${grahFriendlyHi(gId)} का संबंध ${p?.organsAndSystems?.hi} से माना जाता है।"
                        )
                    }
                }
            }
            primaryUpaayLordId = CHANDRA
            primaryUpaayContext = BiText("General calming practice (add birth time for exact Dasha)", "सामान्य शांत उपाय (सटीक दशा हेतु जन्म समय जोड़ें)")
        }

        // Apply active Gochar (transit) weights on targetDate
        transits.forEach { tr ->
            val transitBase = when (tr.grahId) {
                SHANI -> if (tr.isSensitive) 10 else 3
                RAHU, KETU -> if (tr.isSensitive) 9 else 2
                MANGAL -> if (tr.isSensitive) 8 else 2
                SURYA -> if (tr.isSensitive) 6 else 1
                GURU -> if (tr.isSensitive) 6 else 1
                else -> 2
            }
            val rashi = VedicConstants.rashi(tr.transitRashiIndex)
            val houseTextEn = tr.bhavFromLagna?.let { plainBhavEn(it) }
                ?: tr.bhavFromMoon?.let { "house $it from your Moon sign" }
                ?: "${rashi.sanskrit} (${rashi.english})"
            val houseTextHi = tr.bhavFromLagna?.let { plainBhavHi(it) }
                ?: tr.bhavFromMoon?.let { "आपकी जन्म राशि से $it वें भाव" }
                ?: rashi.hindi
            BUCKETS.forEach { b ->
                val gw = b.grahWeights[tr.grahId] ?: 0
                val bw = tr.bhavFromLagna?.let { b.bhavWeights[it] ?: 0 } ?: 0
                val pts = transitBase * (gw + bw)
                if (pts >= 10) {
                    val whenWordEn = if (isToday) "Today's transit" else "Transit on $datePretty"
                    val whenWordHi = if (isToday) "आज का गोचर" else "$datePretty का गोचर"
                    vote(
                        b.id,
                        pts,
                        "$whenWordEn: ${grahFriendlyEn(tr.grahId)} is passing through your $houseTextEn, which can stir up ${b.title.en.lowercase(Locale.US)}.",
                        "$whenWordHi: ${grahFriendlyHi(tr.grahId)} आपके $houseTextHi से गुजर रहे हैं, जिससे ${b.title.hi} उभर सकती है।"
                    )
                }
            }
        }

        val ranked = BUCKETS.mapNotNull { b ->
            val sc = scores[b.id] ?: 0
            if (sc <= 0) return@mapNotNull null
            val topReasons = reasons.getValue(b.id)
                .sortedByDescending { it.first }
                .map { it.second }
                .distinctBy { it.en }
                .take(3)
            val level = when {
                sc >= 75 -> FocusLevel.HIGHER
                sc >= 40 -> FocusLevel.MODERATE
                else -> FocusLevel.GENERAL
            }
            val remedies = b.remedyIds.take(3).mapNotNull { rId ->
                val prof = AstroHomeopathyCatalog.REMEDIES[rId] ?: return@mapNotNull null
                PeriodRemedySuggestion(
                    remedy = prof,
                    reason = BiText(
                        "${prof.name} is ${b.simpleHelpEn}. Traditional profile: ${prof.constitutionalTheme.en.replaceFirstChar { it.lowercase(Locale.US) }}.",
                        "${prof.name} ${b.simpleHelpHi}। पारंपरिक प्रकृति: ${prof.constitutionalTheme.hi}।"
                    )
                )
            }
            LikelyComplaint(
                id = b.id,
                title = b.title,
                everydaySymptoms = b.everydaySymptoms,
                likelihood = level,
                score = sc,
                whySteps = topReasons,
                suggestedRemedies = remedies
            )
        }.sortedByDescending { it.score }.take(4)

        val topNamesEn = ranked.take(2).joinToString(" or ") { it.title.en.lowercase(Locale.US) }
        val topNamesHi = ranked.take(2).joinToString(" या ") { it.title.hi }
        val headline = if (ranked.isEmpty()) {
            BiText(
                "No strong single health-sensitivity window stands out on $datePretty. Review regular patient history as usual.",
                "$datePretty के लिए कोई एक प्रमुख स्वास्थ्य संकेत नहीं उभरा है। सामान्य जांच करें।"
            )
        } else if (isUnknown) {
            BiText(
                "Because birth time is unknown, this is only a broad birth-date note. Areas worth gently checking around $datePretty: $topNamesEn. Add birth time for exact Dasha-based prediction.",
                "जन्म समय अज्ञात होने से यह केवल सामान्य अनुमान है। $datePretty के आसपास ध्यान देने योग्य क्षेत्र: $topNamesHi। सटीक दशा अनुमान के लिए जन्म समय जोड़ें।"
            )
        } else {
            val dayLabelEn = if (isToday) "today ($datePretty)" else "around $datePretty"
            val dayLabelHi = if (isToday) "आज ($datePretty)" else "$datePretty के आसपास"
            BiText(
                "Based on this Kundli $dayLabelEn, the patient is most likely to mention $topNamesEn. Always confirm by listening to the patient first.",
                "इस कुंडली के अनुसार $dayLabelHi मरीज़ में $topNamesHi की शिकायत मिलने की सबसे अधिक संभावना है। हमेशा पहले मरीज़ के वास्तविक लक्षण सुनकर पुष्टि करें।"
            )
        }

        val todayUpaay = primaryUpaayLordId?.let { lordId ->
            val p = grah(lordId)
            val gm = VedicConstants.grah(lordId)
            if (p != null) {
                SuggestedUpaay(
                    id = "today_${lordId}_$dateIso",
                    grahId = lordId,
                    title = BiText("${gm.sanskrit} (${gm.english}) — Simple Daily Upaay", "${gm.hindi} — सरल दैनिक उपाय"),
                    triggerLabel = primaryUpaayContext ?: BiText("Current period", "वर्तमान अवधि"),
                    dayAndSymbol = p.upaayDayAndSymbol,
                    practice = p.upaayPractice,
                    whyItHelps = p.upaayAgePeriodBenefit,
                    agePeriodContext = BiText(if (isToday) "Best focus for today" else "Focus for $datePretty", if (isToday) "आज के लिए उपयोगी" else "$datePretty के लिए")
                )
            } else null
        }

        return VisitDateOutlook(
            dateIso = dateIso,
            datePretty = datePretty,
            isToday = isToday,
            isUnknownTime = isUnknown,
            ageOnDate = ageOnDate,
            activePeriodSummary = activePeriodSummary,
            activePratyantarLine = activePratyantarLine,
            headline = headline,
            likelyComplaints = ranked,
            activeTransits = transits.sortedByDescending { it.isSensitive },
            todayUpaay = todayUpaay
        )
    }

    private fun applyPlanetInfluence(
        grahId: String,
        baseWeight: Int,
        gp: GrahPosition?,
        ruled: List<Int>,
        roleLabelEn: String,
        roleLabelHi: String,
        untilIso: String,
        vote: (String, Int, String, String) -> Unit
    ) {
        val prof = grah(grahId) ?: return
        val gEn = grahFriendlyEn(grahId)
        val gHi = grahFriendlyHi(grahId)
        val isDeb = gp != null && dignity(grahId, gp.rashiIndex) == PlanetaryDignity.DEBILITATED
        val isRetro = gp != null && gp.isRetrograde && grahId != RAHU && grahId != KETU
        val extraNoteEn = when {
            isDeb -> " In this chart $gEn is in a weak sign (Neecha), so these signs can feel stronger."
            isRetro -> " In this chart $gEn is retrograde (Vakri), so complaints may return off and on."
            else -> ""
        }
        val extraNoteHi = when {
            isDeb -> " आपकी कुंडली में $gHi नीच (कमज़ोर) स्थिति में हैं, इसलिए यह असर थोड़ा अधिक दिख सकता है।"
            isRetro -> " आपकी कुंडली में $gHi वक्री हैं, इसलिए ऐसी परेशानी रुक-रुक कर उभर सकती है।"
            else -> ""
        }
        val mult = baseWeight + (if (isDeb) 5 else 0) + (if (isRetro) 3 else 0)
        val allBhavs = buildList {
            gp?.bhav?.let { add(it) }
            addAll(ruled)
        }.distinct()
        val keyHouse = allBhavs.firstOrNull { it in setOf(6, 8, 12, 1) } ?: allBhavs.firstOrNull()
        val untilPretty = formatPrettyIso(untilIso)

        BUCKETS.forEach { b ->
            val gw = b.grahWeights[grahId] ?: 0
            val bw = allBhavs.maxOfOrNull { bh -> b.bhavWeights[bh] ?: 0 } ?: 0
            val pts = mult * (gw + bw)
            if (pts > 0) {
                val houseClauseEn = keyHouse?.let { " and connects to your ${plainBhavEn(it)}" }.orEmpty()
                val houseClauseHi = keyHouse?.let { " और यह आपके ${plainBhavHi(it)} से जुड़े हैं" }.orEmpty()
                vote(
                    b.id,
                    pts,
                    "$roleLabelEn (till $untilPretty): $gEn is active$houseClauseEn. $gEn naturally rules ${prof.organsAndSystems.en.lowercase(Locale.US)}.$extraNoteEn",
                    "$roleLabelHi ($untilPretty तक): $gHi सक्रिय हैं$houseClauseHi। $gHi का संबंध ${prof.organsAndSystems.hi} से है।$extraNoteHi"
                )
            }
        }
    }

    private fun computeTransits(
        chart: ChartVersion,
        targetDate: LocalDate,
        lagnaRashiIdx: Int?,
        moonRashiIdx: Int?
    ): List<TransitHighlight> {
        val zone = runCatching { VedicAstrologyEngine.parseZone(chart.birthDetails.timeZoneId) }
            .getOrElse { ZoneId.systemDefault() }
        // Evaluate today's / visit date's planetary transits (Gochar) at local midday.
        val instant = ZonedDateTime.of(targetDate, LocalTime.NOON, zone).toInstant()
        val astroTime = VedicAstrologyEngine.toAstroTime(instant)
        val ayanamsa = VedicAstrologyEngine.computeTrueAyanamsaDegrees(astroTime, chart.settings.ayanamsa)

        return TRANSIT_GRAHAS.map { gId ->
            val trop = VedicAstrologyEngine.computeTropicalLongitude(gId, astroTime, chart.settings.nodeMode)
            val sid = VedicConstants.normalize360(trop - ayanamsa)
            val rashiIdx = floor(sid / 30.0).toInt().coerceIn(0, 11)
            val rashi = VedicConstants.rashi(rashiIdx)
            val fromLagna = lagnaRashiIdx?.let { ((rashiIdx - it + 12) % 12) + 1 }
            val fromMoon = moonRashiIdx?.let { ((rashiIdx - it + 12) % 12) + 1 }

            val isSadeSati = gId == SHANI && fromMoon in setOf(12, 1, 2)
            val isAshtamaShani = gId == SHANI && fromMoon == 8
            val inSensitiveHouse = fromLagna in setOf(1, 6, 8, 12)
            val isSensitive = isSadeSati || isAshtamaShani || (inSensitiveHouse && gId != GURU) || (gId == GURU && fromLagna in setOf(6, 8, 12))

            val gEn = grahFriendlyEn(gId)
            val gHi = grahFriendlyHi(gId)
            val whereEn = fromLagna?.let { "${rashi.sanskrit} · house $it" }
                ?: fromMoon?.let { "${rashi.sanskrit} · house $it from Moon" }
                ?: "${rashi.sanskrit} (${rashi.english})"
            val whereHi = fromLagna?.let { "${rashi.hindi} · भाव $it" }
                ?: fromMoon?.let { "${rashi.hindi} · राशि से भाव $it" }
                ?: rashi.hindi

            val meaning = when {
                isSadeSati -> BiText(
                    "Sade Sati phase (near your Moon sign): can bring extra stress, tired sleep, or joint stiffness — steady routine helps.",
                    "साढ़ेसाती चरण (चन्द्र राशि के पास): थोड़ा तनाव, नींद में कमी या जोड़ों में थकान रह सकती है — नियमित दिनचर्या सहायक है।"
                )
                isAshtamaShani -> BiText(
                    "8th-house Saturn transit from Moon: asks for extra rest, patience, and checking lingering aches early.",
                    "राशि से अष्टम शनि: पर्याप्त विश्राम, धैर्य और पुरानी तकलीफों पर समय से ध्यान देने का संकेत।"
                )
                fromLagna == 6 -> BiText(
                    "Crossing your 6th house (daily illness & digestion): pay closer attention to food, routine, and ${grah(gId)?.organsAndSystems?.en?.lowercase(Locale.US)}.",
                    "आपके 6वें भाव (दैनिक रोग व पाचन) में: खान-पान, दिनचर्या और ${grah(gId)?.organsAndSystems?.hi} पर विशेष ध्यान रखें।"
                )
                fromLagna == 8 -> BiText(
                    "Crossing your 8th house (long-term health): older or recurring complaints may show up; rest well.",
                    "आपके 8वें भाव (दीर्घकालिक स्वास्थ्य) में: पुरानी या बार-बार होने वाली परेशानी उभर सकती है; पर्याप्त आराम करें।"
                )
                fromLagna == 12 -> BiText(
                    "Crossing your 12th house (sleep & rest): watch for disturbed sleep, tiredness, or overwork.",
                    "आपके 12वें भाव (नींद व विश्राम) में: अनिद्रा, थकान या अधिक काम के तनाव पर ध्यान दें।"
                )
                fromLagna == 1 -> BiText(
                    "Crossing your 1st house (Lagna / body): directly highlights overall energy, headaches, and physical stamina.",
                    "आपके पहले भाव (लग्न / शरीर) में: सामान्य ऊर्जा, सिरदर्द और शारीरिक शक्ति पर सीधा ध्यान।"
                )
                gId == GURU && fromLagna in setOf(5, 9, 11) -> BiText(
                    "Supportive Jupiter transit: generally helpful for steady recovery and balanced outlook.",
                    "सहायक गुरु गोचर: सामान्यतः अच्छे सुधार और सकारात्मक संतुलन के लिए अनुकूल माना जाता है।"
                )
                fromLagna != null -> BiText(
                    "Moving through your ${plainBhavEn(fromLagna)} — mild everyday influence.",
                    "आपके ${plainBhavHi(fromLagna)} में — सामान्य हल्का प्रभाव।"
                )
                else -> BiText(
                    "General sky position in ${rashi.sanskrit}. Add birth time to see which house of this Kundli it touches.",
                    "${rashi.hindi} में सामान्य गोचर। सटीक भाव जानने के लिए जन्म समय जोड़ें।"
                )
            }

            TransitHighlight(
                grahId = gId,
                transitRashiIndex = rashiIdx,
                bhavFromLagna = fromLagna,
                bhavFromMoon = fromMoon,
                headline = BiText("$gEn in $whereEn", "$gHi · $whereHi"),
                simpleMeaning = meaning,
                isSensitive = isSensitive
            )
        }
    }
}
