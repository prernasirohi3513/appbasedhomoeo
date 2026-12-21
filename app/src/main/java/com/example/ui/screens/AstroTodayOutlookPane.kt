package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.astrology.AstroHomeopathyReport
import com.example.astrology.FocusLevel
import com.example.astrology.LikelyComplaint
import com.example.astrology.SuggestedUpaay
import com.example.astrology.TransitHighlight
import com.example.domain.model.UpaayEntry
import com.example.domain.model.VerificationStatus
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.todayIso
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AstroTodayOutlookPane(
    report: AstroHomeopathyReport,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onOpenKundliTab: () -> Unit,
    existingUpaays: List<UpaayEntry>,
    onSaveUpaay: (UpaayEntry) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current
    val outlook = report.outlook
    val systemToday = remember { LocalDate.now() }

    var showCustomDate by rememberSaveable { mutableStateOf(false) }
    var dateInput by remember(selectedDate) { mutableStateOf(selectedDate.toString()) }
    var dateError by remember { mutableStateOf<String?>(null) }

    val savedPractices = remember(existingUpaays) {
        existingUpaays.map { it.practice.trim().lowercase(Locale.US) }.toSet()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                SectionRuleHeader(
                    title = bi(
                        lang,
                        if (outlook.isToday) "Today's Kundli Health Outlook" else "Kundli Health Outlook · ${outlook.datePretty}",
                        if (outlook.isToday) "आज की कुंडली स्वास्थ्य अनुमान" else "कुंडली स्वास्थ्य अनुमान · ${outlook.datePretty}"
                    ),
                    accent = cs.primary
                )

                // Plain-language top summary card
                DossierCard(accentBarColor = cs.primary) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalculatedBadge(
                            if (outlook.isToday) bi(lang, "TODAY · ${outlook.datePretty}", "आज · ${outlook.datePretty}")
                            else outlook.datePretty
                        )
                        outlook.ageOnDate?.let { age ->
                            StatusPill(
                                text = bi(lang, "Age ${age.en}", "आयु ${age.hi}"),
                                fg = cs.onPrimaryContainer,
                                bg = cs.primaryContainer,
                                mono = true
                            )
                        }
                        StatusPill(
                            text = "CHART v${report.chartVersionNumber}",
                            fg = cs.onSurfaceVariant,
                            bg = cs.surfaceContainerHigh,
                            mono = true
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = outlook.headline.get(lang),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = cs.onSurface,
                        modifier = Modifier.testTag("outlook_headline_text")
                    )

                    outlook.activePeriodSummary?.let { period ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, desk.hairline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = bi(lang, "ACTIVE KUNDLI PERIOD", "सक्रिय कुंडली अवधि (दशा)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = period.get(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface
                                )
                                outlook.activePratyantarLine?.let { pd ->
                                    Text(
                                        text = pd.get(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = bi(lang, "Check another visit date:", "अन्य तिथि के लिए देखें:"),
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedDate == systemToday,
                            onClick = { onSelectDate(systemToday) },
                            label = { Text(bi(lang, "Today", "आज")) },
                            modifier = Modifier.testTag("outlook_date_today")
                        )
                        FilterChip(
                            selected = selectedDate == systemToday.minusMonths(1),
                            onClick = { onSelectDate(systemToday.minusMonths(1)) },
                            label = { Text(bi(lang, "-1 mo", "-1 माह")) }
                        )
                        FilterChip(
                            selected = selectedDate == systemToday.plusMonths(1),
                            onClick = { onSelectDate(systemToday.plusMonths(1)) },
                            label = { Text(bi(lang, "+1 mo", "+1 माह")) },
                            modifier = Modifier.testTag("outlook_date_plus1mo")
                        )
                        FilterChip(
                            selected = selectedDate == systemToday.plusMonths(6),
                            onClick = { onSelectDate(systemToday.plusMonths(6)) },
                            label = { Text(bi(lang, "+6 mo", "+6 माह")) }
                        )
                        FilterChip(
                            selected = showCustomDate,
                            onClick = { showCustomDate = !showCustomDate },
                            leadingIcon = {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(bi(lang, "Pick date", "तिथि चुनें")) }
                        )
                    }

                    if (showCustomDate) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = dateInput,
                                onValueChange = {
                                    dateInput = it
                                    dateError = null
                                },
                                label = { Text(bi(lang, "Date (YYYY-MM-DD)", "तिथि (YYYY-MM-DD)")) },
                                singleLine = true,
                                isError = dateError != null,
                                supportingText = dateError?.let { err -> { Text(err) } },
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val parsed = runCatching { LocalDate.parse(dateInput.trim()) }.getOrNull()
                                    if (parsed != null) {
                                        onSelectDate(parsed)
                                        showCustomDate = false
                                    } else {
                                        dateError = bi(lang, "Use YYYY-MM-DD", "YYYY-MM-DD में लिखें")
                                    }
                                }
                            ) {
                                Text(bi(lang, "Apply", "लागू करें"))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                NoticeBanner(
                    text = bi(
                        lang,
                        "Traditional Jyotish outlook for practitioner preparation — NOT a medical diagnosis or guaranteed illness. Always confirm by examining the patient. No potency or dose is suggested.",
                        "यह चिकित्सक की तैयारी के लिए पारंपरिक ज्योतिष अनुमान है — यह चिकित्सीय निदान या निश्चित भविष्यवाणी नहीं है। हमेशा मरीज़ की जांच से पुष्टि करें। कोई पोटेंसी या खुराक नहीं दी गई है।"
                    ),
                    isWarning = true
                )
            }

            if (outlook.isUnknownTime) {
                item(key = "unknown_time") {
                    DossierCard(accentBarColor = cs.secondary) {
                        Text(
                            text = bi(
                                lang,
                                "Birth time is marked Unknown (noon is not substituted). Exact Dasha sub-periods and house transits need birth time.",
                                "जन्म समय अज्ञात है (दोपहर स्वतः नहीं ली गई)। सटीक दशा और भाव गोचर के लिए जन्म समय आवश्यक है।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenKundliTab) {
                            Text(bi(lang, "Add Birth Time in Kundli", "कुंडली में जन्म समय जोड़ें"))
                        }
                    }
                }
            }

            item(key = "complaints_heading") {
                Text(
                    text = bi(
                        lang,
                        "What the Patient May Come With",
                        "मरीज़ किन तकलीफों के साथ आ सकता है"
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
            }

            itemsIndexed(outlook.likelyComplaints, key = { _, c -> c.id }) { index, complaint ->
                LikelyComplaintCard(rank = index + 1, complaint = complaint)
            }

            outlook.todayUpaay?.let { upaay ->
                item(key = "today_upaay") {
                    Text(
                        text = bi(lang, "Recommended Upaay for This Period", "इस अवधि का मुख्य सरल उपाय"),
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    TodayUpaayCard(
                        upaay = upaay,
                        isSaved = upaay.practice.en.trim().lowercase(Locale.US) in savedPractices ||
                            upaay.practice.hi.trim().lowercase(Locale.US) in savedPractices,
                        onSave = {
                            onSaveUpaay(
                                UpaayEntry(
                                    id = UUID.randomUUID().toString(),
                                    practice = upaay.practice.get(lang),
                                    reasonForNoting = "${upaay.title.get(lang)} (${upaay.triggerLabel.get(lang)}): ${upaay.whyItHelps.get(lang)}",
                                    sourceText = "Traditional Jyotish outlook (Chart v${report.chartVersionNumber})",
                                    verificationStatus = VerificationStatus.ORAL_TRADITION,
                                    notedDate = todayIso(),
                                    createdAtMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    )
                }
            }

            if (outlook.activeTransits.isNotEmpty()) {
                item(key = "transits_section") {
                    DossierCard(accentBarColor = cs.secondary) {
                        Text(
                            text = bi(
                                lang,
                                "Current Planetary Transits (Gochar) on ${outlook.datePretty}",
                                "${outlook.datePretty} के प्रमुख ग्रह गोचर"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = bi(
                                lang,
                                "Where the major planets are moving in the sky today compared to this Kundli:",
                                "आज प्रमुख ग्रह आकाश में इस कुंडली के किस भाव से गुजर रहे हैं:"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        outlook.activeTransits.forEachIndexed { idx, tr ->
                            if (idx > 0) HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                            TransitRow(tr)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LikelyComplaintCard(
    rank: Int,
    complaint: LikelyComplaint
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    val (pillFg, pillBg) = when (complaint.likelihood) {
        FocusLevel.HIGHER -> desk.warningFg to desk.warningBg
        FocusLevel.MODERATE -> desk.draftFg to desk.draftBg
        FocusLevel.GENERAL -> desk.finalFg to desk.finalBg
    }

    DossierCard(accentBarColor = if (complaint.likelihood == FocusLevel.HIGHER) desk.warningFg else cs.tertiary) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StatusPill("#$rank", cs.onPrimaryContainer, cs.primaryContainer, mono = true)
            StatusPill(bi(lang, complaint.likelihood.en, complaint.likelihood.hi), pillFg, pillBg)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = complaint.title.get(lang),
            style = MaterialTheme.typography.titleLarge,
            color = cs.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${bi(lang, "Common signs", "सामान्य लक्षण")}: ${complaint.everydaySymptoms.get(lang)}",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )

        if (complaint.whySteps.isNotEmpty()) {
            HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 10.dp))
            Text(
                text = bi(lang, "WHY AS PER KUNDLI (IN SIMPLE WORDS)", "कुंडली के अनुसार कारण (सरल भाषा में)"),
                style = MaterialTheme.typography.labelSmall,
                color = cs.secondary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                complaint.whySteps.forEach { step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "•  ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = step.get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (complaint.suggestedRemedies.isNotEmpty()) {
            HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 10.dp))
            Text(
                text = bi(lang, "MEDICINES TO STUDY FOR THIS (NO DOSE)", "इसके लिए अध्ययन हेतु दवाएँ (बिना खुराक)"),
                style = MaterialTheme.typography.labelSmall,
                color = cs.tertiary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                complaint.suggestedRemedies.forEach { rem ->
                    Surface(
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, desk.hairline),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = rem.remedy.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.tertiary
                            )
                            Text(
                                text = rem.reason.get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayUpaayCard(
    upaay: SuggestedUpaay,
    isSaved: Boolean,
    onSave: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    DossierCard(accentBarColor = cs.secondary) {
        Text(upaay.title.get(lang), style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${upaay.triggerLabel.get(lang)} · ${upaay.dayAndSymbol.get(lang)}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoDataFamily),
            color = cs.secondary
        )
        Spacer(Modifier.height(8.dp))
        Text(upaay.practice.get(lang), style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${bi(lang, "Why it helps", "क्यों सहायक है")}: ${upaay.whyItHelps.get(lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onSave, enabled = !isSaved) {
            Icon(
                imageVector = if (isSaved) Icons.Outlined.Check else Icons.Outlined.BookmarkAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (isSaved) bi(lang, "Saved to Upaay Notes", "उपाय टिप्पणियों में सहेजा गया")
                else bi(lang, "Save to Upaay Notes", "उपाय टिप्पणियों में सहेजें")
            )
        }
    }
}

@Composable
private fun TransitRow(tr: TransitHighlight) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr.headline.get(lang),
                style = MaterialTheme.typography.titleSmall,
                color = if (tr.isSensitive) desk.warningFg else cs.onSurface,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            if (tr.isSensitive) {
                StatusPill(bi(lang, "Watch", "ध्यान दें"), desk.warningFg, desk.warningBg)
            }
        }
        Text(
            text = tr.simpleMeaning.get(lang),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
    }
}
