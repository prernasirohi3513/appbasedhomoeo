package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.astrology.VedicConstants
import com.example.domain.model.ChartVersion
import com.example.domain.model.DatedObservation
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.UpaayEntry
import com.example.domain.model.VerificationStatus
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.VerificationPill
import com.example.ui.components.todayIso
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import java.util.UUID

@Composable
fun JyotishNotesTab(
    caseId: String,
    jyotish: JyotishNotesRecord,
    selectedChart: ChartVersion?,
    onSaveNotes: (JyotishNotesRecord) -> Unit,
    onCopyFact: (chartVersion: Int, category: String, factText: String) -> Unit,
    onRemoveFact: (String) -> Unit,
    onAddObservation: (DatedObservation) -> Unit,
    onRemoveObservation: (String) -> Unit,
    onAddUpaay: (UpaayEntry) -> Unit,
    onRemoveUpaay: (String) -> Unit,
    onOpenSuggestedUpaay: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    var obsText by rememberSaveable(caseId) { mutableStateOf(jyotish.bhavGrahDashaObservations) }
    var family by rememberSaveable(caseId) { mutableStateOf(jyotish.lifeThemeFamily) }
    var education by rememberSaveable(caseId) { mutableStateOf(jyotish.lifeThemeEducation) }
    var work by rememberSaveable(caseId) { mutableStateOf(jyotish.lifeThemeWork) }
    var relationships by rememberSaveable(caseId) { mutableStateOf(jyotish.lifeThemeRelationships) }
    var habits by rememberSaveable(caseId) { mutableStateOf(jyotish.lifeThemePersonalHabits) }
    var traditional by rememberSaveable(caseId) { mutableStateOf(jyotish.traditionalInterpretation) }
    var alternative by rememberSaveable(caseId) { mutableStateOf(jyotish.alternativeInterpretations) }

    var showFactPicker by rememberSaveable { mutableStateOf(false) }
    var showObsDialog by rememberSaveable { mutableStateOf(false) }
    var showUpaayDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Jyotish Notes & Life Sketch", "ज्योतिष टिप्पणियाँ एवं जीवन रूपरेखा"),
                    accent = cs.secondary,
                    trailing = {
                        Button(
                            onClick = {
                                onSaveNotes(
                                    jyotish.copy(
                                        bhavGrahDashaObservations = obsText.trim(),
                                        lifeThemeFamily = family.trim(),
                                        lifeThemeEducation = education.trim(),
                                        lifeThemeWork = work.trim(),
                                        lifeThemeRelationships = relationships.trim(),
                                        lifeThemePersonalHabits = habits.trim(),
                                        traditionalInterpretation = traditional.trim(),
                                        alternativeInterpretations = alternative.trim()
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = cs.secondary),
                            modifier = Modifier.testTag("save_jyotish_notes_button")
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(lang, "Save Notes", "सहेजें"))
                        }
                    }
                )
            }

            // Copied calculated chart facts (kept visibly separate from practitioner prose)
            item {
                DossierCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi(lang, "Copied Chart References (Calculated Facts)", "कॉपी किए गए गणना-आधारित तथ्य"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = bi(
                                    lang,
                                    "Stored separately from your written interpretation prose.",
                                    "आपकी लिखित व्याख्या से अलग सहेजे गए।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showFactPicker = true },
                            enabled = selectedChart != null,
                            modifier = Modifier.testTag("add_chart_reference_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(lang, "Add chart reference", "तथ्य जोड़ें"))
                        }
                    }
                    if (jyotish.chartFactRefs.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (selectedChart == null) {
                                bi(lang, "Calculate a chart first to manually copy facts here.", "तथ्य जोड़ने के लिए पहले कुंडली गणना करें।")
                            } else {
                                bi(lang, "No chart facts copied yet.", "अभी कोई तथ्य कॉपी नहीं किया गया।")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.outline
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            jyotish.chartFactRefs.forEach { ref ->
                                Surface(
                                    color = desk.calculatedBg.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, desk.calculatedFg.copy(alpha = 0.25f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            CalculatedBadge("CALCULATED · v${ref.chartVersionNumber} · ${ref.category.uppercase()}")
                                            Spacer(Modifier.height(3.dp))
                                            Text(ref.factText, style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { onRemoveFact(ref.id) }) {
                                            Icon(Icons.Outlined.Close, contentDescription = bi(lang, "Remove", "हटाएँ"), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Editable practitioner interpretation prose templates
            item {
                DossierCard(accentBarColor = cs.secondary) {
                    Text(
                        text = bi(lang, "Practitioner’s Prose Notes (English or Hindi)", "चिकित्सक की व्याख्या (अंग्रेज़ी या हिन्दी)"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = obsText,
                        onValueChange = { obsText = it },
                        label = { Text(bi(lang, "Bhav, grah & dasha observations", "भाव, ग्रह एवं दशा अवलोकन")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(bi(lang, "Life Themes", "जीवन के क्षेत्र"), style = MaterialTheme.typography.titleSmall, color = cs.secondary)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = family, onValueChange = { family = it }, label = { Text(bi(lang, "Family", "परिवार")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = education, onValueChange = { education = it }, label = { Text(bi(lang, "Education", "शिक्षा")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = work, onValueChange = { work = it }, label = { Text(bi(lang, "Work / vocation", "कार्य / व्यवसाय")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = relationships, onValueChange = { relationships = it }, label = { Text(bi(lang, "Relationships", "संबंध")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = habits, onValueChange = { habits = it }, label = { Text(bi(lang, "Personal habits & temperament notes", "व्यक्तिगत आदतें")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = traditional,
                        onValueChange = { traditional = it },
                        label = { Text(bi(lang, "Traditional interpretation", "पारंपरिक व्याख्या")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = alternative,
                        onValueChange = { alternative = it },
                        label = { Text(bi(lang, "Alternative interpretations", "वैकल्पिक व्याख्याएँ")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Dated co-occurrence observations
            item {
                DossierCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi(lang, "Dated Observations", "तिथिवार अवलोकन"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = bi(
                                    lang,
                                    "Records that a patient-reported experience coincided with a period. Does not claim dasha caused the experience.",
                                    "केवल यह दर्ज करता है कि अनुभव किसी अवधि के दौरान हुआ; दशा को कारण नहीं मानता।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { showObsDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(lang, "Add", "जोड़ें"))
                        }
                    }
                    if (jyotish.datedObservations.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        jyotish.datedObservations.forEachIndexed { idx, o ->
                            if (idx > 0) HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 6.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${o.dateOrPeriod}${if (o.linkedDashaTag.isNotBlank()) " · ${o.linkedDashaTag}" else ""}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoDataFamily),
                                        color = cs.secondary
                                    )
                                    Text(o.patientReportedExperience, style = MaterialTheme.typography.bodySmall)
                                    if (o.notes.isNotBlank()) {
                                        Text(o.notes, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                    Text(
                                        text = bi(lang, "Dated observation only — non-causal.", "केवल तिथिवार अवलोकन।"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.outline
                                    )
                                }
                                IconButton(onClick = { onRemoveObservation(o.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = bi(lang, "Remove", "हटाएँ"), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Optional cultural or spiritual upaay
            item {
                DossierCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bi(lang, "Optional Cultural / Spiritual Upaay", "वैकल्पिक सांस्कृतिक / आध्यात्मिक उपाय"),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { showUpaayDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(lang, "Add Upaay", "उपाय जोड़ें"))
                        }
                    }
                    if (onOpenSuggestedUpaay != null && selectedChart != null) {
                        TextButton(onClick = onOpenSuggestedUpaay) {
                            Text(bi(lang, "View Kundli-Suggested Upaay →", "कुंडली आधारित उपाय देखें →"))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    NoticeBanner(
                        text = bi(
                            lang,
                            "Traditional or cultural practices are stored strictly separately from medical instructions. They are not claimed to treat disease or replace clinical care, and are excluded from clinical printouts.",
                            "पारंपरिक/सांस्कृतिक अभ्यास चिकित्सा निर्देशों से अलग रखे जाते हैं। ये किसी रोग का उपचार करने या चिकित्सा देखभाल का विकल्प होने का दावा नहीं करते।"
                        ),
                        isWarning = true
                    )
                    if (jyotish.upaayEntries.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        jyotish.upaayEntries.forEachIndexed { idx, u ->
                            if (idx > 0) HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        VerificationPill(u.verificationStatus)
                                        Text(u.notedDate, style = MaterialTheme.typography.labelSmall, color = cs.outline)
                                    }
                                    Text(u.practice, style = MaterialTheme.typography.titleSmall)
                                    if (u.reasonForNoting.isNotBlank()) {
                                        Text("${bi(lang, "Reason", "कारण")}: ${u.reasonForNoting}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    val citation = listOfNotNull(
                                        u.sourceText.takeIf(String::isNotBlank),
                                        u.edition.takeIf(String::isNotBlank),
                                        u.chapterOrVerse.takeIf(String::isNotBlank)
                                    ).joinToString(" · ")
                                    if (citation.isNotBlank()) {
                                        Text("${bi(lang, "Source", "स्रोत")}: $citation", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onRemoveUpaay(u.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = bi(lang, "Remove", "हटाएँ"), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFactPicker && selectedChart != null) {
        ChartFactPickerDialog(
            chart = selectedChart,
            onDismiss = { showFactPicker = false },
            onPick = { cat, fact ->
                onCopyFact(selectedChart.versionNumber, cat, fact)
                showFactPicker = false
            }
        )
    }

    if (showObsDialog) {
        AddDatedObservationDialog(
            onDismiss = { showObsDialog = false },
            onAdd = {
                onAddObservation(it)
                showObsDialog = false
            }
        )
    }

    if (showUpaayDialog) {
        AddUpaayDialog(
            onDismiss = { showUpaayDialog = false },
            onAdd = {
                onAddUpaay(it)
                showUpaayDialog = false
            }
        )
    }
}

@Composable
private fun ChartFactPickerDialog(
    chart: ChartVersion,
    onDismiss: () -> Unit,
    onPick: (category: String, factText: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val facts = remember(chart) {
        buildList<Pair<String, String>> {
            val c = chart.computed
            c.lagna?.let { l ->
                add("Lagna" to "Lagna: ${VedicConstants.rashi(l.rashiIndex).sanskrit} ${l.dmsInRashi} • ${VedicConstants.nakshatra(l.nakshatraIndex).nameEn} Pada ${l.pada}")
            }
            c.grahas.forEach { g ->
                val gm = VedicConstants.grah(g.id)
                add("Placement" to "${gm.sanskrit}${if (g.isRetrograde) " (R)" else ""}: ${VedicConstants.rashi(g.rashiIndex).sanskrit} ${g.dmsInRashi} • Bhav ${g.bhav ?: "—"} • ${VedicConstants.nakshatra(g.nakshatraIndex).nameEn} Pada ${g.pada}")
            }
            c.dasha?.mahadashas?.forEach { md ->
                add("Dasha" to "${VedicConstants.grah(md.lordId).sanskrit} Mahadasha: ${md.startDate} to ${md.endDate} (${md.years}y)")
            }
            c.unknownTimeRanges.forEach { r ->
                add("Day Span" to "${VedicConstants.grah(r.id).sanskrit} (00:00–23:59): ${VedicConstants.rashi(r.startRashiIndex).sanskrit} ${r.startDms} → ${VedicConstants.rashi(r.endRashiIndex).sanskrit} ${r.endDms}")
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Add Chart Reference (v${chart.versionNumber})", "गणना तथ्य जोड़ें (v${chart.versionNumber})")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                facts.forEach { (cat, text) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(cat, text) }
                            .padding(vertical = 8.dp)
                    ) {
                        CalculatedBadge(cat.uppercase())
                        Spacer(Modifier.height(2.dp))
                        Text(text, style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(color = LocalDeskColors.current.hairline)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(bi(lang, "Close", "बंद करें")) }
        }
    )
}

@Composable
private fun AddDatedObservationDialog(
    onDismiss: () -> Unit,
    onAdd: (DatedObservation) -> Unit
) {
    val lang = LocalAppLanguage.current
    var dateOrPeriod by rememberSaveable { mutableStateOf(todayIso()) }
    var experience by rememberSaveable { mutableStateOf("") }
    var dashaTag by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Add Dated Observation", "तिथिवार अवलोकन जोड़ें")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dateOrPeriod, onValueChange = { dateOrPeriod = it }, label = { Text(bi(lang, "Date or period *", "तिथि या अवधि *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text(bi(lang, "Patient-reported experience *", "रोगी द्वारा बताया अनुभव *")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dashaTag, onValueChange = { dashaTag = it }, label = { Text(bi(lang, "Dasha period tag (optional)", "दशा अवधि (वैकल्पिक)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(bi(lang, "Notes", "टिप्पणी")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        DatedObservation(
                            id = UUID.randomUUID().toString(),
                            dateOrPeriod = dateOrPeriod.trim(),
                            patientReportedExperience = experience.trim(),
                            linkedDashaTag = dashaTag.trim(),
                            notes = notes.trim(),
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                enabled = dateOrPeriod.isNotBlank() && experience.isNotBlank()
            ) { Text(bi(lang, "Save", "सहेजें")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(lang, "Cancel", "रद्द करें")) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddUpaayDialog(
    onDismiss: () -> Unit,
    onAdd: (UpaayEntry) -> Unit
) {
    val lang = LocalAppLanguage.current
    var practice by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    var edition by rememberSaveable { mutableStateOf("") }
    var chapter by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf(VerificationStatus.UNVERIFIED) }
    var notedDate by rememberSaveable { mutableStateOf(todayIso()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Add Optional Upaay Note", "वैकल्पिक उपाय जोड़ें")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = practice, onValueChange = { practice = it }, label = { Text(bi(lang, "Practice *", "अभ्यास / उपाय *")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(bi(lang, "Reason for noting", "लिखने का कारण")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text(bi(lang, "Source text (only if known)", "स्रोत ग्रंथ")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = edition, onValueChange = { edition = it }, label = { Text(bi(lang, "Edition", "संस्करण")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text(bi(lang, "Chapter or verse", "अध्याय या श्लोक")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notedDate, onValueChange = { notedDate = it }, label = { Text(bi(lang, "Date noted", "तिथि")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(bi(lang, "Verification status", "सत्यापन स्थिति"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VerificationStatus.entries.forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(bi(lang, s.en, s.hi), style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        UpaayEntry(
                            id = UUID.randomUUID().toString(),
                            practice = practice.trim(),
                            reasonForNoting = reason.trim(),
                            sourceText = source.trim(),
                            edition = edition.trim(),
                            chapterOrVerse = chapter.trim(),
                            verificationStatus = status,
                            notedDate = notedDate.trim().ifEmpty { todayIso() },
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                enabled = practice.isNotBlank()
            ) { Text(bi(lang, "Save", "सहेजें")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(lang, "Cancel", "रद्द करें")) } }
    )
}
