package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Provenance
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentStatus
import com.example.domain.model.VerificationStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val tsFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())
fun formatTimestamp(millis: Long?): String = if (millis == null || millis <= 0L) "—" else tsFormatter.format(Instant.ofEpochMilli(millis))
fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

@Composable
fun DossierCard(
    modifier: Modifier = Modifier,
    accentBarColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val desk = LocalDeskColors.current
    val shape = MaterialTheme.shapes.medium
    val cardModifier = if (onClick != null) {
        modifier.clip(shape).clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = cardModifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, desk.hairline)
    ) {
        Column {
            if (accentBarColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accentBarColor)
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    mono: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (mono) MonoDataFamily else MaterialTheme.typography.labelMedium.fontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TreatmentStatusPill(status: TreatmentStatus, modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    val desk = LocalDeskColors.current
    val (fg, bg) = when (status) {
        TreatmentStatus.DRAFT -> desk.draftFg to desk.draftBg
        TreatmentStatus.FINALISED -> desk.finalFg to desk.finalBg
        TreatmentStatus.AMENDED -> desk.amendedFg to desk.amendedBg
        TreatmentStatus.DISCONTINUED -> desk.discontinuedFg to desk.discontinuedBg
    }
    StatusPill(bi(lang, status.en, status.hi), fg, bg, modifier)
}

@Composable
fun TimeAccuracyPill(accuracy: TimeAccuracy, modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    val desk = LocalDeskColors.current
    val (fg, bg) = when (accuracy) {
        TimeAccuracy.EXACT -> desk.finalFg to desk.finalBg
        TimeAccuracy.APPROXIMATE -> desk.draftFg to desk.draftBg
        TimeAccuracy.UNKNOWN -> desk.warningFg to desk.warningBg
    }
    StatusPill(bi(lang, accuracy.en, accuracy.hi), fg, bg, modifier)
}

@Composable
fun VerificationPill(status: VerificationStatus, modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    val desk = LocalDeskColors.current
    val (fg, bg) = when (status) {
        VerificationStatus.VERIFIED_FROM_SOURCE -> desk.finalFg to desk.finalBg
        VerificationStatus.UNVERIFIED -> desk.warningFg to desk.warningBg
        VerificationStatus.ORAL_TRADITION -> desk.amendedFg to desk.amendedBg
    }
    StatusPill(bi(lang, status.en, status.hi), fg, bg, modifier)
}

@Composable
fun ProvenanceBadge(provenance: Provenance, modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val (fg, bg) = when (provenance) {
        Provenance.PATIENT_REPORTED -> cs.onPrimaryContainer to cs.primaryContainer
        Provenance.PRACTITIONER_OBSERVED -> cs.onTertiaryContainer to cs.tertiaryContainer
        Provenance.DOCUMENTED_IN_REPORT -> cs.onSecondaryContainer to cs.secondaryContainer
    }
    StatusPill(bi(lang, provenance.en, provenance.hi), fg, bg, modifier)
}

@Composable
fun CalculatedBadge(label: String = "CALCULATED", modifier: Modifier = Modifier) {
    val desk = LocalDeskColors.current
    StatusPill(label, desk.calculatedFg, desk.calculatedBg, modifier, mono = true)
}

@Composable
fun DemoBadge(modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    val desk = LocalDeskColors.current
    StatusPill(bi(lang, "DEMO · FICTIONAL", "डेमो · काल्पनिक"), desk.warningFg, desk.warningBg, modifier, mono = true)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProvenanceSelector(
    selected: Provenance,
    onSelect: (Provenance) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Provenance.entries.forEach { p ->
            FilterChip(
                selected = selected == p,
                onClick = { onSelect(p) },
                label = { Text(bi(lang, p.en, p.hi), style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@Composable
fun BlankAwareField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    provenance: Provenance? = null
) {
    val lang = LocalAppLanguage.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            if (provenance != null) {
                ProvenanceBadge(provenance)
            }
        }
        Spacer(Modifier.height(2.dp))
        if (value.isBlank()) {
            Text(
                text = bi(lang, "— (left blank)", "— (खाली)"),
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.outline
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun NoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
    icon: ImageVector = if (isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.Info
) {
    val desk = LocalDeskColors.current
    val fg = if (isWarning) desk.warningFg else desk.calculatedFg
    val bg = if (isWarning) desk.warningBg else desk.calculatedBg
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fg
            )
        }
    }
}

@Composable
fun SectionRuleHeader(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .background(accent, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
fun LanguageToggleButton(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onToggle),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, LocalDeskColors.current.hairline),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = if (language == AppLanguage.EN) "EN / हि" else "हि / EN",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoDataFamily, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
