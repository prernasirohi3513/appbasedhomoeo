package com.example.data

import com.example.astrology.VedicAstrologyEngine
import com.example.astrology.VedicConstants
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.DatedObservation
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.Provenance
import com.example.domain.model.ReferenceEntry
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.UpaayEntry
import com.example.domain.model.VerificationStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Seeds one clearly marked FICTIONAL demonstration case and minimal historical bibliographic
 * index entries on first vault creation. Contains zero prescribing rules or remedy-symptom mappings.
 */
object DemoDataSeeder {
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    suspend fun seedIfEmpty(repository: CaseDeskRepository) {
        val snap = repository.reloadIfUnlocked()
        if (snap.cases.isNotEmpty() || snap.references.isNotEmpty()) return

        val today = LocalDate.now()
        val firstVisitDate = today.minusDays(28).format(fmt)
        val secondVisitDate = today.minusDays(3).format(fmt)
        val nextFollowUp = today.plusDays(11).format(fmt)
        val now = System.currentTimeMillis()

        // 1. Minimal historical bibliographic reference index (no clinical dosing or symptom-matching)
        val refs = listOf(
            ReferenceEntry(
                id = UUID.randomUUID().toString(),
                remedyName = "Pulsatilla nigricans",
                synonyms = "Wind Flower, Pulsatilla pratensis",
                textTitle = "Pocket Manual of Homoeopathic Materia Medica (index placeholder)",
                edition = "9th Ed. (1927, public-domain bibliography)",
                chapterOrPage = "Entry: Pulsatilla — add your own excerpts/notes here",
                contentNotes = "Bibliographic placeholder only. Add your own lawfully held study notes and page references.",
                isBuiltInSample = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ReferenceEntry(
                id = UUID.randomUUID().toString(),
                remedyName = "Natrum muriaticum",
                synonyms = "Chloride of Sodium, Nat-m.",
                textTitle = "Lectures on Homoeopathic Materia Medica (index placeholder)",
                edition = "2nd Ed. (1911, public-domain bibliography)",
                chapterOrPage = "Entry: Natrum muriaticum",
                contentNotes = "Bibliographic placeholder only. Open intentionally to consult or annotate with your own verified text excerpts.",
                isBuiltInSample = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ReferenceEntry(
                id = UUID.randomUUID().toString(),
                remedyName = "Lycopodium clavatum",
                synonyms = "Club Moss, Lyc.",
                textTitle = "Pocket Manual of Homoeopathic Materia Medica (index placeholder)",
                edition = "9th Ed. (1927)",
                chapterOrPage = "Entry: Lycopodium",
                contentNotes = "",
                isBuiltInSample = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ReferenceEntry(
                id = UUID.randomUUID().toString(),
                remedyName = "Nux vomica",
                synonyms = "Poison Nut, Strychnos nux-vomica",
                textTitle = "Materia Medica Pura (index placeholder)",
                edition = "Historical public-domain bibliography",
                chapterOrPage = "Entry: Nux vomica",
                contentNotes = "",
                isBuiltInSample = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ReferenceEntry(
                id = UUID.randomUUID().toString(),
                remedyName = "Sepia officinalis",
                synonyms = "Inky Juice of Cuttlefish",
                textTitle = "Chronic Diseases / Materia Medica index",
                edition = "Historical bibliography",
                chapterOrPage = "Entry: Sepia",
                contentNotes = "",
                isBuiltInSample = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ReferenceEntry(
                id = UUID.randomUUID().toString(),
                remedyName = "Organon — Case Taking",
                synonyms = "Aphorisms 83–104",
                textTitle = "Organon of Medicine (S. Hahnemann)",
                edition = "6th Ed.",
                chapterOrPage = "§§ 83–104 (Examination of the patient)",
                contentNotes = "Personal index stub. Record your own commentary on observing and recording patient statements without bias.",
                isBuiltInSample = true,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        refs.forEach { repository.saveReferenceEntry(it) }

        // 2. One clearly tagged FICTIONAL demonstration case
        val demoCase = repository.createCase(
            caseCode = "DEMO-2026-001",
            patientName = "Meera Deshmukh (Fictional)",
            isDemo = true
        )

        val visit1 = repository.addClinicalVisit(
            ClinicalVisit(
                id = "",
                caseId = demoCase.id,
                visitNumber = 1,
                visitDate = firstVisitDate,
                visitLabel = "Initial Intake (Demo)",
                chiefConcern = "Intermittent evening frontal headache and disrupted sleep over the past 4 months.",
                chiefConcernProvenance = Provenance.PATIENT_REPORTED,
                onsetDurationCourse = "Gradual onset ~4 months ago; occurs 2–3 evenings per week, mostly after long desk work.",
                medicalHistory = "No known chronic illness reported. Seasonal mild rhinitis in spring.",
                currentMedicines = "Occasional over-the-counter analgesic as needed (patient reported).",
                allergies = "No known drug allergies reported.",
                historyProvenance = Provenance.PATIENT_REPORTED,
                physicalPresentation = "Calm, attentive posture; afebrile.",
                examinationFindings = "BP 118/76 mmHg seated, pulse 72/min regular.",
                availableReports = "", // Intentionally left blank to show blank fields stay blank
                physicalProvenance = Provenance.PRACTITIONER_OBSERVED,
                mentalEmotionalPresentation = "Reports feeling mentally fatigued after late-evening deadlines and worrying about sleep onset.",
                practitionerAssessment = "Fictional demo entry. Keep headache diary and evaluate sleep hygiene; rule out refractive strain if persistent.",
                referrals = "",
                followUpPlan = "Review in 4 weeks with sleep and headache log.",
                nextFollowUpDate = secondVisitDate,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )

        val visit2 = repository.addClinicalVisit(
            ClinicalVisit(
                id = "",
                caseId = demoCase.id,
                visitNumber = 2,
                visitDate = secondVisitDate,
                visitLabel = "Follow-up #1 (Demo)",
                chiefConcern = "Headache frequency reduced to once in the past 2 weeks; sleep onset still variable.",
                chiefConcernProvenance = Provenance.PATIENT_REPORTED,
                onsetDurationCourse = "Gradual improvement reported alongside earlier evening screen cut-off.",
                medicalHistory = "",
                currentMedicines = "",
                allergies = "",
                historyProvenance = Provenance.PATIENT_REPORTED,
                physicalPresentation = "",
                examinationFindings = "BP 116/74 mmHg seated.",
                availableReports = "Basic optometry check: no prescription change needed (summary slip reviewed).",
                physicalProvenance = Provenance.DOCUMENTED_IN_REPORT,
                mentalEmotionalPresentation = "Reports feeling steadier during workdays.",
                practitionerAssessment = "Fictional demo follow-up note. Continue conservative observation and reassess in 2 weeks.",
                referrals = "",
                followUpPlan = "Check-in visit in ~2 weeks; revisit sooner if headaches worsen or new symptoms appear.",
                nextFollowUpDate = nextFollowUp,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )

        // 3. Real astronomically calculated chart for fictional birth details
        val birth = BirthDetails(
            dateOfBirth = "1989-07-14",
            localTime = "06:42:00",
            timeAccuracy = TimeAccuracy.EXACT,
            locationName = "Jaipur, Rajasthan, India",
            latitude = 26.9124,
            longitude = 75.7873,
            timeZoneId = "Asia/Kolkata",
            locationConfirmed = true
        )
        val chart = repository.calculateAndSaveNewChartVersion(
            caseId = demoCase.id,
            birthDetails = birth,
            settings = CalculationSettings(),
            linkedVisitId = visit1.id,
            versionNote = "Initial fictional birth details (from demo family note)"
        )

        // 4. Separate Jyotish notes with copied calculated fact & optional upaay
        val lagna = chart.computed.lagna
        val moon = chart.computed.grahas.firstOrNull { it.id == VedicConstants.CHANDRA }
        val activeDasha = VedicAstrologyEngine.findActiveDasha(chart.computed.dasha, today)

        repository.saveJyotishNotes(
            JyotishNotesRecord(
                caseId = demoCase.id,
                bhavGrahDashaObservations = "Fictional sample practitioner note: reviewed D1 Lagna, Chandra placement, and active Vimshottari period alongside routine life context.",
                lifeThemeFamily = "Close-knit household; prefers quiet evenings.",
                lifeThemeEducation = "Completed postgraduate study (fictional).",
                lifeThemeWork = "Structured desk-based role with periodic deadlines.",
                lifeThemeRelationships = "",
                lifeThemePersonalHabits = "Tends to over-extend working hours late at night.",
                traditionalInterpretation = "Practitioner's own classical reading recorded here independently of clinical notes.",
                alternativeInterpretations = "Also note alternative reading if Lagna is considered near boundary; review again only if birth time changes.",
                updatedAtMillis = now
            )
        )
        if (lagna != null) {
            repository.appendChartFactRef(
                caseId = demoCase.id,
                chartVersionNumber = chart.versionNumber,
                category = "Lagna",
                factText = "Lagna: ${VedicConstants.rashi(lagna.rashiIndex).sanskrit} ${lagna.dmsInRashi} • ${VedicConstants.nakshatra(lagna.nakshatraIndex).nameEn} Pada ${lagna.pada}"
            )
        }
        if (moon != null) {
            repository.appendChartFactRef(
                caseId = demoCase.id,
                chartVersionNumber = chart.versionNumber,
                category = "Placement",
                factText = "Chandra: ${VedicConstants.rashi(moon.rashiIndex).sanskrit} ${moon.dmsInRashi} • Bhav ${moon.bhav} • ${VedicConstants.nakshatra(moon.nakshatraIndex).nameEn} Pada ${moon.pada}"
            )
        }
        if (activeDasha != null) {
            val mdName = VedicConstants.grah(activeDasha.first.lordId).sanskrit
            val adName = activeDasha.second?.let { VedicConstants.grah(it.lordId).sanskrit } ?: "—"
            val range = activeDasha.second?.let { "${it.startDate} to ${it.endDate}" }
                ?: "${activeDasha.first.startDate} to ${activeDasha.first.endDate}"
            repository.appendChartFactRef(
                caseId = demoCase.id,
                chartVersionNumber = chart.versionNumber,
                category = "Dasha",
                factText = "Active Vimshottari: $mdName MD / $adName AD ($range)"
            )
            repository.addDatedObservation(
                caseId = demoCase.id,
                DatedObservation(
                    id = UUID.randomUUID().toString(),
                    dateOrPeriod = firstVisitDate,
                    patientReportedExperience = "Increased workplace workload and late-night schedule reported (fictional demo).",
                    linkedDashaTag = "$mdName MD / $adName AD",
                    notes = "Recorded strictly as a dated co-occurrence observation, not causation.",
                    createdAtMillis = now
                )
            )
        }

        repository.addUpaayEntry(
            caseId = demoCase.id,
            UpaayEntry(
                id = UUID.randomUUID().toString(),
                practice = "Quiet evening dhyana / gratitude reflection before rest (traditional cultural practice — demo).",
                reasonForNoting = "Patient expressed personal interest in traditional reflective routine.",
                sourceText = "Practitioner personal journal note",
                edition = "",
                chapterOrVerse = "",
                verificationStatus = VerificationStatus.ORAL_TRADITION,
                notedDate = firstVisitDate,
                createdAtMillis = now
            )
        )

        // 5. One sample finalised manual treatment record (explicitly marked fictional placeholder)
        val draft = repository.saveTreatmentDraft(
            TreatmentRecord(
                id = "",
                caseId = demoCase.id,
                seriesId = "",
                versionNumber = 1,
                linkedVisitId = visit1.id,
                visitDate = firstVisitDate,
                decisionDate = firstVisitDate,
                remedyOrProductName = "Sample Demo Entry (Not a real prescription)",
                potency = "—",
                dose = "—",
                route = "Oral",
                frequency = "As documented by practitioner (demo)",
                duration = "4 weeks review",
                instructions = "Fictional placeholder entry to demonstrate finalised treatment audit trail and amendment history.",
                clinicalRationale = "Entered independently by practitioner during fictional demonstration case.",
                monitoringPlan = "Track headache frequency and sleep duration; revisit in 4 weeks.",
                referral = "",
                followUp = nextFollowUp,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        repository.finaliseTreatment(draft.id, "Authorised Practitioner (Demo)")
        repository.toggleBookmark(demoCase.id, refs.last().id)
        // Suppress unused warning on visit2
        check(visit2.id.isNotBlank())
    }
}
