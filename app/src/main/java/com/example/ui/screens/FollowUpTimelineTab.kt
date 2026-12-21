package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.astrology.VedicConstants
import com.example.domain.model.ChartVersion
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentRecord
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TreatmentStatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily

private sealed interface TimelineEvent {
    val sortMillis: Long
    val dateLabel: String

    data class Visit(val v: ClinicalVisit) : TimelineEvent {
        override val sortMillis get() = v.createdAtMillis
        override val dateLabel get() = v.visitDate
    }

    data class Chart(val c: ChartVersion) : TimelineEvent {
        override val sortMillis get() = c.createdAtMillis
        override val dateLabel get() = formatTimestamp(c.createdAtMillis)
    }

    data class Treatment(val t: TreatmentRecord) : TimelineEvent {
        override val sortMillis get() = t.finalisedAtMillis ?: t.createdAtMillis
        override val dateLabel get() = t.decisionDate
    }

    data class Observation(val date: String, val text: String, val tag: String, override val sortMillis: Long, val id: String) : TimelineEvent {
        override val dateLabel get() = date
    }
}

@Composable
fun FollowUpTimelineTab(
    visits: List<ClinicalVisit>,
    charts: List<ChartVersion>,
    jyotish: JyotishNotesRecord,
    treatments: List<TreatmentRecord>,
    onAddVisitClick: () -> Unit,
    onOpenTreatmentClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    val events = remember(visits, charts, jyotish, treatments) {
        buildList<TimelineEvent> {
            visits.forEach { add(TimelineEvent.Visit(it)) }
            charts.forEach { add(TimelineEvent.Chart(it)) }
            treatments.forEach { add(TimelineEvent.Treatment(it)) }
            jyotish.datedObservations.forEach {
                add(TimelineEvent.Observation(it.dateOrPeriod, it.patientReportedExperience, it.linkedDashaTag, it.createdAtMillis, it.id))
            }
        }.sortedByDescending { it.sortMillis }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Follow-up & Record Timeline (${events.size})", "फॉलो-अप एवं अभिलेख क्रम (${events.size})"),
                    accent = cs.primary,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onOpenTreatmentClick) {
                                Text(bi(lang, "Treatment", "उपचार"))
                            }
                            Button(onClick = onAddVisitClick) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(bi(lang, "Visit", "विज़िट"))
                            }
                        }
                    }
                )
            }

            if (events.isEmpty()) {
                item {
                    DossierCard {
                        Text(
                            text = bi(lang, "No timeline events yet.", "अभी कोई क्रम दर्ज नहीं है।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = events,
                    key = { e ->
                        when (e) {
                            is TimelineEvent.Visit -> "v_${e.v.id}"
                            is TimelineEvent.Chart -> "c_${e.c.id}"
                            is TimelineEvent.Treatment -> "t_${e.t.id}"
                            is TimelineEvent.Observation -> "o_${e.id}"
                        }
                    }
                ) { event ->
                    val accent: Color = when (event) {
                        is TimelineEvent.Visit, is TimelineEvent.Treatment -> cs.primary
                        is TimelineEvent.Chart -> desk.calculatedFg
                        is TimelineEvent.Observation -> cs.secondary
                    }
                    DossierCard(accentBarColor = accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = event.dateLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoDataFamily),
                                color = accent
                            )
                            when (event) {
                                is TimelineEvent.Visit -> StatusPill(
                                    bi(lang, "CLINICAL VISIT #${event.v.visitNumber}", "विज़िट #${event.v.visitNumber}"),
                                    cs.onPrimaryContainer,
                                    cs.primaryContainer,
                                    mono = true
                                )
                                is TimelineEvent.Chart -> CalculatedBadge("CHART v${event.c.versionNumber}")
                                is TimelineEvent.Treatment -> TreatmentStatusPill(event.t.status)
                                is TimelineEvent.Observation -> StatusPill(
                                    bi(lang, "DATED OBSERVATION", "तिथिवार अवलोकन"),
                                    cs.onSecondaryContainer,
                                    cs.secondaryContainer,
                                    mono = true
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        when (event) {
                            is TimelineEvent.Visit -> {
                                if (event.v.visitLabel.isNotBlank()) {
                                    Text(event.v.visitLabel, style = MaterialTheme.typography.titleSmall)
                                }
                                if (event.v.chiefConcern.isNotBlank()) {
                                    Text(event.v.chiefConcern, style = MaterialTheme.typography.bodySmall)
                                }
                                if (event.v.practitionerAssessment.isNotBlank()) {
                                    Text(
                                        "${bi(lang, "Assessment", "मूल्यांकन")}: ${event.v.practitionerAssessment}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                if (event.v.nextFollowUpDate.isNotBlank()) {
                                    Text(
                                        "${bi(lang, "Next follow-up", "अगला फॉलो-अप")}: ${event.v.nextFollowUpDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.primary
                                    )
                                }
                            }
                            is TimelineEvent.Chart -> {
                                val comp = event.c.computed
                                val summary = if (comp.timeAccuracy == TimeAccuracy.UNKNOWN) {
                                    "Birth time unknown · ${event.c.birthDetails.dateOfBirth} · ${event.c.birthDetails.locationName}"
                                } else {
                                    val lagna = comp.lagna?.let { VedicConstants.rashi(it.rashiIndex).sanskrit } ?: "—"
                                    "Lagna: $lagna · ${event.c.birthDetails.dateOfBirth} ${event.c.birthDetails.localTime} · ${event.c.settings.ayanamsa.en}"
                                }
                                Text(summary, style = MaterialTheme.typography.bodySmall)
                                if (event.c.versionNote.isNotBlank()) {
                                    Text(event.c.versionNote, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                            is TimelineEvent.Treatment -> {
                                Text(
                                    text = "v${event.t.versionNumber} · ${event.t.remedyOrProductName.ifBlank { "(blank)" }}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val detail = listOfNotNull(
                                    event.t.potency.takeIf { it.isNotBlank() && it != "—" },
                                    event.t.dose.takeIf { it.isNotBlank() && it != "—" },
                                    event.t.frequency.takeIf { it.isNotBlank() },
                                    event.t.duration.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (detail.isNotBlank()) {
                                    Text(detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                if (!event.t.amendmentReason.isNullOrBlank()) {
                                    Text(
                                        "${bi(lang, "Amendment", "संशोधन")}: ${event.t.amendmentReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = desk.amendedFg
                                    )
                                }
                            }
                            is TimelineEvent.Observation -> {
                                if (event.tag.isNotBlank()) {
                                    Text(event.tag, style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                                }
                                Text(event.text, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    bi(lang, "Non-causal co-occurrence note.", "केवल तिथिवार अवलोकन।"),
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
