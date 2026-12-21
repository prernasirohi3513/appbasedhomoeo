package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.astrology.AgePeriodGuidance
import com.example.astrology.AstroHomeopathyReport
import com.example.astrology.AstroVisitOutlookEngine.formatPrettyIso
import com.example.astrology.FocusLevel
import com.example.astrology.PeriodPhase
import com.example.astrology.SubPeriodGuidance
import com.example.astrology.VedicConstants
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily

private enum class TimelineFilter(val en: String, val hi: String) {
    CURRENT_UPCOMING("Current & Upcoming", "वर्तमान व आगामी"),
    ALL("All Ages", "सभी आयु"),
    PAST("Past", "बीता हुआ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AstroAgeTimelinePane(
    report: AstroHomeopathyReport,
    onOpenKundliTab: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    var filter by rememberSaveable { mutableStateOf(TimelineFilter.CURRENT_UPCOMING) }
    var expandedKey by rememberSaveable(report.chartVersionNumber) { mutableStateOf<String?>(null) }

    val filtered = remember(report.agePeriods, filter) {
        when (filter) {
            TimelineFilter.ALL -> report.agePeriods
            TimelineFilter.CURRENT_UPCOMING -> report.agePeriods.filter { it.phase != PeriodPhase.PAST }
            TimelineFilter.PAST -> report.agePeriods.filter { it.phase == PeriodPhase.PAST }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Date & Age-Period Study Timeline", "तिथि एवं आयु-अवधि अध्ययन क्रम"),
                    accent = cs.secondary
                )
                ChartStudyHeader(report)
                Spacer(Modifier.height(8.dp))
                NoticeBanner(
                    text = bi(
                        lang,
                        "Maps your Vimshottari Mahadasha and Antardasha dates to traditional Jyotish health-sensitivity themes, Materia Medica study remedies (no potency/dose), and supportive upaay. These are traditional interpretive themes — NOT medical disease predictions or prescriptions.",
                        "यह आपकी विंशोत्तरी महादशा और अंतर्दशा तिथियों को पारंपरिक ज्योतिष स्वास्थ्य-संवेदनशीलता विषयों, होम्योपैथी अध्ययन संदर्भ (बिना पोटेंसी/खुराक) और उपायों से जोड़ता है। यह रोग की भविष्यवाणी या चिकित्सीय निदान नहीं है।"
                    ),
                    isWarning = true
                )
            }

            if (report.isUnknownTime || report.agePeriods.isEmpty()) {
                item {
                    DossierCard(accentBarColor = cs.secondary) {
                        val nakList = report.possibleNakshatras.joinToString(", ") {
                            VedicConstants.nakshatra(it).label(lang)
                        }
                        Text(
                            text = bi(
                                lang,
                                "Exact Vimshottari Mahadasha & Antardasha dates cannot be computed because birth time is Unknown (noon is never substituted). Possible Chandra nakshatras on ${report.dateOfBirth}: $nakList.",
                                "जन्म समय अज्ञात होने के कारण सटीक दशा तिथियाँ निर्धारित नहीं की जा सकतीं। संभावित चन्द्र नक्षत्र: $nakList।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onOpenKundliTab) {
                            Text(bi(lang, "Update Birth Time in Kundli", "कुंडली में जन्म समय जोड़ें"))
                        }
                    }
                }
                return@LazyColumn
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TimelineFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(bi(lang, f.en, f.hi)) }
                        )
                    }
                }
            }

            items(filtered, key = { "${it.lordId}_${it.startDate}" }) { period ->
                val key = "${period.lordId}_${period.startDate}"
                val expanded = expandedKey == key || (expandedKey == null && period.phase == PeriodPhase.CURRENT)
                MahadashaPeriodCard(
                    period = period,
                    expanded = expanded,
                    onToggle = { expandedKey = if (expanded) "" else key }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MahadashaPeriodCard(
    period: AgePeriodGuidance,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current
    val lord = VedicConstants.grah(period.lordId)

    val (focusFg, focusBg) = when (period.focusLevel) {
        FocusLevel.HIGHER -> desk.warningFg to desk.warningBg
        FocusLevel.MODERATE -> desk.draftFg to desk.draftBg
        FocusLevel.GENERAL -> desk.finalFg to desk.finalBg
    }

    DossierCard(accentBarColor = if (period.phase == PeriodPhase.CURRENT) cs.secondary else desk.hairline) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = bi(
                            lang,
                            "${lord.sanskrit} Mahadasha (${period.years}y)",
                            "${lord.hindi} महादशा (${period.years} वर्ष)"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (period.phase == PeriodPhase.CURRENT) cs.secondary else cs.onSurface
                    )
                    if (period.phase == PeriodPhase.CURRENT) {
                        CalculatedBadge(bi(lang, "CURRENT AGE", "वर्तमान आयु"))
                    }
                }
                Text(
                    text = "${period.ageRange.get(lang)}  ·  ${formatPrettyIso(period.startDate)} → ${formatPrettyIso(period.endDate)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoDataFamily),
                    color = cs.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(bi(lang, period.focusLevel.en, period.focusLevel.hi), focusFg, focusBg)
                    StatusPill(bi(lang, period.phase.en, period.phase.hi), cs.onSurfaceVariant, cs.surfaceContainerHigh)
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = bi(lang, "Toggle details", "विवरण खोलें/बंद करें")
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = period.lordChartRole.get(lang),
            style = MaterialTheme.typography.labelSmall,
            color = cs.outline
        )
        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = bi(lang, "POSSIBLE HEALTH AREAS IN THIS PERIOD", "इस अवधि के संभावित स्वास्थ्य विषय"),
            style = MaterialTheme.typography.labelSmall,
            color = cs.secondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(period.healthThemes.get(lang), style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(10.dp))
        Text(
            text = bi(lang, "MEDICINES TO STUDY (NO DOSE/POTENCY)", "अध्ययन हेतु दवाएँ (बिना खुराक/पोटेंसी)"),
            style = MaterialTheme.typography.labelSmall,
            color = cs.tertiary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        period.remedies.forEach { r ->
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text("• ${r.remedy.name}", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Text(r.reason.get(lang), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = bi(lang, "UPAAY FOR THIS AGE PERIOD", "इस आयु-अवधि का उपाय"),
            style = MaterialTheme.typography.labelSmall,
            color = cs.secondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(period.upaayPractice.get(lang), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = period.upaayWhyForAge.get(lang),
            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
            color = cs.onSurfaceVariant
        )

        val activeSubs = remember(period.subPeriods) { period.subPeriods.filter { !it.endedBeforeBirth } }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(150)) + expandVertically(tween(190)),
            exit = fadeOut(tween(110)) + shrinkVertically(tween(170))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = desk.hairline)
                Text(
                    text = bi(
                        lang,
                        "Antardasha Sub-Periods (${activeSubs.size})",
                        "अंतर्दशा उप-अवधियाँ (${activeSubs.size})"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.primary
                )
                activeSubs.forEach { sub ->
                    AntardashaSubCard(sub)
                }
            }
        }
    }
}

@Composable
private fun AntardashaSubCard(sub: SubPeriodGuidance) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current
    val mdG = VedicConstants.grah(sub.mahadashaLordId)
    val adG = VedicConstants.grah(sub.antardashaLordId)

    Surface(
        color = if (sub.phase == PeriodPhase.CURRENT) cs.secondaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (sub.phase == PeriodPhase.CURRENT) cs.secondary.copy(alpha = 0.45f) else desk.hairline
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${mdG.shortLabel(lang)} / ${adG.shortLabel(lang)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (sub.phase == PeriodPhase.CURRENT) cs.secondary else cs.onSurface
                )
                if (sub.phase == PeriodPhase.CURRENT) {
                    CalculatedBadge(bi(lang, "ACTIVE", "वर्तमान"))
                }
            }
            Text(
                text = "${sub.ageRange.get(lang)}  ·  ${formatPrettyIso(sub.startDate)} → ${formatPrettyIso(sub.endDate)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoDataFamily),
                color = cs.primary
            )
            Text(
                text = "${bi(lang, "Themes", "विषय")}: ${sub.healthThemes.get(lang)}",
                style = MaterialTheme.typography.bodySmall
            )
            sub.remedies.forEach { r ->
                Text(
                    text = "• ${r.remedy.name}: ${r.reason.get(lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            if (sub.upaayHint.en.isNotBlank()) {
                Text(
                    text = "${bi(lang, "Upaay", "उपाय")}: ${sub.upaayHint.get(lang)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = cs.outline
                )
            }
        }
    }
}
