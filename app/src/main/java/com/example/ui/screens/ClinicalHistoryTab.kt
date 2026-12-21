package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.Provenance
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.BlankAwareField
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ProvenanceSelector
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.todayIso
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily

@Composable
fun ClinicalHistoryTab(
    caseId: String,
    visits: List<ClinicalVisit>,
    onAddVisit: (ClinicalVisit) -> Unit,
    onUpdateVisit: (ClinicalVisit) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    var editingVisit by remember { mutableStateOf<ClinicalVisit?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Clinical History & Observations", "नैदानिक इतिहास एवं अवलोकन"),
                    accent = cs.primary,
                    trailing = {
                        Button(
                            onClick = {
                                editingVisit = null
                                isCreatingNew = true
                            },
                            modifier = Modifier.testTag("add_visit_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(lang, "Add Visit", "नई विज़िट"))
                        }
                    }
                )
                NoticeBanner(
                    text = bi(
                        lang,
                        "Each follow-up is saved as a separate visit without overwriting prior records. Blank fields remain blank and are never treated as normal findings. Mental state and diagnosis are never inferred from a birth chart.",
                        "प्रत्येक फॉलो-अप पिछली विज़िट को बदले बिना अलग सहेजा जाता है। खाली फ़ील्ड खाली ही रहते हैं। मानसिक स्थिति या निदान जन्म कुंडली से अनुमानित नहीं किए जाते।"
                    )
                )
            }

            if (visits.isEmpty()) {
                item {
                    DossierCard {
                        Text(
                            text = bi(lang, "No visits recorded for this case.", "इस केस के लिए अभी कोई विज़िट दर्ज नहीं है।"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = bi(lang, "Tap Add Visit to record the initial intake.", "प्रारंभिक विवरण दर्ज करने के लिए 'नई विज़िट' दबाएँ।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(visits, key = { it.id }) { visit ->
                    DossierCard(accentBarColor = cs.primary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Visit #${visit.visitNumber} · ${visit.visitDate}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoDataFamily),
                                    color = cs.primary
                                )
                                if (visit.visitLabel.isNotBlank()) {
                                    Text(visit.visitLabel, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = {
                                editingVisit = visit
                                isCreatingNew = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(bi(lang, "Edit", "संपादित करें"))
                            }
                        }
                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))

                        BlankAwareField(
                            label = bi(lang, "Chief concern", "मुख्य समस्या"),
                            value = visit.chiefConcern,
                            provenance = visit.chiefConcernProvenance
                        )
                        BlankAwareField(
                            label = bi(lang, "Onset, duration & course", "शुरुआत, अवधि एवं क्रम"),
                            value = visit.onsetDurationCourse
                        )
                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 6.dp))
                        BlankAwareField(
                            label = bi(lang, "Relevant medical history", "संबंधित चिकित्सा इतिहास"),
                            value = visit.medicalHistory,
                            provenance = visit.historyProvenance
                        )
                        BlankAwareField(
                            label = bi(lang, "Current medicines", "वर्तमान दवाएँ"),
                            value = visit.currentMedicines
                        )
                        BlankAwareField(
                            label = bi(lang, "Allergies", "एलर्जी"),
                            value = visit.allergies
                        )
                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 6.dp))
                        BlankAwareField(
                            label = bi(lang, "Physical presentation", "शारीरिक प्रस्तुति"),
                            value = visit.physicalPresentation,
                            provenance = visit.physicalProvenance
                        )
                        BlankAwareField(
                            label = bi(lang, "Examination findings", "जाँच निष्कर्ष"),
                            value = visit.examinationFindings
                        )
                        BlankAwareField(
                            label = bi(lang, "Available reports", "उपलब्ध रिपोर्ट"),
                            value = visit.availableReports
                        )
                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 6.dp))
                        BlankAwareField(
                            label = bi(lang, "Mental / emotional presentation", "मानसिक / भावनात्मक स्थिति"),
                            value = visit.mentalEmotionalPresentation,
                            provenance = Provenance.PATIENT_REPORTED
                        )
                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 6.dp))
                        BlankAwareField(
                            label = bi(lang, "Practitioner assessment", "चिकित्सक मूल्यांकन"),
                            value = visit.practitionerAssessment,
                            provenance = Provenance.PRACTITIONER_OBSERVED
                        )
                        BlankAwareField(
                            label = bi(lang, "Referrals", "रेफरल"),
                            value = visit.referrals
                        )
                        BlankAwareField(
                            label = bi(lang, "Follow-up plan", "फॉलो-अप योजना"),
                            value = visit.followUpPlan
                        )
                        BlankAwareField(
                            label = bi(lang, "Next follow-up date", "अगली फॉलो-अप तिथि"),
                            value = visit.nextFollowUpDate
                        )
                    }
                }
            }
        }
    }

    if (isCreatingNew) {
        VisitEditorDialog(
            caseId = caseId,
            existing = editingVisit,
            onDismiss = {
                isCreatingNew = false
                editingVisit = null
            },
            onSave = { visit ->
                if (editingVisit == null) onAddVisit(visit) else onUpdateVisit(visit)
                isCreatingNew = false
                editingVisit = null
            }
        )
    }
}

@Composable
private fun VisitEditorDialog(
    caseId: String,
    existing: ClinicalVisit?,
    onDismiss: () -> Unit,
    onSave: (ClinicalVisit) -> Unit
) {
    val lang = LocalAppLanguage.current
    var visitDate by rememberSaveable { mutableStateOf(existing?.visitDate ?: todayIso()) }
    var visitLabel by rememberSaveable { mutableStateOf(existing?.visitLabel.orEmpty()) }
    var chiefConcern by rememberSaveable { mutableStateOf(existing?.chiefConcern.orEmpty()) }
    var chiefProv by rememberSaveable { mutableStateOf(existing?.chiefConcernProvenance ?: Provenance.PATIENT_REPORTED) }
    var onset by rememberSaveable { mutableStateOf(existing?.onsetDurationCourse.orEmpty()) }
    var history by rememberSaveable { mutableStateOf(existing?.medicalHistory.orEmpty()) }
    var currentMeds by rememberSaveable { mutableStateOf(existing?.currentMedicines.orEmpty()) }
    var allergies by rememberSaveable { mutableStateOf(existing?.allergies.orEmpty()) }
    var histProv by rememberSaveable { mutableStateOf(existing?.historyProvenance ?: Provenance.PATIENT_REPORTED) }
    var physical by rememberSaveable { mutableStateOf(existing?.physicalPresentation.orEmpty()) }
    var exam by rememberSaveable { mutableStateOf(existing?.examinationFindings.orEmpty()) }
    var reports by rememberSaveable { mutableStateOf(existing?.availableReports.orEmpty()) }
    var physProv by rememberSaveable { mutableStateOf(existing?.physicalProvenance ?: Provenance.PRACTITIONER_OBSERVED) }
    var mental by rememberSaveable { mutableStateOf(existing?.mentalEmotionalPresentation.orEmpty()) }
    var assessment by rememberSaveable { mutableStateOf(existing?.practitionerAssessment.orEmpty()) }
    var referrals by rememberSaveable { mutableStateOf(existing?.referrals.orEmpty()) }
    var followUpPlan by rememberSaveable { mutableStateOf(existing?.followUpPlan.orEmpty()) }
    var nextFuDate by rememberSaveable { mutableStateOf(existing?.nextFollowUpDate.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) bi(lang, "New Clinical Visit", "नई नैदानिक विज़िट")
                else bi(lang, "Edit Visit #${existing.visitNumber}", "विज़िट #${existing.visitNumber} संपादित करें")
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = visitDate,
                    onValueChange = { visitDate = it },
                    label = { Text(bi(lang, "Visit date (YYYY-MM-DD)", "विज़िट तिथि")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = visitLabel,
                    onValueChange = { visitLabel = it },
                    label = { Text(bi(lang, "Visit label (optional)", "विज़िट शीर्षक (वैकल्पिक)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(bi(lang, "Source tag — Chief concern", "स्रोत — मुख्य समस्या"), style = MaterialTheme.typography.labelMedium)
                ProvenanceSelector(selected = chiefProv, onSelect = { chiefProv = it })
                OutlinedTextField(
                    value = chiefConcern,
                    onValueChange = { chiefConcern = it },
                    label = { Text(bi(lang, "Chief concern", "मुख्य समस्या")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("visit_chief_concern_input")
                )
                OutlinedTextField(
                    value = onset,
                    onValueChange = { onset = it },
                    label = { Text(bi(lang, "Onset, duration & course", "शुरुआत, अवधि एवं क्रम")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(bi(lang, "Source tag — History", "स्रोत — इतिहास"), style = MaterialTheme.typography.labelMedium)
                ProvenanceSelector(selected = histProv, onSelect = { histProv = it })
                OutlinedTextField(
                    value = history,
                    onValueChange = { history = it },
                    label = { Text(bi(lang, "Relevant medical history", "संबंधित चिकित्सा इतिहास")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currentMeds,
                    onValueChange = { currentMeds = it },
                    label = { Text(bi(lang, "Current medicines", "वर्तमान दवाएँ")) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text(bi(lang, "Allergies", "एलर्जी")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(bi(lang, "Source tag — Examination", "स्रोत — जाँच"), style = MaterialTheme.typography.labelMedium)
                ProvenanceSelector(selected = physProv, onSelect = { physProv = it })
                OutlinedTextField(
                    value = physical,
                    onValueChange = { physical = it },
                    label = { Text(bi(lang, "Physical presentation", "शारीरिक प्रस्तुति")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exam,
                    onValueChange = { exam = it },
                    label = { Text(bi(lang, "Examination findings", "जाँच निष्कर्ष")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reports,
                    onValueChange = { reports = it },
                    label = { Text(bi(lang, "Available reports", "उपलब्ध रिपोर्ट")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mental,
                    onValueChange = { mental = it },
                    label = { Text(bi(lang, "Patient-reported mental/emotional presentation", "रोगी द्वारा बताई मानसिक/भावनात्मक स्थिति")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assessment,
                    onValueChange = { assessment = it },
                    label = { Text(bi(lang, "Practitioner assessment", "चिकित्सक मूल्यांकन")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = referrals,
                    onValueChange = { referrals = it },
                    label = { Text(bi(lang, "Referrals", "रेफरल")) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = followUpPlan,
                    onValueChange = { followUpPlan = it },
                    label = { Text(bi(lang, "Follow-up plan", "फॉलो-अप योजना")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextFuDate,
                    onValueChange = { nextFuDate = it },
                    label = { Text(bi(lang, "Next follow-up date (optional YYYY-MM-DD)", "अगली फॉलो-अप तिथि")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    onSave(
                        ClinicalVisit(
                            id = existing?.id.orEmpty(),
                            caseId = caseId,
                            visitNumber = existing?.visitNumber ?: 0,
                            visitDate = visitDate.trim().ifEmpty { todayIso() },
                            visitLabel = visitLabel.trim(),
                            chiefConcern = chiefConcern.trim(),
                            chiefConcernProvenance = chiefProv,
                            onsetDurationCourse = onset.trim(),
                            medicalHistory = history.trim(),
                            currentMedicines = currentMeds.trim(),
                            allergies = allergies.trim(),
                            historyProvenance = histProv,
                            physicalPresentation = physical.trim(),
                            examinationFindings = exam.trim(),
                            availableReports = reports.trim(),
                            physicalProvenance = physProv,
                            mentalEmotionalPresentation = mental.trim(),
                            practitionerAssessment = assessment.trim(),
                            referrals = referrals.trim(),
                            followUpPlan = followUpPlan.trim(),
                            nextFollowUpDate = nextFuDate.trim(),
                            createdAtMillis = existing?.createdAtMillis ?: now,
                            updatedAtMillis = now
                        )
                    )
                },
                modifier = Modifier.testTag("visit_save_button")
            ) {
                Text(bi(lang, "Save Visit", "विज़िट सहेजें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(bi(lang, "Cancel", "रद्द करें")) }
        }
    )
}
