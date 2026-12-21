package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CaseRecord(
    val id: String,
    val caseCode: String,
    val patientName: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val isDemo: Boolean = false
)

enum class Provenance(val en: String, val hi: String) {
    PATIENT_REPORTED("Patient reported", "रोगी द्वारा बताया गया"),
    PRACTITIONER_OBSERVED("Practitioner observed", "चिकित्सक द्वारा देखा गया"),
    DOCUMENTED_IN_REPORT("Documented in report", "रिपोर्ट में दर्ज")
}

@JsonClass(generateAdapter = true)
data class ClinicalVisit(
    val id: String,
    val caseId: String,
    val visitNumber: Int,
    val visitDate: String, // YYYY-MM-DD
    val visitLabel: String = "",
    val chiefConcern: String = "",
    val chiefConcernProvenance: Provenance = Provenance.PATIENT_REPORTED,
    val onsetDurationCourse: String = "",
    val medicalHistory: String = "",
    val currentMedicines: String = "",
    val allergies: String = "",
    val historyProvenance: Provenance = Provenance.PATIENT_REPORTED,
    val physicalPresentation: String = "",
    val examinationFindings: String = "",
    val availableReports: String = "",
    val physicalProvenance: Provenance = Provenance.PRACTITIONER_OBSERVED,
    /** Strictly patient-reported mental/emotional presentation; never inferred from birth chart. */
    val mentalEmotionalPresentation: String = "",
    val practitionerAssessment: String = "",
    val referrals: String = "",
    val followUpPlan: String = "",
    val nextFollowUpDate: String = "", // optional YYYY-MM-DD
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

enum class TimeAccuracy(val en: String, val hi: String) {
    EXACT("Exact", "सटीक"),
    APPROXIMATE("Approximate", "अनुमानित"),
    UNKNOWN("Unknown", "अज्ञात")
}

enum class AyanamsaType(val en: String, val hi: String, val description: String) {
    LAHIRI_CHITRAPAKSHA(
        "Lahiri (Chitrapaksha)",
        "लाहिड़ी (चित्रापक्ष)",
        "Indian Astronomical Ephemeris / Swiss Ephemeris baseline (23°51'25.5\" mean at J2000.0 + nutation Δψ)."
    ),
    TRUE_CHITRA(
        "True Chitra (Spica 180°)",
        "सत्य चित्रा (स्पाइका 180°)",
        "Anchors α Virginis (Spica) with proper motion and true-of-date precession/nutation at 180°00'00\"."
    ),
    KP_NEW(
        "KP (Krishnamurti)",
        "के.पी. (कृष्णमूर्ति)",
        "Krishnamurti baseline (23°51'18\" at J2000.0 minus 6'00\" ≈ 23°45'18\" mean + precession + Δψ)."
    ),
    RAMAN(
        "B.V. Raman",
        "बी.वी. रमन",
        "B.V. Raman baseline (21°00'55\" at 1900.0 + 50.2388\"/yr precession)."
    )
}

enum class HouseConvention(val en: String, val hi: String) {
    WHOLE_SIGN("Whole Sign (Rashi = Bhav)", "संपूर्ण राशि (राशि = भाव)"),
    EQUAL_HOUSE("Equal House (from Lagna)", "समान भाव (लग्न से)"),
    SRIPATI("Sripati (Bhava Chalit)", "श्रीपति (भाव चलित)")
}

enum class NodeMode(val en: String, val hi: String) {
    MEAN("Mean Node (Madhyam)", "मध्यम राहू-केतु"),
    TRUE("True Node (Spashta)", "स्पष्ट राहू-केतु")
}

enum class DashaYearMode(val en: String, val hi: String, val daysPerYear: Double) {
    GREGORIAN_365_2425("Solar / Gregorian (365.2425 d)", "सौर / ग्रेगोरियन (365.2425 दिन)", 365.2425),
    JULIAN_365_25("Julian (365.25 d)", "जूलियन (365.25 दिन)", 365.25),
    SAVANA_360("Savana (360 d)", "सावन (360 दिन)", 360.0)
}

@JsonClass(generateAdapter = true)
data class BirthDetails(
    val dateOfBirth: String, // YYYY-MM-DD
    val localTime: String = "", // HH:mm or HH:mm:ss; ignored when UNKNOWN
    val timeAccuracy: TimeAccuracy = TimeAccuracy.EXACT,
    val uncertaintyMinutes: Int = 30, // used only when APPROXIMATE
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val locationConfirmed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CalculationSettings(
    val ayanamsa: AyanamsaType = AyanamsaType.LAHIRI_CHITRAPAKSHA,
    val houseConvention: HouseConvention = HouseConvention.WHOLE_SIGN,
    val nodeMode: NodeMode = NodeMode.MEAN,
    val dashaYearMode: DashaYearMode = DashaYearMode.GREGORIAN_365_2425
)

@JsonClass(generateAdapter = true)
data class GrahPosition(
    val id: String, // LAGNA, SURYA, CHANDRA, MANGAL, BUDH, GURU, SHUKRA, SHANI, RAHU, KETU
    val siderealLongitude: Double,
    val tropicalLongitude: Double,
    val rashiIndex: Int, // 0..11
    val degreeInRashi: Double, // 0..<30
    val dmsInRashi: String,
    val bhav: Int?, // 1..12; null if undetermined
    val nakshatraIndex: Int, // 0..26
    val pada: Int, // 1..4
    val isRetrograde: Boolean,
    val speedDegPerDay: Double?
)

@JsonClass(generateAdapter = true)
data class UnknownTimeGrahRange(
    val id: String,
    val startSiderealLongitude: Double,
    val endSiderealLongitude: Double,
    val startRashiIndex: Int,
    val endRashiIndex: Int,
    val startDms: String,
    val endDms: String,
    val startNakshatraIndex: Int,
    val endNakshatraIndex: Int,
    val rashiChangesDuringDay: Boolean,
    val nakshatraChangesDuringDay: Boolean,
    val isRetrograde: Boolean
)

@JsonClass(generateAdapter = true)
data class BhavInfo(
    val bhavNumber: Int, // 1..12
    val rashiIndex: Int, // 0..11
    val cuspStartDeg: Double,
    val cuspMidDeg: Double,
    val cuspEndDeg: Double,
    val lordId: String,
    val occupantIds: List<String>
)

@JsonClass(generateAdapter = true)
data class AntardashaPeriod(
    val lordId: String,
    val startDate: String, // YYYY-MM-DD (clipped to birth if before birth)
    val endDate: String,
    val endedBeforeBirth: Boolean = false,
    val startsAtBirth: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MahadashaPeriod(
    val lordId: String,
    val startDate: String,
    val endDate: String,
    val years: Int,
    val antardashas: List<AntardashaPeriod>
)

@JsonClass(generateAdapter = true)
data class DashaTimeline(
    val startingNakshatraIndex: Int,
    val startingLordId: String,
    val balanceRemainingFraction: Double,
    val balanceSummary: String,
    val mahadashas: List<MahadashaPeriod>
)

@JsonClass(generateAdapter = true)
data class ApproximateDriftCheck(
    val windowMinutes: Int,
    val lagnaRashiChanges: Boolean,
    val lagnaRashiRange: String,
    val moonRashiChanges: Boolean,
    val moonNakshatraChanges: Boolean,
    val moonNakshatraRange: String
)

@JsonClass(generateAdapter = true)
data class ComputedChart(
    val engineName: String,
    val calculatedAtUtc: String,
    val resolvedUtcInstant: String,
    val resolvedUtcOffset: String,
    val julianDayUt: Double?,
    val ayanamsaDegrees: Double,
    val ayanamsaDms: String,
    val trueObliquityDeg: Double?,
    val timeAccuracy: TimeAccuracy,
    val lagna: GrahPosition?,
    val mcSiderealLongitude: Double?,
    val grahas: List<GrahPosition>, // empty when UNKNOWN
    val unknownTimeRanges: List<UnknownTimeGrahRange>, // populated when UNKNOWN
    val bhavs: List<BhavInfo>, // empty when UNKNOWN
    val dasha: DashaTimeline?, // null when UNKNOWN
    val unknownTimePossibleNakshatras: List<Int>,
    val approximateDriftCheck: ApproximateDriftCheck?,
    val highLatitudeWarning: Boolean = false,
    val uncertaintyNotes: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChartVersion(
    val id: String,
    val caseId: String,
    val versionNumber: Int,
    val linkedVisitId: String? = null,
    val versionNote: String = "",
    val birthDetails: BirthDetails,
    val settings: CalculationSettings,
    val computed: ComputedChart,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class ChartFactRef(
    val id: String,
    val chartVersionNumber: Int,
    val category: String, // e.g. "Placement", "Dasha", "Bhav", "Lagna"
    val factText: String,
    val copiedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class DatedObservation(
    val id: String,
    val dateOrPeriod: String,
    val patientReportedExperience: String,
    val linkedDashaTag: String = "",
    val notes: String = "",
    val createdAtMillis: Long
)

enum class VerificationStatus(val en: String, val hi: String) {
    UNVERIFIED("Unverified", "असत्यापित"),
    VERIFIED_FROM_SOURCE("Verified from source", "स्रोत से सत्यापित"),
    ORAL_TRADITION("Oral tradition", "मौखिक परंपरा")
}

@JsonClass(generateAdapter = true)
data class UpaayEntry(
    val id: String,
    val practice: String,
    val reasonForNoting: String = "",
    val sourceText: String = "",
    val edition: String = "",
    val chapterOrVerse: String = "",
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val notedDate: String,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class JyotishNotesRecord(
    val caseId: String,
    val bhavGrahDashaObservations: String = "",
    val lifeThemeFamily: String = "",
    val lifeThemeEducation: String = "",
    val lifeThemeWork: String = "",
    val lifeThemeRelationships: String = "",
    val lifeThemePersonalHabits: String = "",
    val traditionalInterpretation: String = "",
    val alternativeInterpretations: String = "",
    val chartFactRefs: List<ChartFactRef> = emptyList(),
    val datedObservations: List<DatedObservation> = emptyList(),
    val upaayEntries: List<UpaayEntry> = emptyList(),
    val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ReferenceEntry(
    val id: String,
    val remedyName: String,
    val synonyms: String = "",
    val textTitle: String,
    val edition: String = "",
    val chapterOrPage: String = "",
    val contentNotes: String = "",
    val isBuiltInSample: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class CaseReferenceBookmark(
    val id: String,
    val caseId: String,
    val referenceId: String,
    val createdAtMillis: Long
)

enum class TreatmentStatus(val en: String, val hi: String) {
    DRAFT("Draft", "प्रारूप"),
    FINALISED("Finalised", "अंतिम"),
    AMENDED("Amended", "संशोधित"),
    DISCONTINUED("Discontinued", "बंद किया गया")
}

@JsonClass(generateAdapter = true)
data class TreatmentRecord(
    val id: String,
    val caseId: String,
    val seriesId: String, // groups original + amended versions
    val versionNumber: Int,
    val previousVersionId: String? = null,
    val linkedVisitId: String? = null,
    val visitDate: String,
    val decisionDate: String,
    val remedyOrProductName: String,
    val potency: String = "",
    val dose: String = "",
    val route: String = "",
    val frequency: String = "",
    val duration: String = "",
    val instructions: String = "",
    val clinicalRationale: String = "",
    val monitoringPlan: String = "",
    val referral: String = "",
    val followUp: String = "",
    val status: TreatmentStatus = TreatmentStatus.DRAFT,
    val finalisedBy: String? = null,
    val finalisedAtMillis: Long? = null,
    val amendmentReason: String? = null,
    val statusNote: String? = null,
    val statusChangedAtMillis: Long? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtUtc: String,
    val cases: List<CaseRecord>,
    val visits: List<ClinicalVisit>,
    val charts: List<ChartVersion>,
    val jyotishNotes: List<JyotishNotesRecord>,
    val treatments: List<TreatmentRecord>,
    val references: List<ReferenceEntry>,
    val bookmarks: List<CaseReferenceBookmark>
)
