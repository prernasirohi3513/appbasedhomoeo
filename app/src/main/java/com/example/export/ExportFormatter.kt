package com.example.export

import com.example.astrology.VedicConstants
import com.example.domain.model.CaseRecord
import com.example.domain.model.ChartVersion
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.TreatmentStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class ExportKind(val code: String, val titleEn: String, val titleHi: String) {
    A_CLINICAL("A", "Clinical Summary & Treatment Record", "नैदानिक सारांश एवं उपचार अभिलेख"),
    B_JYOTISH("B", "Kundli, Dasha & Jyotish Notes", "कुंडली, दशा एवं ज्योतिष टिप्पणियाँ"),
    C_COMBINED_PRIVATE(
        "C",
        "Private Combined Case Review (Internal Only)",
        "निजी संयुक्त केस समीक्षा (केवल आंतरिक)"
    )
}

/**
 * Generates strictly separated plain-text/Markdown and HTML exports & printouts.
 * - Export A NEVER includes kundli, dasha, Jyotish notes, or upaay.
 * - Export B NEVER includes clinical history or treatment records.
 * - Export C labels all three required sections distinctly and marks itself private/internal.
 * - Finalised treatment printout rejects any non-FINALISED entry.
 * - Every user-supplied string inserted into HTML is strictly escaped via escapeHtml().
 */
object ExportFormatter {
    private val tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z").withZone(ZoneId.systemDefault())

    fun escapeHtml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private fun htmlParagraph(value: String): String {
        val trimmed = value.trim()
        return if (trimmed.isEmpty()) "<span class=\"blank\">(blank)</span>"
        else escapeHtml(trimmed).replace("\n", "<br/>")
    }

    fun formatMarkdown(
        kind: ExportKind,
        caseRecord: CaseRecord,
        visits: List<ClinicalVisit>,
        charts: List<ChartVersion>,
        jyotish: JyotishNotesRecord?,
        treatments: List<TreatmentRecord>,
        omitIdentifyingFields: Boolean
    ): String {
        return when (kind) {
            ExportKind.A_CLINICAL -> buildClinicalMarkdown(caseRecord, visits, treatments, omitIdentifyingFields)
            ExportKind.B_JYOTISH -> buildJyotishMarkdown(caseRecord, charts, jyotish, omitIdentifyingFields)
            ExportKind.C_COMBINED_PRIVATE -> buildCombinedMarkdown(caseRecord, visits, charts, jyotish, treatments, omitIdentifyingFields)
        }
    }

    fun formatHtml(
        kind: ExportKind,
        caseRecord: CaseRecord,
        visits: List<ClinicalVisit>,
        charts: List<ChartVersion>,
        jyotish: JyotishNotesRecord?,
        treatments: List<TreatmentRecord>,
        omitIdentifyingFields: Boolean
    ): String {
        val header = caseHeaderHtml(caseRecord, omitIdentifyingFields, kind)
        val body = when (kind) {
            ExportKind.A_CLINICAL -> clinicalSectionHtml(visits, treatments)
            ExportKind.B_JYOTISH -> calculatedChartHtml(charts) + jyotishInterpretationHtml(jyotish)
            ExportKind.C_COMBINED_PRIVATE -> buildString {
                append("""<div class="banner-private">PRIVATE INTERNAL CASE REVIEW — NOT FOR PATIENT-FACING PRINTOUT BY DEFAULT.</div>""")
                append("""<section class="sec sec-calc"><h2 class="sec-label">Calculated chart data</h2>""")
                append(calculatedChartHtml(charts))
                append("</section>")
                append("""<section class="sec sec-jyotish"><h2 class="sec-label">Practitioner’s Jyotish interpretation</h2>""")
                append(jyotishInterpretationHtml(jyotish))
                append("</section>")
                append("""<section class="sec sec-clinical"><h2 class="sec-label">Clinical record and practitioner’s decision</h2>""")
                append(clinicalSectionHtml(visits, treatments))
                append("</section>")
            }
        }
        return wrapHtmlDocument(kind.titleEn, header + body)
    }

    /**
     * Strictly prints ONLY a practitioner-finalised treatment record.
     * Rejects Draft/Amended/Discontinued entries and excludes ALL kundli, dasha, Jyotish, or upaay data.
     */
    fun formatFinalisedTreatmentPrintHtml(
        caseRecord: CaseRecord,
        treatment: TreatmentRecord,
        omitIdentifyingFields: Boolean
    ): String {
        require(treatment.status == TreatmentStatus.FINALISED) {
            "Only a practitioner-finalised treatment record can be printed."
        }
        val finalisedAt = treatment.finalisedAtMillis?.let { tsFmt.format(Instant.ofEpochMilli(it)) } ?: "—"
        val body = buildString {
            append("""<div class="hdr">""")
            append("""<h1>Practitioner’s Treatment Record</h1>""")
            append("""<p class="meta">Case ID: <strong>${escapeHtml(caseRecord.caseCode)}</strong>""")
            if (!omitIdentifyingFields && caseRecord.patientName.isNotBlank()) {
                append(""" &nbsp;|&nbsp; Name: <strong>${escapeHtml(caseRecord.patientName)}</strong>""")
            }
            if (caseRecord.isDemo) append(""" &nbsp;|&nbsp; <span class="badge">DEMO / FICTIONAL</span>""")
            append("""</p>""")
            append("""<p class="meta">Version ${treatment.versionNumber} &nbsp;|&nbsp; Status: <strong>FINALISED</strong> &nbsp;|&nbsp; Visit Date: ${escapeHtml(treatment.visitDate)} &nbsp;|&nbsp; Decision Date: ${escapeHtml(treatment.decisionDate)}</p>""")
            append("</div>")

            append("""<table class="grid">""")
            row("Remedy / Product", treatment.remedyOrProductName)
            row("Potency", treatment.potency)
            row("Dose", treatment.dose)
            row("Route", treatment.route)
            row("Frequency", treatment.frequency)
            row("Duration", treatment.duration)
            row("Instructions", treatment.instructions)
            row("Clinical Rationale", treatment.clinicalRationale)
            row("Monitoring Plan", treatment.monitoringPlan)
            row("Referral", treatment.referral)
            row("Follow-up", treatment.followUp)
            if (!treatment.amendmentReason.isNullOrBlank()) {
                row("Amendment Reason", treatment.amendmentReason)
            }
            append("</table>")

            append("""<div class="audit">""")
            append("""<p><strong>Finalised by:</strong> ${escapeHtml(treatment.finalisedBy ?: "Authorised Practitioner")}</p>""")
            append("""<p><strong>Finalised at:</strong> ${escapeHtml(finalisedAt)}</p>""")
            append("""<p class="footnote">This printout contains strictly the practitioner-finalised clinical treatment record. No astrology, chart, or traditional practice notes are included.</p>""")
            append("</div>")
        }
        return wrapHtmlDocument("Treatment Record — ${caseRecord.caseCode}", body)
    }

    private fun StringBuilder.row(label: String, value: String) {
        append("<tr><th>${escapeHtml(label)}</th><td>${htmlParagraph(value)}</td></tr>")
    }

    private fun caseHeaderText(caseRecord: CaseRecord, omitId: Boolean, title: String): String = buildString {
        appendLine("# $title")
        append("Case ID: ${caseRecord.caseCode}")
        if (!omitId && caseRecord.patientName.isNotBlank()) {
            append(" | Name: ${caseRecord.patientName}")
        }
        if (omitId) append(" | [Identifying name omitted]")
        if (caseRecord.isDemo) append(" | [DEMO / FICTIONAL]")
        appendLine()
        appendLine("Exported: ${tsFmt.format(Instant.now())}")
        appendLine()
    }

    private fun buildClinicalMarkdown(
        caseRecord: CaseRecord,
        visits: List<ClinicalVisit>,
        treatments: List<TreatmentRecord>,
        omitId: Boolean
    ): String = buildString {
        append(caseHeaderText(caseRecord, omitId, "Export A — Clinical Case Summary & Treatment Record"))
        appendLine("_Contains clinical records and practitioner-authored treatment decisions only._")
        appendLine()
        appendLine("## Clinical Visits")
        if (visits.isEmpty()) {
            appendLine("(No visits recorded)")
        } else {
            visits.sortedBy { it.visitNumber }.forEach { v ->
                appendLine("### Visit #${v.visitNumber} — ${v.visitDate} ${v.visitLabel.ifBlank { "" }}".trim())
                appendField("Chief concern [${v.chiefConcernProvenance.en}]", v.chiefConcern)
                appendField("Onset, duration & course", v.onsetDurationCourse)
                appendField("Medical history [${v.historyProvenance.en}]", v.medicalHistory)
                appendField("Current medicines", v.currentMedicines)
                appendField("Allergies", v.allergies)
                appendField("Physical presentation [${v.physicalProvenance.en}]", v.physicalPresentation)
                appendField("Examination findings", v.examinationFindings)
                appendField("Available reports", v.availableReports)
                appendField("Mental/emotional presentation [Patient reported]", v.mentalEmotionalPresentation)
                appendField("Practitioner assessment", v.practitionerAssessment)
                appendField("Referrals", v.referrals)
                appendField("Follow-up plan", v.followUpPlan)
                appendField("Next follow-up date", v.nextFollowUpDate)
                appendLine()
            }
        }
        appendLine("## Practitioner’s Treatment Records")
        if (treatments.isEmpty()) {
            appendLine("(No treatment entries recorded)")
        } else {
            treatments.sortedWith(compareBy({ it.seriesId }, { it.versionNumber })).forEach { t ->
                val fin = t.finalisedAtMillis?.let { tsFmt.format(Instant.ofEpochMilli(it)) } ?: "Not finalised"
                appendLine("### v${t.versionNumber} [${t.status.en}] — ${t.remedyOrProductName.ifBlank { "(blank)" }}")
                appendField("Visit date", t.visitDate)
                appendField("Decision date", t.decisionDate)
                appendField("Potency", t.potency)
                appendField("Dose", t.dose)
                appendField("Route", t.route)
                appendField("Frequency", t.frequency)
                appendField("Duration", t.duration)
                appendField("Instructions", t.instructions)
                appendField("Clinical rationale", t.clinicalRationale)
                appendField("Monitoring plan", t.monitoringPlan)
                appendField("Referral", t.referral)
                appendField("Follow-up", t.followUp)
                if (!t.amendmentReason.isNullOrBlank()) appendField("Amendment reason", t.amendmentReason)
                if (!t.finalisedBy.isNullOrBlank()) appendField("Finalised by", "${t.finalisedBy} ($fin)")
                appendLine()
            }
        }
    }

    private fun buildJyotishMarkdown(
        caseRecord: CaseRecord,
        charts: List<ChartVersion>,
        jyotish: JyotishNotesRecord?,
        omitId: Boolean
    ): String = buildString {
        append(caseHeaderText(caseRecord, omitId, "Export B — Kundli, Dasha & Jyotish Notes"))
        appendLine("## Calculated chart data")
        appendChartsMarkdown(charts)
        appendLine("## Practitioner’s Jyotish interpretation")
        appendJyotishNotesMarkdown(jyotish)
    }

    private fun buildCombinedMarkdown(
        caseRecord: CaseRecord,
        visits: List<ClinicalVisit>,
        charts: List<ChartVersion>,
        jyotish: JyotishNotesRecord?,
        treatments: List<TreatmentRecord>,
        omitId: Boolean
    ): String = buildString {
        append(caseHeaderText(caseRecord, omitId, "Export C — Private Combined Case Review"))
        appendLine("> **PRIVATE INTERNAL RECORD — NOT FOR PATIENT-FACING PRINTOUT BY DEFAULT.**")
        appendLine()
        appendLine("========================================")
        appendLine("## Calculated chart data")
        appendLine("========================================")
        appendChartsMarkdown(charts)
        appendLine("========================================")
        appendLine("## Practitioner’s Jyotish interpretation")
        appendLine("========================================")
        appendJyotishNotesMarkdown(jyotish)
        appendLine("========================================")
        appendLine("## Clinical record and practitioner’s decision")
        appendLine("========================================")
        append(buildClinicalMarkdown(caseRecord, visits, treatments, omitId))
    }

    private fun StringBuilder.appendChartsMarkdown(charts: List<ChartVersion>) {
        if (charts.isEmpty()) {
            appendLine("(No calculated chart saved)")
            appendLine()
            return
        }
        charts.sortedByDescending { it.versionNumber }.forEach { ch ->
            val c = ch.computed
            appendLine("### Chart v${ch.versionNumber} — DOB ${ch.birthDetails.dateOfBirth} | Time: ${if (ch.birthDetails.timeAccuracy == TimeAccuracy.UNKNOWN) "UNKNOWN (noon NOT substituted)" else "${ch.birthDetails.localTime} (${ch.birthDetails.timeAccuracy.en})"}")
            appendLine("- Location: ${ch.birthDetails.locationName} (${ch.birthDetails.latitude}, ${ch.birthDetails.longitude}) | TZ: ${ch.birthDetails.timeZoneId} (${c.resolvedUtcOffset})")
            appendLine("- Engine: ${c.engineName}")
            appendLine("- Ayanamsa: ${ch.settings.ayanamsa.en} = ${c.ayanamsaDms} | Houses: ${ch.settings.houseConvention.en} | Nodes: ${ch.settings.nodeMode.en} | Dasha year: ${ch.settings.dashaYearMode.en}")
            if (ch.versionNote.isNotBlank()) appendLine("- Version note: ${ch.versionNote}")
            c.uncertaintyNotes.forEach { appendLine("- Note: $it") }
            if (c.lagna != null) {
                appendLine("- Lagna: ${VedicConstants.rashi(c.lagna.rashiIndex).sanskrit} ${c.lagna.dmsInRashi} (${VedicConstants.nakshatra(c.lagna.nakshatraIndex).nameEn} Pada ${c.lagna.pada})")
            } else {
                appendLine("- Lagna: Undetermined (birth time unknown)")
            }
            if (c.grahas.isNotEmpty()) {
                appendLine("| Grah | Rashi | Degree | Bhav | Nakshatra | Pada | Motion |")
                appendLine("|---|---|---|---|---|---|---|")
                c.grahas.forEach { g ->
                    appendLine("| ${VedicConstants.grah(g.id).sanskrit} | ${VedicConstants.rashi(g.rashiIndex).sanskrit} | ${g.dmsInRashi} | ${g.bhav ?: "—"} | ${VedicConstants.nakshatra(g.nakshatraIndex).nameEn} | ${g.pada} | ${if (g.isRetrograde) "R" else "D"} |")
                }
            }
            if (c.unknownTimeRanges.isNotEmpty()) {
                appendLine("| Grah | Day Span (00:00–23:59) | Flag |")
                appendLine("|---|---|---|")
                c.unknownTimeRanges.forEach { r ->
                    val span = "${VedicConstants.rashi(r.startRashiIndex).sanskrit} ${r.startDms} – ${VedicConstants.rashi(r.endRashiIndex).sanskrit} ${r.endDms}"
                    val flag = buildList {
                        if (r.rashiChangesDuringDay) add("Rashi changes")
                        if (r.nakshatraChangesDuringDay) add("Nakshatra changes")
                    }.ifEmpty { listOf("Invariant on date") }.joinToString(", ")
                    appendLine("| ${VedicConstants.grah(r.id).sanskrit} | $span | $flag |")
                }
            }
            if (c.dasha != null) {
                appendLine("- Vimshottari: ${c.dasha.balanceSummary}")
                c.dasha.mahadashas.forEach { md ->
                    appendLine("  - ${VedicConstants.grah(md.lordId).sanskrit} MD: ${md.startDate} to ${md.endDate} (${md.years}y)")
                }
            } else {
                val naks = c.unknownTimePossibleNakshatras.joinToString(", ") { VedicConstants.nakshatra(it).nameEn }
                appendLine("- Vimshottari: Undetermined (birth time unknown). Possible Moon nakshatras on date: $naks")
            }
            appendLine()
        }
    }

    private fun StringBuilder.appendJyotishNotesMarkdown(jyotish: JyotishNotesRecord?) {
        if (jyotish == null) {
            appendLine("(No Jyotish notes recorded)")
            appendLine()
            return
        }
        appendField("Bhav, grah & dasha observations", jyotish.bhavGrahDashaObservations)
        appendField("Life theme — Family", jyotish.lifeThemeFamily)
        appendField("Life theme — Education", jyotish.lifeThemeEducation)
        appendField("Life theme — Work", jyotish.lifeThemeWork)
        appendField("Life theme — Relationships", jyotish.lifeThemeRelationships)
        appendField("Life theme — Personal habits", jyotish.lifeThemePersonalHabits)
        appendField("Traditional interpretation", jyotish.traditionalInterpretation)
        appendField("Alternative interpretations", jyotish.alternativeInterpretations)
        if (jyotish.chartFactRefs.isNotEmpty()) {
            appendLine("### Copied Calculated Chart Facts")
            jyotish.chartFactRefs.forEach { ref ->
                appendLine("- [CALCULATED • Chart v${ref.chartVersionNumber} • ${ref.category}] ${ref.factText}")
            }
            appendLine()
        }
        if (jyotish.datedObservations.isNotEmpty()) {
            appendLine("### Dated Co-occurrence Observations (Does not imply causation)")
            jyotish.datedObservations.forEach { o ->
                appendLine("- ${o.dateOrPeriod} (${o.linkedDashaTag.ifBlank { "No dasha tag" }}): ${o.patientReportedExperience}")
                if (o.notes.isNotBlank()) appendLine("  - Note: ${o.notes}")
            }
            appendLine()
        }
        if (jyotish.upaayEntries.isNotEmpty()) {
            appendLine("### Optional Cultural / Spiritual Upaay (NOT medical instructions; not claimed to treat disease)")
            jyotish.upaayEntries.forEach { u ->
                appendLine("- Practice (${u.notedDate}): ${u.practice}")
                appendField("  Reason for noting", u.reasonForNoting)
                appendField("  Source text", u.sourceText)
                appendField("  Edition", u.edition)
                appendField("  Chapter/verse", u.chapterOrVerse)
                appendField("  Verification status", u.verificationStatus.en)
            }
            appendLine()
        }
    }

    private fun StringBuilder.appendField(label: String, value: String) {
        if (value.isNotBlank()) {
            appendLine("- **$label:** $value")
        }
    }

    private fun caseHeaderHtml(caseRecord: CaseRecord, omitId: Boolean, kind: ExportKind): String = buildString {
        append("""<div class="hdr"><h1>${escapeHtml(kind.titleEn)}</h1><p class="meta">""")
        append("""Case ID: <strong>${escapeHtml(caseRecord.caseCode)}</strong>""")
        if (!omitId && caseRecord.patientName.isNotBlank()) {
            append(""" &nbsp;|&nbsp; Name: <strong>${escapeHtml(caseRecord.patientName)}</strong>""")
        } else if (omitId) {
            append(""" &nbsp;|&nbsp; <em>Identifying name omitted</em>""")
        }
        if (caseRecord.isDemo) append(""" &nbsp;|&nbsp; <span class="badge">DEMO / FICTIONAL</span>""")
        append(""" &nbsp;|&nbsp; Exported: ${escapeHtml(tsFmt.format(Instant.now()))}</p></div>""")
    }

    private fun clinicalSectionHtml(visits: List<ClinicalVisit>, treatments: List<TreatmentRecord>): String = buildString {
        append("<h3>Clinical Visits</h3>")
        if (visits.isEmpty()) {
            append("<p class=\"blank\">No visits recorded.</p>")
        } else {
            visits.sortedBy { it.visitNumber }.forEach { v ->
                append("<h4>Visit #${v.visitNumber} — ${escapeHtml(v.visitDate)} ${escapeHtml(v.visitLabel)}</h4>")
                append("""<table class="grid">""")
                row("Chief concern (${v.chiefConcernProvenance.en})", v.chiefConcern)
                row("Onset, duration & course", v.onsetDurationCourse)
                row("Medical history (${v.historyProvenance.en})", v.medicalHistory)
                row("Current medicines", v.currentMedicines)
                row("Allergies", v.allergies)
                row("Physical presentation (${v.physicalProvenance.en})", v.physicalPresentation)
                row("Examination findings", v.examinationFindings)
                row("Available reports", v.availableReports)
                row("Mental/emotional presentation (Patient reported)", v.mentalEmotionalPresentation)
                row("Practitioner assessment", v.practitionerAssessment)
                row("Referrals", v.referrals)
                row("Follow-up plan", v.followUpPlan)
                row("Next follow-up date", v.nextFollowUpDate)
                append("</table>")
            }
        }
        append("<h3>Practitioner’s Treatment Records</h3>")
        if (treatments.isEmpty()) {
            append("<p class=\"blank\">No treatment entries recorded.</p>")
        } else {
            treatments.sortedWith(compareBy({ it.seriesId }, { it.versionNumber })).forEach { t ->
                val fin = t.finalisedAtMillis?.let { tsFmt.format(Instant.ofEpochMilli(it)) } ?: "Not finalised"
                append("<h4>v${t.versionNumber} [${escapeHtml(t.status.en)}] — ${escapeHtml(t.remedyOrProductName.ifBlank { "(blank)" })}</h4>")
                append("""<table class="grid">""")
                row("Visit / Decision date", "${t.visitDate} / ${t.decisionDate}")
                row("Potency / Dose / Route", "${t.potency} / ${t.dose} / ${t.route}")
                row("Frequency / Duration", "${t.frequency} / ${t.duration}")
                row("Instructions", t.instructions)
                row("Clinical rationale", t.clinicalRationale)
                row("Monitoring plan", t.monitoringPlan)
                row("Referral / Follow-up", "${t.referral} ${t.followUp}".trim())
                if (!t.amendmentReason.isNullOrBlank()) row("Amendment reason", t.amendmentReason)
                if (!t.finalisedBy.isNullOrBlank()) row("Finalised by", "${t.finalisedBy} ($fin)")
                append("</table>")
            }
        }
    }

    private fun calculatedChartHtml(charts: List<ChartVersion>): String = buildString {
        if (charts.isEmpty()) {
            append("<p class=\"blank\">No calculated chart saved.</p>")
            return@buildString
        }
        charts.sortedByDescending { it.versionNumber }.forEach { ch ->
            val c = ch.computed
            val timeStr = if (ch.birthDetails.timeAccuracy == TimeAccuracy.UNKNOWN) {
                "UNKNOWN (noon NOT substituted)"
            } else {
                "${ch.birthDetails.localTime} (${ch.birthDetails.timeAccuracy.en})"
            }
            append("<h4>Chart v${ch.versionNumber} — ${escapeHtml(ch.birthDetails.dateOfBirth)} ${escapeHtml(timeStr)}</h4>")
            append("<p class=\"meta\">${escapeHtml(ch.birthDetails.locationName)} | ${escapeHtml(ch.birthDetails.timeZoneId)} (${escapeHtml(c.resolvedUtcOffset)}) | ${escapeHtml(ch.settings.ayanamsa.en)} ${escapeHtml(c.ayanamsaDms)} | ${escapeHtml(ch.settings.houseConvention.en)}</p>")
            if (c.lagna != null) {
                append("<p><strong>Lagna:</strong> ${escapeHtml(VedicConstants.rashi(c.lagna.rashiIndex).sanskrit)} ${escapeHtml(c.lagna.dmsInRashi)} (${escapeHtml(VedicConstants.nakshatra(c.lagna.nakshatraIndex).nameEn)} Pada ${c.lagna.pada})</p>")
            } else {
                append("<p><strong>Lagna:</strong> Undetermined (birth time unknown)</p>")
            }
            if (c.grahas.isNotEmpty()) {
                append("""<table class="grid"><tr><th>Grah</th><th>Rashi</th><th>Degree</th><th>Bhav</th><th>Nakshatra</th><th>Pada</th></tr>""")
                c.grahas.forEach { g ->
                    append("<tr><td>${escapeHtml(VedicConstants.grah(g.id).sanskrit)}${if (g.isRetrograde) " (R)" else ""}</td><td>${escapeHtml(VedicConstants.rashi(g.rashiIndex).sanskrit)}</td><td>${escapeHtml(g.dmsInRashi)}</td><td>${g.bhav ?: "—"}</td><td>${escapeHtml(VedicConstants.nakshatra(g.nakshatraIndex).nameEn)}</td><td>${g.pada}</td></tr>")
                }
                append("</table>")
            }
            if (c.unknownTimeRanges.isNotEmpty()) {
                append("""<table class="grid"><tr><th>Grah</th><th>Day Span (00:00–23:59)</th><th>Flag</th></tr>""")
                c.unknownTimeRanges.forEach { r ->
                    val span = "${VedicConstants.rashi(r.startRashiIndex).sanskrit} ${r.startDms} – ${VedicConstants.rashi(r.endRashiIndex).sanskrit} ${r.endDms}"
                    val flag = buildList {
                        if (r.rashiChangesDuringDay) add("Rashi changes")
                        if (r.nakshatraChangesDuringDay) add("Nakshatra changes")
                    }.ifEmpty { listOf("Invariant on date") }.joinToString(", ")
                    append("<tr><td>${escapeHtml(VedicConstants.grah(r.id).sanskrit)}</td><td>${escapeHtml(span)}</td><td>${escapeHtml(flag)}</td></tr>")
                }
                append("</table>")
            }
            if (c.dasha != null) {
                append("<p><strong>Vimshottari Dasha:</strong> ${escapeHtml(c.dasha.balanceSummary)}</p><ul>")
                c.dasha.mahadashas.forEach { md ->
                    append("<li>${escapeHtml(VedicConstants.grah(md.lordId).sanskrit)} MD: ${escapeHtml(md.startDate)} – ${escapeHtml(md.endDate)} (${md.years}y)</li>")
                }
                append("</ul>")
            } else if (c.unknownTimePossibleNakshatras.isNotEmpty()) {
                val naks = c.unknownTimePossibleNakshatras.joinToString(", ") { VedicConstants.nakshatra(it).nameEn }
                append("<p><strong>Vimshottari Dasha:</strong> Undetermined (birth time unknown). Possible Moon nakshatras on date: ${escapeHtml(naks)}</p>")
            }
        }
    }

    private fun jyotishInterpretationHtml(jyotish: JyotishNotesRecord?): String = buildString {
        if (jyotish == null) {
            append("<p class=\"blank\">No Jyotish notes recorded.</p>")
            return@buildString
        }
        append("""<table class="grid">""")
        row("Bhav, grah & dasha observations", jyotish.bhavGrahDashaObservations)
        row("Family", jyotish.lifeThemeFamily)
        row("Education", jyotish.lifeThemeEducation)
        row("Work", jyotish.lifeThemeWork)
        row("Relationships", jyotish.lifeThemeRelationships)
        row("Personal habits", jyotish.lifeThemePersonalHabits)
        row("Traditional interpretation", jyotish.traditionalInterpretation)
        row("Alternative interpretations", jyotish.alternativeInterpretations)
        append("</table>")
        if (jyotish.chartFactRefs.isNotEmpty()) {
            append("<h4>Copied Calculated Facts</h4><ul>")
            jyotish.chartFactRefs.forEach { r ->
                append("<li><span class=\"badge\">CALCULATED v${r.chartVersionNumber}</span> ${escapeHtml(r.factText)}</li>")
            }
            append("</ul>")
        }
        if (jyotish.datedObservations.isNotEmpty()) {
            append("<h4>Dated Co-occurrence Observations (not causation)</h4><ul>")
            jyotish.datedObservations.forEach { o ->
                append("<li><strong>${escapeHtml(o.dateOrPeriod)}</strong> [${escapeHtml(o.linkedDashaTag)}]: ${escapeHtml(o.patientReportedExperience)}</li>")
            }
            append("</ul>")
        }
        if (jyotish.upaayEntries.isNotEmpty()) {
            append("<h4>Optional Cultural / Spiritual Upaay</h4>")
            append("""<p class="footnote">Separate from medical instructions. Not claimed to treat disease or replace care.</p><ul>""")
            jyotish.upaayEntries.forEach { u ->
                append("<li><strong>${escapeHtml(u.practice)}</strong> (${escapeHtml(u.verificationStatus.en)}) — Source: ${escapeHtml(u.sourceText)} ${escapeHtml(u.edition)} ${escapeHtml(u.chapterOrVerse)}</li>")
            }
            append("</ul>")
        }
    }

    private fun wrapHtmlDocument(title: String, body: String): String = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
        <meta charset="utf-8"/>
        <title>${escapeHtml(title)}</title>
        <style>
            body { font-family: sans-serif; color: #1A1D1F; margin: 24px; line-height: 1.45; font-size: 12px; }
            h1 { font-size: 18px; margin: 0 0 6px 0; color: #1B4D4F; }
            h2 { font-size: 14px; margin: 16px 0 8px 0; border-bottom: 1.5px solid #1B4D4F; padding-bottom: 4px; }
            h3 { font-size: 13px; margin: 12px 0 6px 0; }
            h4 { font-size: 12px; margin: 10px 0 4px 0; }
            .hdr { border-bottom: 2px solid #D2CBC0; padding-bottom: 10px; margin-bottom: 14px; }
            .meta { color: #4B5257; font-size: 11px; margin: 2px 0; }
            .grid { width: 100%; border-collapse: collapse; margin-bottom: 12px; }
            .grid th, .grid td { border: 1px solid #D2CBC0; padding: 6px 8px; text-align: left; vertical-align: top; }
            .grid th { background: #F1EEE8; width: 28%; font-weight: 600; }
            .blank { color: #8A8F94; font-style: italic; }
            .badge { display: inline-block; background: #DCEBF5; color: #1F4B6E; padding: 1px 6px; border-radius: 3px; font-size: 10px; font-weight: 600; }
            .banner-private { background: #FCE8D2; color: #7C3F00; border: 1px solid #DFB180; padding: 8px 10px; font-weight: 700; margin-bottom: 14px; }
            .sec { border: 1px solid #D2CBC0; padding: 12px; margin-bottom: 16px; border-radius: 4px; }
            .sec-calc h2 { color: #1F4B6E; border-color: #1F4B6E; }
            .sec-jyotish h2 { color: #7A4B1E; border-color: #7A4B1E; }
            .sec-clinical h2 { color: #1B4D4F; border-color: #1B4D4F; }
            .audit { margin-top: 16px; padding-top: 10px; border-top: 1px solid #D2CBC0; }
            .footnote { color: #5C6369; font-size: 10.5px; font-style: italic; }
        </style>
        </head>
        <body>$body</body>
        </html>
    """.trimIndent()
}
