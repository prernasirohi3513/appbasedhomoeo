package com.example.astrology

import com.example.i18n.AppLanguage
import java.util.Locale
import kotlin.math.floor

data class RashiMeta(
    val index: Int, // 0..11
    val number: Int, // 1..12
    val sanskrit: String,
    val english: String,
    val hindi: String,
    val abbrEn: String,
    val lordId: String
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "$sanskrit ($english)"
        AppLanguage.HI -> "$hindi ($sanskrit)"
    }

    fun shortLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> sanskrit
        AppLanguage.HI -> hindi
    }
}

data class GrahMeta(
    val id: String,
    val sanskrit: String,
    val english: String,
    val hindi: String,
    val abbrEn: String,
    val abbrHi: String
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "$sanskrit ($english)"
        AppLanguage.HI -> "$hindi ($sanskrit)"
    }

    fun shortLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> sanskrit
        AppLanguage.HI -> hindi
    }

    fun chartAbbr(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> abbrEn
        AppLanguage.HI -> abbrHi
    }
}

data class NakshatraMeta(
    val index: Int, // 0..26
    val nameEn: String,
    val nameHi: String,
    val lordId: String
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> nameEn
        AppLanguage.HI -> "$nameHi ($nameEn)"
    }
}

data class VimshottariLord(
    val lordId: String,
    val years: Int
)

object VedicConstants {
    const val LAGNA = "LAGNA"
    const val SURYA = "SURYA"
    const val CHANDRA = "CHANDRA"
    const val MANGAL = "MANGAL"
    const val BUDH = "BUDH"
    const val GURU = "GURU"
    const val SHUKRA = "SHUKRA"
    const val SHANI = "SHANI"
    const val RAHU = "RAHU"
    const val KETU = "KETU"

    const val NAKSHATRA_SPAN_DEG = 360.0 / 27.0 // 13° 20'
    const val PADA_SPAN_DEG = 360.0 / 108.0 // 3° 20'

    val GRAHA_ORDER = listOf(SURYA, CHANDRA, MANGAL, BUDH, GURU, SHUKRA, SHANI, RAHU, KETU)

    val GRAHAS: Map<String, GrahMeta> = listOf(
        GrahMeta(LAGNA, "Lagna", "Ascendant", "लग्न", "Lg", "ल"),
        GrahMeta(SURYA, "Surya", "Sun", "सूर्य", "Su", "सू"),
        GrahMeta(CHANDRA, "Chandra", "Moon", "चन्द्र", "Mo", "च"),
        GrahMeta(MANGAL, "Mangal", "Mars", "मंगल", "Ma", "मं"),
        GrahMeta(BUDH, "Budh", "Mercury", "बुध", "Me", "बु"),
        GrahMeta(GURU, "Guru", "Jupiter", "गुरु", "Ju", "गु"),
        GrahMeta(SHUKRA, "Shukra", "Venus", "शुक्र", "Ve", "शु"),
        GrahMeta(SHANI, "Shani", "Saturn", "शनि", "Sa", "श"),
        GrahMeta(RAHU, "Rahu", "North Node", "राहु", "Ra", "रा"),
        GrahMeta(KETU, "Ketu", "South Node", "केतु", "Ke", "के")
    ).associateBy { it.id }

    fun grah(id: String): GrahMeta = GRAHAS[id] ?: GrahMeta(id, id, id, id, id.take(2), id.take(2))

    val RASHIS: List<RashiMeta> = listOf(
        RashiMeta(0, 1, "Mesha", "Aries", "मेष", "Ari", MANGAL),
        RashiMeta(1, 2, "Vrishabha", "Taurus", "वृषभ", "Tau", SHUKRA),
        RashiMeta(2, 3, "Mithuna", "Gemini", "मिथुन", "Gem", BUDH),
        RashiMeta(3, 4, "Karka", "Cancer", "कर्क", "Can", CHANDRA),
        RashiMeta(4, 5, "Simha", "Leo", "सिंह", "Leo", SURYA),
        RashiMeta(5, 6, "Kanya", "Virgo", "कन्या", "Vir", BUDH),
        RashiMeta(6, 7, "Tula", "Libra", "तुला", "Lib", SHUKRA),
        RashiMeta(7, 8, "Vrishchika", "Scorpio", "वृश्चिक", "Sco", MANGAL),
        RashiMeta(8, 9, "Dhanu", "Sagittarius", "धनु", "Sag", GURU),
        RashiMeta(9, 10, "Makara", "Capricorn", "मकर", "Cap", SHANI),
        RashiMeta(10, 11, "Kumbha", "Aquarius", "कुंभ", "Aqu", SHANI),
        RashiMeta(11, 12, "Meena", "Pisces", "मीन", "Pis", GURU)
    )

    fun rashi(index: Int): RashiMeta = RASHIS[((index % 12) + 12) % 12]

    val VIMSHOTTARI_CYCLE: List<VimshottariLord> = listOf(
        VimshottariLord(KETU, 7),
        VimshottariLord(SHUKRA, 20),
        VimshottariLord(SURYA, 6),
        VimshottariLord(CHANDRA, 10),
        VimshottariLord(MANGAL, 7),
        VimshottariLord(RAHU, 18),
        VimshottariLord(GURU, 16),
        VimshottariLord(SHANI, 19),
        VimshottariLord(BUDH, 17)
    )

    val NAKSHATRAS: List<NakshatraMeta> = listOf(
        NakshatraMeta(0, "Ashwini", "अश्विनी", KETU),
        NakshatraMeta(1, "Bharani", "भरणी", SHUKRA),
        NakshatraMeta(2, "Krittika", "कृत्तिका", SURYA),
        NakshatraMeta(3, "Rohini", "रोहिणी", CHANDRA),
        NakshatraMeta(4, "Mrigashira", "मृगशिरा", MANGAL),
        NakshatraMeta(5, "Ardra", "आर्द्रा", RAHU),
        NakshatraMeta(6, "Punarvasu", "पुनर्वसु", GURU),
        NakshatraMeta(7, "Pushya", "पुष्य", SHANI),
        NakshatraMeta(8, "Ashlesha", "आश्लेषा", BUDH),
        NakshatraMeta(9, "Magha", "मघा", KETU),
        NakshatraMeta(10, "Purva Phalguni", "पूर्वा फाल्गुनी", SHUKRA),
        NakshatraMeta(11, "Uttara Phalguni", "उत्तरा फाल्गुनी", SURYA),
        NakshatraMeta(12, "Hasta", "हस्त", CHANDRA),
        NakshatraMeta(13, "Chitra", "चित्रा", MANGAL),
        NakshatraMeta(14, "Swati", "स्वाती", RAHU),
        NakshatraMeta(15, "Vishakha", "विशाखा", GURU),
        NakshatraMeta(16, "Anuradha", "अनुराधा", SHANI),
        NakshatraMeta(17, "Jyeshtha", "ज्येष्ठा", BUDH),
        NakshatraMeta(18, "Mula", "मूल", KETU),
        NakshatraMeta(19, "Purva Ashadha", "पूर्वाषाढ़ा", SHUKRA),
        NakshatraMeta(20, "Uttara Ashadha", "उत्तराषाढ़ा", SURYA),
        NakshatraMeta(21, "Shravana", "श्रवण", CHANDRA),
        NakshatraMeta(22, "Dhanishta", "धनिष्ठा", MANGAL),
        NakshatraMeta(23, "Shatabhisha", "शतभिषा", RAHU),
        NakshatraMeta(24, "Purva Bhadrapada", "पूर्वा भाद्रपद", GURU),
        NakshatraMeta(25, "Uttara Bhadrapada", "उत्तरा भाद्रपद", SHANI),
        NakshatraMeta(26, "Revati", "रेवती", BUDH)
    )

    fun nakshatra(index: Int): NakshatraMeta = NAKSHATRAS[((index % 27) + 27) % 27]

    fun normalize360(deg: Double): Double {
        val m = deg % 360.0
        return if (m < 0.0) m + 360.0 else if (m == 360.0) 0.0 else m
    }

    fun formatDms(degInput: Double): String {
        val degNorm = if (degInput < 0.0) 0.0 else degInput
        var totalSeconds = kotlin.math.round(degNorm * 3600.0).toLong()
        val d = totalSeconds / 3600
        totalSeconds %= 3600
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d° %02d' %02d\"", d, m, s)
    }

    fun formatBalanceYears(years: Double): String {
        val totalDays = kotlin.math.round(years * 365.2425).toLong().coerceAtLeast(0L)
        val y = totalDays / 365
        val remAfterY = totalDays % 365
        val m = remAfterY / 30
        val d = remAfterY % 30
        return "${y}y ${m}m ${d}d"
    }

    fun rashiIndexOf(siderealLon: Double): Int = floor(normalize360(siderealLon) / 30.0).toInt().coerceIn(0, 11)

    fun nakshatraIndexOf(siderealLon: Double): Int =
        floor(normalize360(siderealLon) / NAKSHATRA_SPAN_DEG).toInt().coerceIn(0, 26)

    fun padaOf(siderealLon: Double): Int =
        (floor((normalize360(siderealLon) % NAKSHATRA_SPAN_DEG) / PADA_SPAN_DEG).toInt() + 1).coerceIn(1, 4)
}
