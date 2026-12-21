package com.example.astrology

import com.example.astrology.VedicConstants.BUDH
import com.example.astrology.VedicConstants.CHANDRA
import com.example.astrology.VedicConstants.GURU
import com.example.astrology.VedicConstants.KETU
import com.example.astrology.VedicConstants.MANGAL
import com.example.astrology.VedicConstants.RAHU
import com.example.astrology.VedicConstants.SHANI
import com.example.astrology.VedicConstants.SHUKRA
import com.example.astrology.VedicConstants.SURYA
import androidx.compose.runtime.Immutable
import com.example.i18n.AppLanguage

@Immutable
data class BiText(val en: String, val hi: String) {
    fun get(lang: AppLanguage): String = if (lang == AppLanguage.HI) hi else en
}

enum class PlanetaryDignity(val en: String, val hi: String) {
    EXALTED("Exalted (Uchcha)", "उच्च"),
    OWN_SIGN("Own sign (Swakshetra)", "स्वगृही"),
    DEBILITATED("Debilitated (Neecha)", "नीच"),
    NEUTRAL("Ordinary placement", "सामान्य")
}

data class GrahChikitsaProfile(
    val grahId: String,
    val doshaEn: String,
    val doshaHi: String,
    val organsAndSystems: BiText,
    val healthSensitivityThemes: BiText,
    val constitutionNote: BiText,
    val ownRashis: Set<Int>,
    val exaltedRashi: Int,
    val debilitatedRashi: Int,
    val primaryRemedyIds: List<String>,
    val secondaryRemedyIds: List<String>,
    val upaayPractice: BiText,
    val upaayDayAndSymbol: BiText,
    val upaayRationale: BiText,
    val upaayAgePeriodBenefit: BiText
)

data class BhavHealthTheme(
    val bhav: Int,
    val anatomicalArea: BiText,
    val traditionalTheme: BiText,
    val isDusthana: Boolean = false
)

@Immutable
data class HomeoRemedyProfile(
    val id: String,
    val name: String,
    val synonyms: String,
    val traditionalSource: String,
    val affinitySummary: BiText,
    val constitutionalTheme: BiText,
    val relatedGrahas: Set<String>,
    val relatedRashis: Set<Int>,
    val relatedBhavs: Set<Int>
)

/**
 * Offline, deterministic traditional Vedic Jyotish Chikitsa & classical astro-homeopathy
 * correspondence tables for practitioner study and reference.
 *
 * Strictly informational: contains ZERO potency, dose, frequency, diagnostic claims,
 * or deterministic disease forecasts.
 */
object AstroHomeopathyCatalog {

    val BHAV_THEMES: Map<Int, BhavHealthTheme> = listOf(
        BhavHealthTheme(
            1,
            BiText("Head, vitality & overall constitution", "सिर, जीवनी शक्ति एवं संपूर्ण प्रकृति"),
            BiText("General stamina, physical resilience, and headache sensitivity", "सामान्य ऊर्जा, रोग-प्रतिरोधक क्षमता और सिरदर्द की संवेदनशीलता")
        ),
        BhavHealthTheme(
            2,
            BiText("Face, eyes, throat, teeth & speech", "चेहरा, आँखें, गला, दाँत एवं वाणी"),
            BiText("Dietary rhythm, oral/throat sensitivity, and eye strain", "आहार नियम, गले/दाँतों की संवेदनशीलता और आँखों की थकान")
        ),
        BhavHealthTheme(
            3,
            BiText("Shoulders, arms, ears & upper airways", "कंधे, भुजाएँ, कान एवं ऊपरी श्वसन मार्ग"),
            BiText("Upper-respiratory comfort, neck/shoulder tension, and nervous drive", "ऊपरी श्वसन आराम, कंधे/गर्दन में तनाव और मानसिक सक्रियता")
        ),
        BhavHealthTheme(
            4,
            BiText("Chest, lungs, heart region & emotional calm", "छाती, फेफड़े, हृदय क्षेत्र एवं मानसिक शांति"),
            BiText("Respiratory/chest heaviness, emotional rest, and digestive comfort", "छाती/श्वसन में भारीपन, भावनात्मक विश्राम और पाचन संतुलन")
        ),
        BhavHealthTheme(
            5,
            BiText("Upper abdomen, stomach & digestive fire", "ऊपरी उदर, आमाशय एवं जठराग्नि"),
            BiText("Acidity/digestive fire tendencies and stress-linked stomach sensitivity", "अम्लता/पाचन संबंधी प्रवृत्ति और तनाव से जुड़ी पेट की संवेदनशीलता")
        ),
        BhavHealthTheme(
            6,
            BiText("Intestines, lower abdomen, metabolism & daily routine", "आँतें, निचला उदर, चयापचय एवं दिनचर्या"),
            BiText("Classical house of acute ailments, lifestyle habits, digestion & recovery", "रोग-प्रतिरोध, दैनिक दिनचर्या, पाचन एवं तीव्र समस्याओं का पारंपरिक भाव"),
            isDusthana = true
        ),
        BhavHealthTheme(
            7,
            BiText("Lower back, kidneys & pelvic balance", "कमर का निचला भाग, गुर्दे एवं श्रोणि संतुलन"),
            BiText("Hydration, urinary/pelvic balance, and relational stress impact", "जल संतुलन, मूत्र/श्रोणि स्वास्थ्य और आपसी तनाव का प्रभाव")
        ),
        BhavHealthTheme(
            8,
            BiText("Chronic stamina, reproductive & deep recovery", "दीर्घकालिक स्वास्थ्य, प्रजनन एवं गहन पुनर्प्राप्ति"),
            BiText("Classical house of lingering/chronic patterns, hormonal shifts & careful rest", "दीर्घकालिक प्रवृत्तियाँ, हार्मोनल बदलाव और सावधानीपूर्वक विश्राम का भाव"),
            isDusthana = true
        ),
        BhavHealthTheme(
            9,
            BiText("Hips, thighs, liver/circulation & vitality reserve", "कूल्हे, जाँघें, यकृत/रक्तसंचार एवं ऊर्जा संचय"),
            BiText("Mobility in hips/thighs, travel fatigue, and restorative optimism", "कूल्हों/जाँघों की लचक, यात्रा की थकान और मानसिक सकारात्मकता")
        ),
        BhavHealthTheme(
            10,
            BiText("Knees, skeletal joints & occupational load", "घुटने, अस्थि-जोड़ एवं कार्यभार"),
            BiText("Knee/joint stiffness and overwork or burnout sensitivity", "घुटनों/जोड़ों में जकड़न और अधिक कार्यभार से थकान")
        ),
        BhavHealthTheme(
            11,
            BiText("Calves, ankles & peripheral circulation", "पिंडलियाँ, टखने एवं रक्तसंचार"),
            BiText("Lower-leg circulation, fatigue, and mild fluid retention themes", "पैरों के निचले भाग में रक्तसंचार, थकान और हल्की सूजन की प्रवृत्ति")
        ),
        BhavHealthTheme(
            12,
            BiText("Feet, sleep architecture, left eye & recuperation", "पैर के तलवे, निद्रा, बाईं आँख एवं विश्राम"),
            BiText("Sleep irregularity, fatigue, rest needs, and quiet convalescence", "अनिद्रा/नींद की अनियमितता, थकान और शांत विश्राम की आवश्यकता"),
            isDusthana = true
        )
    ).associateBy { it.bhav }

    val RASHI_THEMES: Map<Int, BiText> = mapOf(
        0 to BiText("Fiery, fast-acting; traditional focus on head, heat & acute tension", "अग्नि तत्व; सिर, गर्मी और तीव्र तनाव पर पारंपरिक ध्यान"),
        1 to BiText("Earthy, steady; traditional focus on throat, neck & metabolism", "पृथ्वी तत्व; गला, गर्दन और चयापचय पर पारंपरिक ध्यान"),
        2 to BiText("Airy, restless; traditional focus on lungs, nerves & shoulders", "वायु तत्व; फेफड़े, तंत्रिकाएँ और कंधों पर पारंपरिक ध्यान"),
        3 to BiText("Watery, sensitive; traditional focus on chest, stomach & fluids", "जल तत्व; छाती, आमाशय और शरीर के तरल संतुलन पर ध्यान"),
        4 to BiText("Fiery, vital; traditional focus on heart region, spine & upper back", "अग्नि तत्व; हृदय क्षेत्र, रीढ़ और ऊपरी पीठ पर ध्यान"),
        5 to BiText("Earthy, analytical; traditional focus on intestines & nervous digestion", "पृथ्वी तत्व; आँतें और तंत्रिका-जनित पाचन पर ध्यान"),
        6 to BiText("Airy, balancing; traditional focus on kidneys, lower back & skin", "वायु तत्व; गुर्दे, कमर और त्वचा संतुलन पर ध्यान"),
        7 to BiText("Watery, intense; traditional focus on pelvic organs & elimination", "जल तत्व; श्रोणि अंग और निष्कासन तंत्र पर ध्यान"),
        8 to BiText("Fiery, expansive; traditional focus on liver, thighs & hips", "अग्नि तत्व; यकृत, जाँघें और कूल्हों पर ध्यान"),
        9 to BiText("Earthy, structured; traditional focus on knees, bones, teeth & skin", "पृथ्वी तत्व; घुटने, हड्डियाँ, दाँत और त्वचा पर ध्यान"),
        10 to BiText("Airy, systemic; traditional focus on circulation, ankles & nerves", "वायु तत्व; रक्तसंचार, टखने और तंत्रिका तंत्र पर ध्यान"),
        11 to BiText("Watery, absorbent; traditional focus on feet, lymphatics & sleep", "जल तत्व; पैर, लसीका तंत्र और नींद पर ध्यान")
    )

    val GRAH_PROFILES: Map<String, GrahChikitsaProfile> = listOf(
        GrahChikitsaProfile(
            grahId = SURYA,
            doshaEn = "Pitta (Agni / heat & vitality)",
            doshaHi = "पित्त (अग्नि / ऊर्जा एवं तेज)",
            organsAndSystems = BiText("Vital force, heart region, eyes, bones, spine & digestive heat", "जीवनी शक्ति, हृदय क्षेत्र, आँखें, अस्थियाँ, रीढ़ और पाचन अग्नि"),
            healthSensitivityThemes = BiText("Heat/sun sensitivity, eye strain, headaches, vitality dips, and circulatory tension", "धूप/गर्मी की संवेदनशीलता, आँखों में तनाव, सिरदर्द, ऊर्जा में कमी और रक्तचाप-संबंधी तनाव"),
            constitutionNote = BiText("Associated with core stamina, warmth, and structured daytime rhythm", "मूल ऊर्जा, ऊष्मा और नियमित दिनचर्या से जुड़ा हुआ"),
            ownRashis = setOf(4),
            exaltedRashi = 0,
            debilitatedRashi = 6,
            primaryRemedyIds = listOf("nat_mur", "aurum_met", "sulphur"),
            secondaryRemedyIds = listOf("belladonna", "bryonia"),
            upaayPractice = BiText(
                "Offer plain water to the rising morning sun (Surya Arghya) or take a calm 10-minute morning sunlight walk; wake at a consistent hour and practice quiet gratitude toward father/elders.",
                "प्रातः उगते सूर्य को शुद्ध जल अर्पित करें (सूर्य अर्घ्य) या 10 मिनट हल्की धूप में शांत टहलें; नियमित समय पर जागें और पिता/वरिष्ठों के प्रति आभार रखें।"
            ),
            upaayDayAndSymbol = BiText("Sunday · Morning light · Warm discipline", "रविवार · प्रातः प्रकाश · नियमित अनुशासन"),
            upaayRationale = BiText(
                "In classical Jyotish, Surya represents circadian rhythm, self-confidence, and clarity. Morning sunlight and steady routines traditionally reinforce grounded vitality and balanced Pitta.",
                "पारंपरिक ज्योतिष में सूर्य दिनचर्या, आत्मविश्वास और स्पष्टता का प्रतीक है। सुबह की रोशनी और नियमित समय-सारिणी से संतुलित ऊर्जा और मानसिक स्थिरता का भाव माना जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Helps anchor daily wake-sleep rhythm, confidence, and steady pacing when Surya's period brings heightened focus on vitality, leadership load, or heat-related fatigue.",
                "जब सूर्य की अवधि में ऊर्जा, जिम्मेदारी या गर्मी से जुड़ी थकान बढ़ती है, तब यह अभ्यास दैनिक लय, आत्मबल और शांत गति बनाए रखने में सहायक माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = CHANDRA,
            doshaEn = "Kapha–Vata (Jala / fluids & mind)",
            doshaHi = "कफ-वात (जल / तरल एवं मन)",
            organsAndSystems = BiText("Mind/emotions, bodily fluids, chest/lungs, stomach & hormonal rhythm", "मन/भावनाएँ, शरीर के तरल, छाती/फेफड़े, आमाशय और हार्मोनल लय"),
            healthSensitivityThemes = BiText("Mood/sleep fluctuations, congestion or cold sensitivity, fluid retention, and cyclic discomfort", "मन/नींद में उतार-चढ़ाव, सर्दी-जुकाम या कफ की प्रवृत्ति, तरल असंतुलन और चक्रीय असुविधा"),
            constitutionNote = BiText("Reflects emotional receptivity, nourishment, and rhythmic adaptability", "भावनात्मक संवेदनशीलता, पोषण और स्वाभाविक लय का द्योतक"),
            ownRashis = setOf(3),
            exaltedRashi = 1,
            debilitatedRashi = 7,
            primaryRemedyIds = listOf("pulsatilla", "calc_carb", "kali_phos"),
            secondaryRemedyIds = listOf("nat_mur", "sepia"),
            upaayPractice = BiText(
                "Practice 5–10 minutes of slow cooling breathwork (Anulom-Vilom / deep breathing) before sleep, stay well-hydrated, donate clean drinking water or simple food on Mondays, and spend quiet time near water or greenery.",
                "सोने से पहले 5–10 मिनट धीमा शांत प्राणायाम (अनुलोम-विलोम) करें, पर्याप्त जल पिएँ, सोमवार को शुद्ध जल या सादा भोजन दान करें और प्रकृति के पास शांत समय बिताएँ।"
            ),
            upaayDayAndSymbol = BiText("Monday · Calm mind · Cooling & hydration", "सोमवार · शांत मन · शीतलता एवं जल"),
            upaayRationale = BiText(
                "Chandra symbolizes emotional steadiness and restful nourishment. Gentle breathing, hydration, and compassionate giving are classically linked with soothing mental restlessness.",
                "चन्द्र मानसिक स्थिरता और पोषण का प्रतीक है। शांत श्वसन, पर्याप्त जल और करुणामय दान को पारंपरिक रूप से मानसिक चंचलता कम करने वाला माना जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Especially supportive during Chandra-ruled age phases where sensitivity, caregiving demands, or emotional shifts may influence sleep and comfort.",
                "चन्द्र की आयु-अवधि में जब भावनात्मक संवेदनशीलता, पारिवारिक जिम्मेदारियाँ या नींद में बदलाव आते हैं, तब यह शांत संतुलन बनाए रखने में उपयोगी माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = MANGAL,
            doshaEn = "Pitta (Agni / drive & blood)",
            doshaHi = "पित्त (अग्नि / ऊर्जा एवं रक्त)",
            organsAndSystems = BiText("Blood, muscles, marrow, bile, head & inflammatory response", "रक्त, मांसपेशियाँ, अस्थिमज्जा, पित्त, सिर और सूजन प्रतिक्रिया"),
            healthSensitivityThemes = BiText("Acute heat/inflammation tendencies, acidity, muscle strain, minor cuts/injuries, and impatience", "तीव्र गर्मी/सूजन की प्रवृत्ति, अम्लता, मांसपेशियों में खिंचाव, हल्की चोट और अधीरता"),
            constitutionNote = BiText("Associated with energy, courage, quick reactions, and physical exertion", "ऊर्जा, साहस, त्वरित प्रतिक्रिया और शारीरिक श्रम से संबंधित"),
            ownRashis = setOf(0, 7),
            exaltedRashi = 9,
            debilitatedRashi = 3,
            primaryRemedyIds = listOf("ferrum_phos", "nux_vomica", "belladonna"),
            secondaryRemedyIds = listOf("bryonia", "rhus_tox"),
            upaayPractice = BiText(
                "Channel excess energy into regular, moderate exercise or stretching; favor cooling, calm speech (pause before reacting in anger); donate wholesome red lentils or meals to those in need on Tuesdays.",
                "अतिरिक्त ऊर्जा को नियमित, संतुलित व्यायाम या स्ट्रेचिंग में लगाएँ; क्रोध में तुरंत प्रतिक्रिया देने से बचें और मंगलवार को जरूरतमंदों को मसूर दाल या पौष्टिक भोजन दान करें।"
            ),
            upaayDayAndSymbol = BiText("Tuesday · Patience · Balanced physical outlet", "मंगलवार · धैर्य · संतुलित शारीरिक गतिविधि"),
            upaayRationale = BiText(
                "Mangal represents fiery initiative. Constructive physical movement, mindful patience, and charitable acts are traditionally said to direct intense Pitta energy calmly.",
                "मंगल तेज और पहल का प्रतीक है। सकारात्मक शारीरिक गतिविधि, धैर्य और दान से तीव्र ऊर्जा को शांत दिशा देने की परंपरा है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Helps temper hurriedness, irritability, and overexertion during active Mangal age periods, encouraging safe pacing and restorative rest.",
                "मंगल की अवधि में जल्दबाजी, चिड़चिड़ापन और अत्यधिक परिश्रम को संतुलित कर सुरक्षित गति व विश्राम बनाए रखने में सहायक माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = BUDH,
            doshaEn = "Tridosha-mixed (Prithvi / nerves & intellect)",
            doshaHi = "त्रिदोष-मिश्रित (पृथ्वी / तंत्रिका एवं बुद्धि)",
            organsAndSystems = BiText("Nervous system, skin, speech/throat, airways & digestive assimilation", "तंत्रिका तंत्र, त्वचा, वाणी/गला, श्वसन मार्ग और पाचन अवशोषण"),
            healthSensitivityThemes = BiText("Mental overwork, nervous tension, skin sensitivity/dryness, restless sleep, and irregular digestion", "मानसिक अति-श्रम, तंत्रिका तनाव, त्वचा की संवेदनशीलता, चंचल नींद और अनियमित पाचन"),
            constitutionNote = BiText("Linked with adaptability, analysis, communication, and quick mental pace", "अनुकूलनशीलता, विश्लेषण, संवाद और तीव्र मानसिक गति से जुड़ा"),
            ownRashis = setOf(2, 5),
            exaltedRashi = 5,
            debilitatedRashi = 11,
            primaryRemedyIds = listOf("gelsemium", "arg_nit", "ignatia"),
            secondaryRemedyIds = listOf("lycopodium", "kali_phos"),
            upaayPractice = BiText(
                "Keep a daily 15-minute screen-free quiet period or written journal to unwind mental chatter; care for indoor/garden green plants; support students with books/stationery on Wednesdays.",
                "मन को शांत करने के लिए रोज़ 15 मिनट स्क्रीन-मुक्त शांत समय या डायरी लेखन करें; हरे पौधों की देखभाल करें और बुधवार को विद्यार्थियों को पुस्तकें/लेखन सामग्री भेंट करें।"
            ),
            upaayDayAndSymbol = BiText("Wednesday · Greenery · Clarity & calm speech", "बुधवार · हरियाली · स्पष्टता एवं शांत वाणी"),
            upaayRationale = BiText(
                "Budh governs communication and nervous bandwidth. Tending plants, journaling, and supporting learning are traditionally associated with clear thinking and calmer nerves.",
                "बुध संवाद और तंत्रिका संतुलन का कारक है। पौधों की सेवा, लेखन और शिक्षा में सहयोग को स्पष्ट विचार व शांत मन का पारंपरिक उपाय माना जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Supports mental clarity and helps curb overthinking during Budh-governed study, career, or communication-heavy years.",
                "बुध की अवधि में जब अध्ययन, कार्य या संवाद का दबाव बढ़ता है, तब यह मानसिक स्पष्टता और अति-चिंतन से राहत देने में सहायक माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = GURU,
            doshaEn = "Kapha (Akasha / metabolism & growth)",
            doshaHi = "कफ (आकाश / चयापचय एवं वृद्धि)",
            organsAndSystems = BiText("Liver, gallbladder, pancreas/metabolism, adipose tissue & arterial tone", "यकृत, पित्ताशय, चयापचय, वसा ऊतक और धमनी संतुलन"),
            healthSensitivityThemes = BiText("Sluggish liver/digestion, weight/metabolic balance, sweet/rich-food sensitivity, and ear/mucus heaviness", "धीमा पाचन/यकृत संवेदनशीलता, वजन/चयापचय संतुलन, भारी भोजन से असुविधा और कफ भारीपन"),
            constitutionNote = BiText("Represents nourishment, optimism, wisdom, and metabolic expansion", "पोषण, आशावाद, विवेक और चयापचय विस्तार का द्योतक"),
            ownRashis = setOf(8, 11),
            exaltedRashi = 3,
            debilitatedRashi = 9,
            primaryRemedyIds = listOf("lycopodium", "chelidonium", "phosphorus"),
            secondaryRemedyIds = listOf("calc_carb", "sulphur"),
            upaayPractice = BiText(
                "Practice moderation with heavy/sweet foods, spend a few minutes reading uplifting wisdom texts or reflecting in gratitude, respect teachers/mentors, and donate yellow grains/fruits (like bananas or chana dal) on Thursdays.",
                "भारी व मीठे भोजन में संयम रखें, प्रतिदिन कुछ समय प्रेरणादायक साहित्य पढ़ें या आभार व्यक्त करें, गुरुजनों का सम्मान करें और गुरुवार को पीले फल/चना दाल दान करें।"
            ),
            upaayDayAndSymbol = BiText("Thursday · Moderation · Learning & gratitude", "गुरुवार · संयम · अध्ययन एवं कृतज्ञता"),
            upaayRationale = BiText(
                "Guru denotes expansion and wise discernment. Mindful moderation, study, and generosity are traditionally linked with balanced abundance and grounded well-being.",
                "गुरु विस्तार और विवेक का प्रतीक है। संयमित जीवनशैली, स्वाध्याय और उदारता को पारंपरिक रूप से संतुलित स्वास्थ्य व शांति से जोड़ा जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Encourages sustainable lifestyle habits, mindful eating, and steady perspective during long Guru periods of growth or family responsibility.",
                "गुरु की लंबी अवधि में जब वृद्धि और पारिवारिक जिम्मेदारियाँ बढ़ती हैं, तब यह संतुलित आहार, संयम और स्थिर दृष्टिकोण बनाए रखने में सहायक होता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = SHUKRA,
            doshaEn = "Kapha–Vata (Jala / tissues & harmony)",
            doshaHi = "कफ-वात (जल / ऊतक एवं सामंजस्य)",
            organsAndSystems = BiText("Kidneys, urinary tract, reproductive/endocrine balance, throat & skin", "गुर्दे, मूत्र मार्ग, प्रजनन/अंतःस्रावी संतुलन, गला और त्वचा"),
            healthSensitivityThemes = BiText("Hormonal/cyclic shifts, throat/skin sensitivity, sugar/indulgence balance, and urinary comfort", "हार्मोनल/चक्रीय बदलाव, गले/त्वचा की संवेदनशीलता, मीठे/विलासिता का संतुलन और मूत्र आराम"),
            constitutionNote = BiText("Associated with harmony, sensory pleasure, rejuvenation, and bodily fluids", "सामंजस्य, सौंदर्य, नवीनीकरण और शरीर के पोषक तत्वों से संबंधित"),
            ownRashis = setOf(1, 6),
            exaltedRashi = 11,
            debilitatedRashi = 5,
            primaryRemedyIds = listOf("sepia", "pulsatilla", "graphites"),
            secondaryRemedyIds = listOf("thuja", "nat_mur"),
            upaayPractice = BiText(
                "Keep living and workspace clean, calm, and orderly; practice gentle self-care and balanced rest; maintain polite, harmonious relationships; offer clean white garments, rice, or fragrant flowers in charity/devotion on Fridays.",
                "अपने घर और कार्यस्थल को स्वच्छ व शांत रखें; संतुलित विश्राम व आत्म-देखभाल करें; संबंधों में मधुरता रखें और शुक्रवार को स्वच्छ सफेद वस्त्र या चावल दान करें।"
            ),
            upaayDayAndSymbol = BiText("Friday · Cleanliness · Harmony & balance", "शुक्रवार · स्वच्छता · सामंजस्य एवं संतुलन"),
            upaayRationale = BiText(
                "Shukra reflects refinement and restorative comfort. Clean surroundings, aesthetic calm, and avoiding overindulgence are classical Jyotish themes for balanced Shukra energy.",
                "शुक्र परिष्कार और सुख-संतुलन का प्रतीक है। स्वच्छ वातावरण, शांत सौंदर्य और अति-भोग से बचाव को संतुलित शुक्र का पारंपरिक आधार माना जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Supports emotional harmony, balanced self-care, and moderation across Shukra's 20-year cycle or sub-periods.",
                "शुक्र की महादशा या अंतर्दशा में भावनात्मक सामंजस्य, संतुलित देखभाल और संयम बनाए रखने में सहायक माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = SHANI,
            doshaEn = "Vata (Vayu / dryness & structure)",
            doshaHi = "वात (वायु / शुष्कता एवं संरचना)",
            organsAndSystems = BiText("Bones, joints, knees, teeth, nerves, skin dryness & elimination", "हड्डियाँ, जोड़, घुटने, दाँत, तंत्रिकाएँ, त्वचा की शुष्कता और निष्कासन"),
            healthSensitivityThemes = BiText("Joint/muscle stiffness, fatigue, dry skin/hair, slow digestion/constipation, and gradual chronic patterns", "जोड़ों/मांसपेशियों में जकड़न, थकान, शुष्क त्वचा, धीमा पाचन और धीरे-धीरे चलने वाली प्रवृत्तियाँ"),
            constitutionNote = BiText("Represents endurance, structure, cold/dry qualities, and steady discipline", "सहनशक्ति, संरचना, शीत/शुष्क गुण और स्थिर अनुशासन का द्योतक"),
            ownRashis = setOf(9, 10),
            exaltedRashi = 6,
            debilitatedRashi = 0,
            primaryRemedyIds = listOf("calc_fluor", "causticum", "silicea"),
            secondaryRemedyIds = listOf("rhus_tox", "bryonia"),
            upaayPractice = BiText(
                "Follow a humble, consistent daily schedule (warm meals, gentle joint mobility/stretching, warm oil self-massage if suitable); serve elderly or hardworking people with dignity; donate simple warm clothes or sesame/food on Saturdays.",
                "सरल व नियमित दिनचर्या अपनाएँ (गर्म भोजन, हल्का जोड़-व्यायाम); बुजुर्गों व श्रमजीवियों का सम्मान व सहायता करें और शनिवार को सादे गर्म वस्त्र या भोजन/तिल दान करें।"
            ),
            upaayDayAndSymbol = BiText("Saturday · Service · Discipline & warmth", "शनिवार · सेवा · अनुशासन एवं उष्णता"),
            upaayRationale = BiText(
                "Shani is the classical significator of patience, duty, and endurance. Regularity, warmth, gentle movement, and compassionate service traditionally soften feelings of heaviness or restriction.",
                "शनि धैर्य, कर्तव्य और सहनशीलता का पारंपरिक कारक है। नियमितता, उष्णता, हल्का व्यायाम और सेवा-भाव भारीपन व तनाव को कम करने वाला माना जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Particularly helpful during Shani Mahadasha/Antardasha phases to stay steady, protect sleep and mobility, and avoid harsh self-criticism under sustained workloads.",
                "शनि की महादशा/अंतर्दशा में निरंतर कार्यभार के बीच स्थिर रहने, नींद व लचक बनाए रखने और धैर्य रखने में विशेष सहायक माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = RAHU,
            doshaEn = "Vata-like (Chhaya / restlessness & sensitivity)",
            doshaHi = "वात-समान (छाया / चंचलता एवं संवेदनशीलता)",
            organsAndSystems = BiText("Nervous hyper-reactivity, sensory sensitivity, airways & subtle/atypical patterns", "तंत्रिका अति-संवेदनशीलता, इंद्रिय प्रतिक्रिया, श्वसन और असामान्य प्रवृत्तियाँ"),
            healthSensitivityThemes = BiText("Restlessness/anxiety, allergic or environmental sensitivity, sleep-cycle disruption, and varied/fluctuating complaints", "बेचैनी/चिंता, एलर्जी या मौसमी संवेदनशीलता, नींद चक्र में बाधा और बदलते रहने वाले लक्षण"),
            constitutionNote = BiText("Shadow node representing amplification, intensity, and unconventional rhythms", "छाया ग्रह जो तीव्रता, विस्तार और असामान्य लय का प्रतीक है"),
            ownRashis = emptySet(),
            exaltedRashi = 1,
            debilitatedRashi = 7,
            primaryRemedyIds = listOf("arsenicum", "lachesis", "ignatia"),
            secondaryRemedyIds = listOf("arg_nit", "gelsemium"),
            upaayPractice = BiText(
                "Reduce late-night overstimulation (dim screens before bed), keep meals and waking hours simple and predictable, practice quiet grounding meditation/chanting, feed stray birds or animals, and keep your sleeping area uncluttered.",
                "रात में देर तक स्क्रीन से बचें, भोजन व जागने का समय सरल और नियमित रखें, शांत ध्यान या जप करें, पक्षियों/पशुओं को दाना-पानी दें और शयनकक्ष को व्यवस्थित रखें।"
            ),
            upaayDayAndSymbol = BiText("Saturday evening · Grounding · Simplicity", "शनिवार संध्या · स्थिरता · सरलता"),
            upaayRationale = BiText(
                "Because Rahu symbolizes amplification and mental haze in Jyotish, simplicity, decluttering, honest clarity, and grounding routines are classically recommended to restore calm focus.",
                "ज्योतिष में राहु मानसिक भ्रम और विस्तार का प्रतीक है; इसलिए सरलता, स्वच्छता, स्पष्टता और शांत दिनचर्या को स्थिर एकाग्रता के लिए पारंपरिक रूप से सुझाया जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Helps prevent scattered routines and heightened restlessness during Rahu's fast-changing or ambiguous age transitions.",
                "राहु की परिवर्तनशील आयु-अवधियों में बिखरी दिनचर्या और बढ़ी बेचैनी को शांत कर संतुलन बनाने में सहायक माना जाता है।"
            )
        ),
        GrahChikitsaProfile(
            grahId = KETU,
            doshaEn = "Pitta–Vata-like (Chhaya / inwardness & subtlety)",
            doshaHi = "पित्त-वात समान (छाया / अंतर्मुखता एवं सूक्ष्मता)",
            organsAndSystems = BiText("Subtle nervous reserve, immune balance, digestion & psychosomatic rest", "सूक्ष्म तंत्रिका ऊर्जा, प्रतिरक्षा संतुलन, पाचन और मन-शरीर विश्राम"),
            healthSensitivityThemes = BiText("Quiet fatigue/depletion, sudden mild sensitivities, digestive irregularity, and periods of low motivation", "शांत थकान/क्षीणता, अचानक हल्की संवेदनशीलता, पाचन अनियमितता और उत्साह में कमी"),
            constitutionNote = BiText("Shadow node representing introspection, detachment, and deep inner quiet", "छाया ग्रह जो आत्मचिंतन, वैराग्य और गहन आंतरिक शांति का प्रतीक है"),
            ownRashis = emptySet(),
            exaltedRashi = 7,
            debilitatedRashi = 1,
            primaryRemedyIds = listOf("thuja", "acid_phos", "silicea"),
            secondaryRemedyIds = listOf("arsenicum", "phosphorus"),
            upaayPractice = BiText(
                "Set aside peaceful time for silent reflection, prayer, or gentle spiritual study; feed dogs or birds regularly; share blankets or simple food quietly without seeking praise; prioritize steady, nourishing meals.",
                "मौन चिंतन, प्रार्थना या शांत स्वाध्याय के लिए समय निकालें; नियमित रूप से पक्षियों/कुत्तों को भोजन दें; बिना दिखावे के सादा भोजन/कंबल दान करें और पौष्टिक भोजन नियमित लें।"
            ),
            upaayDayAndSymbol = BiText("Tuesday / Thursday · Quiet reflection · Compassion", "मंगलवार / गुरुवार · मौन चिंतन · करुणा"),
            upaayRationale = BiText(
                "Ketu points inward toward clarity and quiet service. Gentle spiritual reflection paired with grounded, regular nourishment classically harmonizes introspective tendencies.",
                "केतु अंतर्मुखता और निस्वार्थ सेवा का सूचक है। शांत आत्मचिंतन के साथ नियमित, पौष्टिक दिनचर्या को पारंपरिक रूप से संतुलनकारी माना जाता है।"
            ),
            upaayAgePeriodBenefit = BiText(
                "Offers gentle structure, emotional warmth, and steady energy during Ketu age periods when detachment or fatigue may feel stronger.",
                "केतु की अवधि में जब वैराग्य या थकान अधिक अनुभव हो, तब यह अभ्यास सहज व्यवस्था, स्नेह और स्थिर ऊर्जा बनाए रखने में सहायक माना जाता है।"
            )
        )
    ).associateBy { it.grahId }

    val REMEDIES: Map<String, HomeoRemedyProfile> = listOf(
        HomeoRemedyProfile(
            "pulsatilla", "Pulsatilla nigricans", "Wind Flower, Pulsatilla pratensis",
            "Classical Materia Medica (Boericke / Kent) · Astro-homeopathy correspondence",
            BiText("Mucous membranes, fluids, cyclic/hormonal rhythm, gentle emotional nature", "श्लेष्मा झिल्ली, तरल संतुलन, चक्रीय लय और कोमल भावनात्मक प्रकृति"),
            BiText("Changeable, sensitive, open-air preferring temperament; traditionally linked with Chandra & Shukra", "परिवर्तनशील, संवेदनशील, खुली हवा पसंद प्रकृति; पारंपरिक रूप से चन्द्र व शुक्र से संबंधित"),
            setOf(CHANDRA, SHUKRA), setOf(3, 6, 11), setOf(4, 7, 12)
        ),
        HomeoRemedyProfile(
            "nat_mur", "Natrum muriaticum", "Chloride of Sodium, Nat-m.",
            "Classical Materia Medica (Kent / Boericke) · Astro-homeopathy correspondence",
            BiText("Fluid balance, headaches, sun/heat sensitivity, reserved emotions, skin", "जल संतुलन, सिरदर्द, धूप की संवेदनशीलता, अंतर्मुखी भावनाएँ और त्वचा"),
            BiText("Composed, self-contained nature holding silent stress; traditionally linked with Surya & Chandra", "संयमित व शांत स्वभाव जो तनाव भीतर रखता है; सूर्य व चन्द्र से संबंधित"),
            setOf(SURYA, CHANDRA), setOf(3, 4, 10), setOf(1, 4, 12)
        ),
        HomeoRemedyProfile(
            "lycopodium", "Lycopodium clavatum", "Club Moss, Lyc.",
            "Classical Materia Medica (Boericke / Kent) · Astro-homeopathy correspondence",
            BiText("Liver, digestive bloating/gas, right-sided affinity, intellectual drive", "यकृत, पाचन/गैस की प्रवृत्ति, दाईं ओर झुकाव और बौद्धिक सक्रियता"),
            BiText("Analytical, conscientious, evening-slump pattern; traditionally linked with Guru & Budh", "विश्लेषणात्मक, कर्तव्यनिष्ठ प्रकृति; गुरु व बुध से संबंधित"),
            setOf(GURU, BUDH), setOf(5, 8, 9), setOf(5, 6, 9)
        ),
        HomeoRemedyProfile(
            "nux_vomica", "Nux vomica", "Poison Nut, Strychnos nux-vomica",
            "Classical Materia Medica (Hahnemann / Boericke) · Astro-homeopathy correspondence",
            BiText("Digestion, liver/stomach, nervous irritability, sleep & stimulant sensitivity", "पाचन, यकृत/आमाशय, तंत्रिका चिड़चिड़ापन, नींद और उत्तेजक संवेदनशीलता"),
            BiText("Driven, busy, overwork-prone temperament; traditionally linked with Mangal & Budh", "महत्वाकांक्षी, व्यस्त व अधिक परिश्रम करने वाली प्रकृति; मंगल व बुध से संबंधित"),
            setOf(MANGAL, BUDH), setOf(0, 5, 7), setOf(5, 6, 10)
        ),
        HomeoRemedyProfile(
            "sepia", "Sepia officinalis", "Inky Juice of Cuttlefish, Sep.",
            "Classical Materia Medica (Hahnemann / Kent) · Astro-homeopathy correspondence",
            BiText("Endocrine/pelvic harmony, venous circulation, fatigue, liver & skin", "अंतःस्रावी/श्रोणि संतुलन, रक्तसंचार, थकान, यकृत और त्वचा"),
            BiText("Overburdened, seeking brisk movement & quiet independence; linked with Shukra & Shani", "कार्यभार से थकी हुई, संतुलन व एकांत चाहने वाली प्रकृति; शुक्र व शनि से संबंधित"),
            setOf(SHUKRA, SHANI), setOf(1, 6, 7), setOf(7, 8, 10)
        ),
        HomeoRemedyProfile(
            "aurum_met", "Aurum metallicum", "Metallic Gold, Aur.",
            "Classical Materia Medica (Boericke) · Astro-homeopathy correspondence",
            BiText("Heart region, vitality, deep sense of duty, vascular & bone affinity", "हृदय क्षेत्र, जीवनी शक्ति, गहरा कर्तव्यभाव, रक्तसंचार और अस्थि"),
            BiText("High-responsibility, earnest, sun-associated metallic archetype; linked with Surya", "उच्च उत्तरदायित्व व गंभीर स्वभाव; पारंपरिक रूप से सूर्य से संबंधित"),
            setOf(SURYA), setOf(4, 9), setOf(1, 4, 10)
        ),
        HomeoRemedyProfile(
            "sulphur", "Sulphur", "Sublimated Brimstone, Sulph.",
            "Classical Materia Medica (Hahnemann / Kent) · Astro-homeopathy correspondence",
            BiText("Skin warmth, venous circulation, metabolic heat, philosophical mind", "त्वचा की उष्णता, रक्तसंचार, चयापचय गर्मी और दार्शनिक मन"),
            BiText("Warm-blooded, active thinker, morning-energy theme; linked with Surya & Guru", "उष्ण प्रकृति, सक्रिय विचारक; सूर्य व गुरु से संबंधित"),
            setOf(SURYA, GURU), setOf(0, 4, 8), setOf(1, 6, 9)
        ),
        HomeoRemedyProfile(
            "calc_carb", "Calcarea carbonica", "Carbonate of Lime, Calc.",
            "Classical Materia Medica (Hahnemann / Kent) · Astro-homeopathy correspondence",
            BiText("Bones, nutrition/assimilation, glands, steady stamina, chilliness", "हड्डियाँ, पोषण/अवशोषण, ग्रंथियाँ, स्थिर ऊर्जा और ठंड संवेदनशीलता"),
            BiText("Dependable, methodical, protective constitution; linked with Chandra & Guru", "विश्वसनीय, व्यवस्थित और सुरक्षात्मक प्रकृति; चन्द्र व गुरु से संबंधित"),
            setOf(CHANDRA, GURU), setOf(1, 3, 11), setOf(2, 4, 6)
        ),
        HomeoRemedyProfile(
            "kali_phos", "Kali phosphoricum", "Phosphate of Potassium, Kali-p.",
            "Biochemic Tissue Salt / Materia Medica (Boericke)",
            BiText("Nervous exhaustion, mental fatigue, sleep recovery, tension headaches", "तंत्रिका थकान, मानसिक श्रम, नींद पुनर्प्राप्ति और तनाव सिरदर्द"),
            BiText("Brain-worker or caregiver fatigue; traditionally linked with Chandra & Budh", "बौद्धिक श्रम या देखभाल से उत्पन्न थकान; चन्द्र व बुध से संबंधित"),
            setOf(CHANDRA, BUDH), setOf(2, 3, 10), setOf(3, 5, 12)
        ),
        HomeoRemedyProfile(
            "ferrum_phos", "Ferrum phosphoricum", "Phosphate of Iron, Ferr-p.",
            "Biochemic Tissue Salt / Materia Medica (Boericke)",
            BiText("Blood oxygenation, early-stage mild heat/flushing, ears & upper airways", "रक्त ऊर्जा, प्रारंभिक हल्की गर्मी, कान और ऊपरी श्वसन मार्ग"),
            BiText("Sensitive, brisk, iron-archetype affinity; traditionally linked with Mangal", "संवेदनशील व सक्रिय, पारंपरिक रूप से मंगल (लौह) से संबंधित"),
            setOf(MANGAL), setOf(0, 4, 7), setOf(1, 3, 6)
        ),
        HomeoRemedyProfile(
            "belladonna", "Belladonna", "Deadly Nightshade, Bell.",
            "Classical Materia Medica (Hahnemann / Boericke) · Astro-homeopathy correspondence",
            BiText("Head, rapid-onset warmth/throbbing, throat, sensory sensitivity", "सिर, अचानक उष्णता/धड़कन, गला और इंद्रिय संवेदनशीलता"),
            BiText("Quick, vigorous, sudden-onset acute theme; linked with Mangal & Surya", "तीव्र व त्वरित प्रतिक्रिया प्रवृत्ति; मंगल व सूर्य से संबंधित"),
            setOf(MANGAL, SURYA), setOf(0, 4), setOf(1, 2, 6)
        ),
        HomeoRemedyProfile(
            "bryonia", "Bryonia alba", "Wild Hops, Bry.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Serous membranes, dryness, joints/muscles preferring stillness, chest", "शुष्कता, विश्राम चाहने वाले जोड़/मांसपेशियाँ और छाती"),
            BiText("Practical, deliberate, prefers quiet & rest when strained; linked with Mangal & Shani", "व्यावहारिक व शांत विश्राम पसंद; मंगल व शनि से संबंधित"),
            setOf(MANGAL, SHANI), setOf(1, 8, 9), setOf(4, 6, 10)
        ),
        HomeoRemedyProfile(
            "gelsemium", "Gelsemium sempervirens", "Yellow Jasmine, Gels.",
            "Classical Materia Medica (Boericke / Kent)",
            BiText("Nervous anticipation, muscular heaviness, occiput/headache, eyelids", "मानसिक आशंका, मांसपेशियों में भारीपन और सिर के पिछले भाग में तनाव"),
            BiText("Quiet apprehension before events/changes; linked with Budh & Rahu", "बदलाव या परीक्षा से पूर्व शांत घबराहट; बुध व राहु से संबंधित"),
            setOf(BUDH, RAHU), setOf(2, 5, 10), setOf(3, 5, 12)
        ),
        HomeoRemedyProfile(
            "arg_nit", "Argentum nitricum", "Silver Nitrate, Arg-n.",
            "Classical Materia Medica (Kent / Boericke)",
            BiText("Nerves, hurried feeling, throat/voice, digestive tension, anticipation", "तंत्रिकाएँ, जल्दबाजी का भाव, गला/वाणी और तनाव-जनित पाचन"),
            BiText("Fast-thinking, imaginative, easily hurried; linked with Budh & Rahu", "तेज़ सोचने वाली व कल्पनाशील प्रकृति; बुध व राहु से संबंधित"),
            setOf(BUDH, RAHU), setOf(2, 5, 8), setOf(2, 3, 5)
        ),
        HomeoRemedyProfile(
            "ignatia", "Ignatia amara", "St. Ignatius Bean, Ign.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Emotional stress, sighing, throat-lump sensation, spasmodic/paradoxical tension", "भावनात्मक तनाव, गहरी साँस, गले में जकड़न और अनियमित तनाव"),
            BiText("Refined, idealistic, sensitive to disappointment; linked with Budh & Rahu", "सौम्य, आदर्शवादी और संवेदनशील; बुध व राहु से संबंधित"),
            setOf(BUDH, RAHU, CHANDRA), setOf(2, 3, 6), setOf(4, 7, 12)
        ),
        HomeoRemedyProfile(
            "chelidonium", "Chelidonium majus", "Greater Celandine, Chel.",
            "Classical Materia Medica (Boericke / Kent)",
            BiText("Liver, biliary/digestive flow, right shoulder-blade & metabolic sluggishness", "यकृत, पित्त/पाचन प्रवाह, दायाँ कंधा और धीमा चयापचय"),
            BiText("Direct, pragmatic, prefers warm food/drinks; classically linked with Guru", "सीधा-सरल, गर्म भोजन पसंद; पारंपरिक रूप से गुरु से संबंधित"),
            setOf(GURU), setOf(5, 8), setOf(5, 6, 9)
        ),
        HomeoRemedyProfile(
            "phosphorus", "Phosphorus", "Phos.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Respiratory tract, nerves, circulation, liver & radiant expressive energy", "श्वसन तंत्र, तंत्रिकाएँ, रक्तसंचार, यकृत और जीवंत ऊर्जा"),
            BiText("Open-hearted, sympathetic, easily drained by overgiving; linked with Guru & Ketu", "खुले हृदय वाली, सहानुभूतिपूर्ण प्रकृति; गुरु व केतु से संबंधित"),
            setOf(GURU, KETU), setOf(2, 8, 11), setOf(3, 4, 9)
        ),
        HomeoRemedyProfile(
            "graphites", "Graphites", "Black Lead / Plumbago, Graph.",
            "Classical Materia Medica (Hahnemann / Boericke)",
            BiText("Skin folds/dryness, nails, sluggish metabolism, digestive fullness", "त्वचा की शुष्कता, नाखून, धीमा चयापचय और पाचन भारीपन"),
            BiText("Steady, cautious, indecisive under pressure; linked with Shukra & Shani", "स्थिर, सतर्क प्रकृति; शुक्र व शनि से संबंधित"),
            setOf(SHUKRA, SHANI), setOf(1, 6, 9), setOf(2, 6, 7)
        ),
        HomeoRemedyProfile(
            "thuja", "Thuja occidentalis", "Arbor Vitae, Thuj.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Skin/mucous sensitivity, urinary comfort, quiet deep-seated chronic patterns", "त्वचा/श्लेष्मा संवेदनशीलता, मूत्र आराम और गहन शांत प्रवृत्तियाँ"),
            BiText("Private, sensitive, fixed-thought archetype; linked with Ketu & Shukra", "निजी, संवेदनशील प्रकृति; केतु व शुक्र से संबंधित"),
            setOf(KETU, SHUKRA), setOf(7, 11), setOf(7, 8, 12)
        ),
        HomeoRemedyProfile(
            "calc_fluor", "Calcarea fluorica", "Fluoride of Lime, Calc-f.",
            "Biochemic Tissue Salt / Materia Medica (Boericke)",
            BiText("Elastic fibers, ligaments, joints, bones, teeth & venous tone", "लचीले ऊतक, स्नायु, जोड़, हड्डियाँ, दाँत और शिरा संतुलन"),
            BiText("Structural-support archetype, conscientious about security; linked with Shani", "संरचना व स्थिरता से जुड़ी प्रकृति; शनि से संबंधित"),
            setOf(SHANI), setOf(1, 9, 10), setOf(2, 10, 11)
        ),
        HomeoRemedyProfile(
            "causticum", "Causticum", "Hahnemann's Tinctura Acris, Caust.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Tendons/joints, voice/larynx, muscular stiffness, nervous resilience", "कंडरा/जोड़, स्वर/गला, मांसपेशीय जकड़न और तंत्रिका शक्ति"),
            BiText("Deeply sympathetic, fairness-minded, dislikes dry cold; linked with Shani", "गहरी सहानुभूति व न्यायप्रिय प्रकृति; शनि से संबंधित"),
            setOf(SHANI), setOf(9, 10), setOf(2, 10, 11)
        ),
        HomeoRemedyProfile(
            "silicea", "Silicea terra", "Pure Flint / Silica, Sil.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Connective tissue, nails/hair, bones, stamina reserve, chilliness", "संयोजी ऊतक, नाखून/बाल, हड्डियाँ, ऊर्जा संचय और ठंड संवेदनशीलता"),
            BiText("Gentle yet determined, refined, slow-recovery theme; linked with Shani & Ketu", "कोमल किंतु दृढ़ प्रकृति; शनि व केतु से संबंधित"),
            setOf(SHANI, KETU), setOf(5, 9, 11), setOf(6, 8, 10)
        ),
        HomeoRemedyProfile(
            "rhus_tox", "Rhus toxicodendron", "Poison Ivy, Rhus-t.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Fibrous joints, muscles, back stiffness eased by gentle warmth/motion", "जोड़, मांसपेशियाँ और कमर की जकड़न जो हल्की गर्मी/गति से सहज हो"),
            BiText("Restless, active, damp-weather sensitivity; linked with Shani & Mangal", "सक्रिय, नम मौसम के प्रति संवेदनशील; शनि व मंगल से संबंधित"),
            setOf(SHANI, MANGAL), setOf(0, 8, 9), setOf(3, 9, 10, 11)
        ),
        HomeoRemedyProfile(
            "arsenicum", "Arsenicum album", "Arsenious Acid, Ars.",
            "Classical Materia Medica (Hahnemann / Kent)",
            BiText("Airways, stomach, skin, chilly restlessness & meticulous orderliness", "श्वसन मार्ग, आमाशय, त्वचा, ठंड के साथ बेचैनी और व्यवस्थित स्वभाव"),
            BiText("Orderly, vigilant, sensitive to midnight fatigue; linked with Rahu & Shani", "व्यवस्थित व सतर्क, थकान में बेचैन; राहु व शनि से संबंधित"),
            setOf(RAHU, SHANI), setOf(5, 10), setOf(4, 6, 8, 12)
        ),
        HomeoRemedyProfile(
            "lachesis", "Lachesis muta", "Bushmaster, Lach.",
            "Classical Materia Medica (Kent / Boericke)",
            BiText("Circulation, left-sided affinity, throat, hormonal transition & intense warmth", "रक्तसंचार, बाईं ओर झुकाव, गला, हार्मोनल बदलाव और तीव्र उष्णता"),
            BiText("Expressive, intense, heat-sensitive archetype; linked with Rahu & Mangal", "अभिव्यक्तिपूर्ण, तीव्र व गर्मी संवेदनशील; राहु व मंगल से संबंधित"),
            setOf(RAHU, MANGAL), setOf(7, 10), setOf(2, 8, 11)
        ),
        HomeoRemedyProfile(
            "acid_phos", "Acidum phosphoricum", "Phosphoric Acid, Ph-ac.",
            "Classical Materia Medica (Hahnemann / Boericke)",
            BiText("Quiet nervous/emotional depletion, recovery after long strain, hair & fluids", "शांत मानसिक/भावनात्मक थकान, लंबे तनाव के बाद पुनर्प्राप्ति"),
            BiText("Mild, weary, introspective after prolonged effort; linked with Ketu & Chandra", "लंबे परिश्रम या तनाव के बाद शांत थकान; केतु व चन्द्र से संबंधित"),
            setOf(KETU, CHANDRA), setOf(3, 7, 11), setOf(8, 12)
        )
    ).associateBy { it.id }

    fun grah(id: String): GrahChikitsaProfile? = GRAH_PROFILES[id]
    fun bhav(num: Int): BhavHealthTheme? = BHAV_THEMES[num]
    fun rashiTheme(idx: Int): BiText = RASHI_THEMES[((idx % 12) + 12) % 12] ?: BiText("", "")

    fun dignity(grahId: String, rashiIndex: Int): PlanetaryDignity {
        val p = GRAH_PROFILES[grahId] ?: return PlanetaryDignity.NEUTRAL
        val norm = ((rashiIndex % 12) + 12) % 12
        return when {
            norm == p.exaltedRashi -> PlanetaryDignity.EXALTED
            norm in p.ownRashis -> PlanetaryDignity.OWN_SIGN
            norm == p.debilitatedRashi -> PlanetaryDignity.DEBILITATED
            else -> PlanetaryDignity.NEUTRAL
        }
    }
}
