package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.TreatmentStatus
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.BlankAwareField
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.TreatmentStatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.todayIso
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily

/**
 * Strictly manual Practitioner-Authored Treatment Record.
 * ZERO suggested values, ZERO template doses, ZERO autocomplete from case findings/chart,
 * ZERO "Generate Prescription" button, and NEVER auto-finalises.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TreatmentRecordTab(
    caseId: String,
    visits: List<ClinicalVisit>,
    treatments: List<TreatmentRecord>,
    finaliserName: String,
    onSaveDraft: (TreatmentRecord) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onFinalise: (String) -> Unit,
    onAmend: (previousId: String, updated: TreatmentRecord, reason: String, finaliseNow: Boolean) -> Unit,
    onDiscontinue: (id: String, reason: String) -> Unit,
    onPrintFinalised: (TreatmentRecord, omitIdentifying: Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    var editingDraft by remember { mutableStateOf<TreatmentRecord?>(null) }
    var amendingPrevious by remember { mutableStateOf<TreatmentRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var confirmingFinalise by remember { mutableStateOf<TreatmentRecord?>(null) }
    var discontinuingEntry by remember { mutableStateOf<TreatmentRecord?>(null) }
    var printingEntry by remember { mutableStateOf<TreatmentRecord?>(null) }
    var expandedHistorySeries by remember { mutableStateOf<Set<String>>(emptySet()) }

    val seriesGroups = remember(treatments) {
        treatments.groupBy { it.seriesId }
            .values
            .map { list -> list.sortedByDescending { it.versionNumber } }
            .sortedByDescending { it.first().updatedAtMillis }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Practitioner’s Treatment Record", "चिकित्सक का उपचार अभिलेख"),
                    accent = cs.primary,
                    trailing = {
                        Button(
                            onClick = {
                                editingDraft = null
                                amendingPrevious = null
                                showForm = true
                            },
                            modifier = Modifier.testTag("new_treatment_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(lang, "New Entry", "नई प्रविष्टि"))
                        }
                    }
                )
                NoticeBanner(
                    text = bi(
                        lang,
                        "Manual practitioner entry only. No suggestions, no template doses, and no automatic finalisation. Finalised entries are locked; amendments always preserve earlier versions. Printouts contain strictly the finalised treatment record (no kundli or upaay).",
                        "केवल चिकित्सक द्वारा मैनुअल प्रविष्टि। कोई सुझाव या स्वतः अंतिम नहीं। अंतिम प्रविष्टियाँ लॉक रहती हैं; संशोधन करने पर पिछला संस्करण सुरक्षित रहता है।"
                    )
                )
            }

            if (seriesGroups.isEmpty()) {
                item {
                    DossierCard {
                        Text(
                            text = bi(lang, "No treatment records entered yet.", "अभी कोई उपचार अभिलेख दर्ज नहीं है।"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = bi(lang, "Tap New Entry to manually document an independent clinical decision.", "अपना स्वतंत्र नैदानिक निर्णय दर्ज करने के लिए 'नई प्रविष्टि' दबाएँ।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(seriesGroups, key = { it.first().seriesId }) { versions ->
                    val latest = versions.first()
                    val older = versions.drop(1)
                    val showHistory = latest.seriesId in expandedHistorySeries

                    DossierCard(accentBarColor = cs.primary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latest.remedyOrProductName.ifBlank { bi(lang, "(Unnamed draft)", "(अनाम प्रारूप)") },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "v${latest.versionNumber} · ${bi(lang, "Visit", "विज़िट")} ${latest.visitDate} · ${bi(lang, "Decision", "निर्णय")} ${latest.decisionDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            TreatmentStatusPill(latest.status)
                        }

                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                        BlankAwareField(bi(lang, "Potency", "पोटेंसी"), latest.potency)
                        BlankAwareField(bi(lang, "Dose", "खुराक"), latest.dose)
                        BlankAwareField(bi(lang, "Route", "मार्ग"), latest.route)
                        BlankAwareField(bi(lang, "Frequency", "आवृत्ति"), latest.frequency)
                        BlankAwareField(bi(lang, "Duration", "अवधि"), latest.duration)
                        BlankAwareField(bi(lang, "Instructions", "निर्देश"), latest.instructions)
                        BlankAwareField(bi(lang, "Clinical rationale", "नैदानिक तर्क"), latest.clinicalRationale)
                        BlankAwareField(bi(lang, "Monitoring plan", "निगरानी योजना"), latest.monitoringPlan)
                        BlankAwareField(bi(lang, "Referral", "रेफरल"), latest.referral)
                        BlankAwareField(bi(lang, "Follow-up", "फॉलो-अप"), latest.followUp)

                        if (!latest.amendmentReason.isNullOrBlank()) {
                            BlankAwareField(bi(lang, "Amendment reason", "संशोधन कारण"), latest.amendmentReason)
                        }
                        if (!latest.statusNote.isNullOrBlank()) {
                            BlankAwareField(bi(lang, "Status note", "स्थिति टिप्पणी"), latest.statusNote)
                        }
                        if (!latest.finalisedBy.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${bi(lang, "Finalised by", "अंतिमकर्ता")}: ${latest.finalisedBy} · ${formatTimestamp(latest.finalisedAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = desk.finalFg
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (latest.status) {
                                TreatmentStatus.DRAFT -> {
                                    OutlinedButton(onClick = {
                                        editingDraft = latest
                                        amendingPrevious = null
                                        showForm = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(bi(lang, "Edit Draft", "संपादित करें"))
                                    }
                                    Button(
                                        onClick = { confirmingFinalise = latest },
                                        enabled = latest.remedyOrProductName.isNotBlank(),
                                        modifier = Modifier.testTag("finalise_treatment_button")
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(bi(lang, "Finalise Practitioner Entry", "अंतिम करें"))
                                    }
                                    TextButton(
                                        onClick = { onDeleteDraft(latest.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = cs.error)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(bi(lang, "Delete", "हटाएँ"))
                                    }
                                }
                                TreatmentStatus.FINALISED -> {
                                    OutlinedButton(
                                        onClick = { printingEntry = latest },
                                        modifier = Modifier.testTag("print_treatment_button")
                                    ) {
                                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(bi(lang, "Print Finalised", "प्रिंट करें"))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            editingDraft = null
                                            amendingPrevious = latest
                                            showForm = true
                                        },
                                        modifier = Modifier.testTag("amend_treatment_button")
                                    ) {
                                        Text(bi(lang, "Amend", "संशोधित करें"))
                                    }
                                    TextButton(
                                        onClick = { discontinuingEntry = latest },
                                        colors = ButtonDefaults.textButtonColors(contentColor = cs.error)
                                    ) {
                                        Text(bi(lang, "Discontinue", "बंद करें"))
                                    }
                                }
                                else -> Unit
                            }

                            if (older.isNotEmpty()) {
                                TextButton(onClick = {
                                    expandedHistorySeries = if (showHistory) {
                                        expandedHistorySeries - latest.seriesId
                                    } else {
                                        expandedHistorySeries + latest.seriesId
                                    }
                                }) {
                                    Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(bi(lang, "Prior versions (${older.size})", "पिछले संस्करण (${older.size})"))
                                }
                            }
                        }

                        AnimatedVisibility(visible = showHistory && older.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = desk.hairline)
                                older.forEach { prev ->
                                    Surface(
                                        color = cs.surfaceContainerLow,
                                        border = BorderStroke(1.dp, desk.hairline),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "v${prev.versionNumber} · ${prev.remedyOrProductName}",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                TreatmentStatusPill(prev.status)
                                            }
                                            Text(
                                                text = "Decision ${prev.decisionDate} · Potency: ${prev.potency.ifBlank { "—" }} · Dose: ${prev.dose.ifBlank { "—" }} · Freq: ${prev.frequency.ifBlank { "—" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                            if (prev.instructions.isNotBlank()) {
                                                Text(prev.instructions, style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (!prev.finalisedBy.isNullOrBlank()) {
                                                Text(
                                                    text = "Finalised by ${prev.finalisedBy} (${formatTimestamp(prev.finalisedAtMillis)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.outline
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        val base = editingDraft ?: amendingPrevious
        TreatmentManualFormDialog(
            caseId = caseId,
            defaultVisitDate = visits.firstOrNull()?.visitDate ?: todayIso(),
            existing = base,
            isAmend = amendingPrevious != null,
            finaliserName = finaliserName,
            onDismiss = {
                showForm = false
                editingDraft = null
                amendingPrevious = null
            },
            onSaveDraft = { rec, amendReason ->
                val prev = amendingPrevious
                if (prev != null) {
                    onAmend(prev.id, rec, amendReason, false)
                } else {
                    onSaveDraft(rec)
                }
                showForm = false
                editingDraft = null
                amendingPrevious = null
            },
            onFinaliseAmended = { rec, amendReason ->
                val prev = amendingPrevious
                if (prev != null) {
                    onAmend(prev.id, rec, amendReason, true)
                }
                showForm = false
                editingDraft = null
                amendingPrevious = null
            }
        )
    }

    confirmingFinalise?.let { entry ->
        FinaliseReviewDialog(
            entry = entry,
            finaliserName = finaliserName,
            onDismiss = { confirmingFinalise = null },
            onConfirm = {
                onFinalise(entry.id)
                confirmingFinalise = null
            }
        )
    }

    discontinuingEntry?.let { entry ->
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { discontinuingEntry = null },
            title = { Text(bi(lang, "Discontinue Treatment Entry?", "उपचार बंद करें?")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(bi(lang, "The record will remain preserved with status Discontinued.", "यह अभिलेख 'बंद किया गया' स्थिति के साथ सुरक्षित रहेगा।"), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(bi(lang, "Reason / note", "कारण / टिप्पणी")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDiscontinue(entry.id, reason)
                        discontinuingEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error)
                ) { Text(bi(lang, "Mark Discontinued", "बंद चिह्नित करें")) }
            },
            dismissButton = { TextButton(onClick = { discontinuingEntry = null }) { Text(bi(lang, "Cancel", "रद्द करें")) } }
        )
    }

    printingEntry?.let { entry ->
        var omitName by rememberSaveable { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { printingEntry = null },
            title = { Text(bi(lang, "Print Finalised Treatment Record", "अंतिम उपचार अभिलेख प्रिंट करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bi(
                            lang,
                            "Prints strictly this practitioner-finalised entry (v${entry.versionNumber}). Kundli, dasha, Jyotish notes, and upaay are NOT included.",
                            "केवल यह अंतिम उपचार अभिलेख प्रिंट होगा। कुंडली, दशा, ज्योतिष टिप्पणियाँ या उपाय शामिल नहीं होंगे।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = omitName, onCheckedChange = { omitName = it })
                        Text(bi(lang, "Omit identifying patient name", "रोगी का नाम हटाएँ"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPrintFinalised(entry, omitName)
                    printingEntry = null
                }) { Text(bi(lang, "Print", "प्रिंट")) }
            },
            dismissButton = { TextButton(onClick = { printingEntry = null }) { Text(bi(lang, "Cancel", "रद्द करें")) } }
        )
    }
}

@Composable
private fun TreatmentManualFormDialog(
    caseId: String,
    defaultVisitDate: String,
    existing: TreatmentRecord?,
    isAmend: Boolean,
    finaliserName: String,
    onDismiss: () -> Unit,
    onSaveDraft: (TreatmentRecord, amendReason: String) -> Unit,
    onFinaliseAmended: (TreatmentRecord, amendReason: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var visitDate by rememberSaveable { mutableStateOf(existing?.visitDate ?: defaultVisitDate) }
    var decisionDate by rememberSaveable { mutableStateOf(if (isAmend) todayIso() else (existing?.decisionDate ?: todayIso())) }
    var remedy by rememberSaveable { mutableStateOf(existing?.remedyOrProductName.orEmpty()) }
    var potency by rememberSaveable { mutableStateOf(existing?.potency.orEmpty()) }
    var dose by rememberSaveable { mutableStateOf(existing?.dose.orEmpty()) }
    var route by rememberSaveable { mutableStateOf(existing?.route.orEmpty()) }
    var frequency by rememberSaveable { mutableStateOf(existing?.frequency.orEmpty()) }
    var duration by rememberSaveable { mutableStateOf(existing?.duration.orEmpty()) }
    var instructions by rememberSaveable { mutableStateOf(existing?.instructions.orEmpty()) }
    var rationale by rememberSaveable { mutableStateOf(existing?.clinicalRationale.orEmpty()) }
    var monitoring by rememberSaveable { mutableStateOf(existing?.monitoringPlan.orEmpty()) }
    var referral by rememberSaveable { mutableStateOf(existing?.referral.orEmpty()) }
    var followUp by rememberSaveable { mutableStateOf(existing?.followUp.orEmpty()) }
    var amendReason by rememberSaveable { mutableStateOf("") }
    var reviewAmendBeforeFinalise by remember { mutableStateOf(false) }

    fun buildRecord(): TreatmentRecord {
        val now = System.currentTimeMillis()
        return TreatmentRecord(
            id = if (isAmend) "" else existing?.id.orEmpty(),
            caseId = caseId,
            seriesId = existing?.seriesId.orEmpty(),
            versionNumber = existing?.versionNumber ?: 1,
            visitDate = visitDate.trim().ifEmpty { todayIso() },
            decisionDate = decisionDate.trim().ifEmpty { todayIso() },
            remedyOrProductName = remedy.trim(),
            potency = potency.trim(),
            dose = dose.trim(),
            route = route.trim(),
            frequency = frequency.trim(),
            duration = duration.trim(),
            instructions = instructions.trim(),
            clinicalRationale = rationale.trim(),
            monitoringPlan = monitoring.trim(),
            referral = referral.trim(),
            followUp = followUp.trim(),
            amendmentReason = if (isAmend) amendReason.trim() else null,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isAmend -> bi(lang, "Amend Finalised Entry (v${(existing?.versionNumber ?: 1) + 1})", "अंतिम प्रविष्टि संशोधित करें")
                    existing != null -> bi(lang, "Edit Treatment Draft", "प्रारूप संपादित करें")
                    else -> bi(lang, "New Treatment Entry (Manual)", "नई उपचार प्रविष्टि (मैनुअल)")
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isAmend) {
                    NoticeBanner(
                        text = bi(
                            lang,
                            "Earlier version v${existing?.versionNumber} will remain preserved verbatim with status Amended.",
                            "पिछला संस्करण v${existing?.versionNumber} यथावत सुरक्षित रहेगा।"
                        )
                    )
                    OutlinedTextField(
                        value = amendReason,
                        onValueChange = { amendReason = it },
                        label = { Text(bi(lang, "Reason for amendment *", "संशोधन का कारण *")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("amend_reason_input")
                    )
                }
                OutlinedTextField(value = visitDate, onValueChange = { visitDate = it }, label = { Text(bi(lang, "Visit date (YYYY-MM-DD)", "विज़िट तिथि")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = decisionDate, onValueChange = { decisionDate = it }, label = { Text(bi(lang, "Decision date (YYYY-MM-DD)", "निर्णय तिथि")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = remedy, onValueChange = { remedy = it }, label = { Text(bi(lang, "Remedy or product name *", "दवा या उत्पाद का नाम *")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("tx_remedy_input"))
                OutlinedTextField(value = potency, onValueChange = { potency = it }, label = { Text(bi(lang, "Potency (if applicable)", "पोटेंसी")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("tx_potency_input"))
                OutlinedTextField(value = dose, onValueChange = { dose = it }, label = { Text(bi(lang, "Dose (if applicable)", "खुराक")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = route, onValueChange = { route = it }, label = { Text(bi(lang, "Route", "मार्ग")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = frequency, onValueChange = { frequency = it }, label = { Text(bi(lang, "Frequency", "आवृत्ति")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text(bi(lang, "Duration", "अवधि")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text(bi(lang, "Instructions", "निर्देश")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rationale, onValueChange = { rationale = it }, label = { Text(bi(lang, "Clinical rationale", "नैदानिक तर्क")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = monitoring, onValueChange = { monitoring = it }, label = { Text(bi(lang, "Monitoring plan", "निगरानी योजना")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = referral, onValueChange = { referral = it }, label = { Text(bi(lang, "Referral", "रेफरल")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = followUp, onValueChange = { followUp = it }, label = { Text(bi(lang, "Follow-up", "फॉलो-अप")) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSaveDraft(buildRecord(), amendReason) },
                    enabled = !isAmend || amendReason.isNotBlank(),
                    modifier = Modifier.testTag("tx_save_draft_button")
                ) {
                    Text(bi(lang, "Save Draft", "प्रारूप सहेजें"))
                }
                if (isAmend) {
                    Button(
                        onClick = { reviewAmendBeforeFinalise = true },
                        enabled = amendReason.isNotBlank() && remedy.isNotBlank()
                    ) {
                        Text(bi(lang, "Review & Finalise", "समीक्षा एवं अंतिम"))
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(lang, "Cancel", "रद्द करें")) } }
    )

    if (reviewAmendBeforeFinalise) {
        val candidate = buildRecord()
        FinaliseReviewDialog(
            entry = candidate,
            finaliserName = finaliserName,
            onDismiss = { reviewAmendBeforeFinalise = false },
            onConfirm = {
                reviewAmendBeforeFinalise = false
                onFinaliseAmended(candidate, amendReason)
            }
        )
    }
}

@Composable
private fun FinaliseReviewDialog(
    entry: TreatmentRecord,
    finaliserName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val lang = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Finalise Practitioner Entry", "प्रविष्टि अंतिम करने से पहले समीक्षा")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NoticeBanner(
                    text = bi(
                        lang,
                        "Review every value verbatim below. Once finalised, this version cannot be overwritten (you may only amend it to create a new version). Recorded as finalised by: $finaliserName.",
                        "नीचे प्रत्येक मान को ध्यान से जाँचें। अंतिम करने के बाद यह संस्करण बदला नहीं जा सकेगा।"
                    ),
                    isWarning = true
                )
                Spacer(Modifier.height(6.dp))
                ExactLine("Visit date", entry.visitDate)
                ExactLine("Decision date", entry.decisionDate)
                ExactLine("Remedy / product", entry.remedyOrProductName)
                ExactLine("Potency", entry.potency)
                ExactLine("Dose", entry.dose)
                ExactLine("Route", entry.route)
                ExactLine("Frequency", entry.frequency)
                ExactLine("Duration", entry.duration)
                ExactLine("Instructions", entry.instructions)
                ExactLine("Clinical rationale", entry.clinicalRationale)
                ExactLine("Monitoring plan", entry.monitoringPlan)
                ExactLine("Referral", entry.referral)
                ExactLine("Follow-up", entry.followUp)
                if (!entry.amendmentReason.isNullOrBlank()) ExactLine("Amendment reason", entry.amendmentReason)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_finalise_button")
            ) {
                Text(bi(lang, "Finalise Practitioner Entry", "अंतिम करें"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(lang, "Back", "वापस")) } }
    )
}

@Composable
private fun ExactLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoDataFamily, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(126.dp)
        )
        Text(
            text = value.ifBlank { "(blank)" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
