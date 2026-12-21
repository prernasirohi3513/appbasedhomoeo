package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.astrology.LocationGazetteer
import com.example.astrology.VedicAstrologyEngine
import com.example.astrology.VedicConstants
import com.example.domain.model.AyanamsaType
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.ChartVersion
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.DashaYearMode
import com.example.domain.model.HouseConvention
import com.example.domain.model.NodeMode
import com.example.domain.model.TimeAccuracy
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.NorthIndianChart
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeAccuracyPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KundliDashaTab(
    caseId: String,
    visits: List<ClinicalVisit>,
    charts: List<ChartVersion>,
    selectedChart: ChartVersion?,
    defaultSettings: CalculationSettings,
    onSelectChartVersion: (String) -> Unit,
    onCalculateAndSave: (BirthDetails, CalculationSettings, String?, String) -> Unit,
    onCopyFactToJyotish: (versionNumber: Int, category: String, factText: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    var showBirthForm by rememberSaveable(caseId) { mutableStateOf(charts.isEmpty()) }
    var planetSearch by rememberSaveable { mutableStateOf("") }
    var expandedMdLord by rememberSaveable { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 980.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Kundli & Vimshottari Dasha Calculator", "कुंडली एवं विंशोत्तरी दशा गणना"),
                    accent = cs.secondary,
                    trailing = {
                        OutlinedButton(
                            onClick = { showBirthForm = !showBirthForm },
                            modifier = Modifier.testTag("toggle_birth_form_button")
                        ) {
                            Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (showBirthForm) bi(lang, "Hide Form", "फ़ॉर्म छिपाएँ")
                                else bi(lang, "New Chart Version", "नया चार्ट संस्करण")
                            )
                        }
                    }
                )
            }

            item {
                AnimatedVisibility(visible = showBirthForm) {
                    BirthDetailsCalculatorCard(
                        initialBirth = selectedChart?.birthDetails,
                        initialSettings = selectedChart?.settings ?: defaultSettings,
                        latestVisitId = visits.firstOrNull()?.id,
                        onCalculateAndSave = { birth, settings, visitId, note ->
                            val inputsValid = runCatching {
                                VedicAstrologyEngine.parseDate(birth.dateOfBirth)
                                VedicAstrologyEngine.parseZone(birth.timeZoneId)
                                if (birth.timeAccuracy != TimeAccuracy.UNKNOWN) {
                                    VedicAstrologyEngine.parseTime(birth.localTime)
                                }
                                require(birth.latitude in -90.0..90.0)
                                require(birth.longitude in -180.0..180.0)
                            }.isSuccess
                            onCalculateAndSave(birth, settings, visitId, note)
                            if (inputsValid) showBirthForm = false
                        }
                    )
                }
            }

            // Version history selector
            if (charts.isNotEmpty()) {
                item {
                    DossierCard {
                        Text(
                            text = bi(lang, "Saved Chart Versions (Immutable History)", "सहेजे गए कुंडली संस्करण"),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            charts.forEach { ch ->
                                FilterChip(
                                    selected = ch.id == selectedChart?.id,
                                    onClick = { onSelectChartVersion(ch.id) },
                                    label = {
                                        Text(
                                            "v${ch.versionNumber} · ${ch.birthDetails.dateOfBirth} " +
                                                if (ch.birthDetails.timeAccuracy == TimeAccuracy.UNKNOWN) "(?)" else ch.birthDetails.localTime
                                        )
                                    }
                                )
                            }
                        }
                        if (selectedChart != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Saved ${formatTimestamp(selectedChart.createdAtMillis)}" +
                                    if (selectedChart.versionNote.isNotBlank()) " · ${selectedChart.versionNote}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (selectedChart != null) {
                val c = selectedChart.computed
                // Settings & provenance metadata + North Indian D1 chart
                item {
                    DossierCard(accentBarColor = cs.secondary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CalculatedBadge("CALCULATED · v${selectedChart.versionNumber}")
                                TimeAccuracyPill(c.timeAccuracy)
                            }
                            if (c.lagna != null) {
                                TextButton(
                                    onClick = {
                                        val l = c.lagna
                                        onCopyFactToJyotish(
                                            selectedChart.versionNumber,
                                            "Lagna",
                                            "Lagna: ${VedicConstants.rashi(l.rashiIndex).sanskrit} ${l.dmsInRashi} • ${VedicConstants.nakshatra(l.nakshatraIndex).nameEn} Pada ${l.pada}"
                                        )
                                    }
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(bi(lang, "Copy Lagna", "लग्न कॉपी"))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            NorthIndianChart(chart = c, modifier = Modifier.widthIn(max = 360.dp))
                        }

                        if (c.uncertaintyNotes.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            c.uncertaintyNotes.forEach { note ->
                                NoticeBanner(text = note, isWarning = c.timeAccuracy != TimeAccuracy.EXACT || c.highLatitudeWarning)
                                Spacer(Modifier.height(6.dp))
                            }
                        }

                        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = bi(lang, "CALCULATION INPUTS & SETTINGS", "गणना इनपुट एवं सेटिंग्स"),
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        val b = selectedChart.birthDetails
                        val s = selectedChart.settings
                        Text(
                            text = "DOB: ${b.dateOfBirth}  |  Local Time: ${if (b.timeAccuracy == TimeAccuracy.UNKNOWN) "UNKNOWN (noon NOT substituted)" else b.localTime} (${b.timeAccuracy.en})\n" +
                                "Location: ${b.locationName} (${String.format(Locale.US, "%.4f°, %.4f°", b.latitude, b.longitude)})\n" +
                                "Time Zone: ${b.timeZoneId} (${c.resolvedUtcOffset})  |  UTC: ${c.resolvedUtcInstant}\n" +
                                "Ayanamsa: ${s.ayanamsa.en} = ${c.ayanamsaDms}  |  Houses: ${s.houseConvention.en}\n" +
                                "Nodes: ${s.nodeMode.en}  |  Dasha Year: ${s.dashaYearMode.en}\n" +
                                "Engine: ${c.engineName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // Searchable Planetary Positions Table (or Unknown-Time full-day ranges)
                item {
                    DossierCard {
                        Text(
                            text = if (c.timeAccuracy == TimeAccuracy.UNKNOWN) {
                                bi(lang, "Daily Planetary Span (00:00–23:59 Local)", "दैनिक ग्रह स्थिति सीमा")
                            } else {
                                bi(lang, "Grah Positions (Searchable Table)", "ग्रह स्थिति तालिका")
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = planetSearch,
                            onValueChange = { planetSearch = it },
                            placeholder = { Text(bi(lang, "Filter grah, rashi, or nakshatra…", "ग्रह, राशि या नक्षत्र खोजें…")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))

                        val q = planetSearch.trim().lowercase()
                        if (c.timeAccuracy == TimeAccuracy.UNKNOWN) {
                            val filteredRanges = c.unknownTimeRanges.filter { r ->
                                val g = VedicConstants.grah(r.id)
                                val r1 = VedicConstants.rashi(r.startRashiIndex)
                                val r2 = VedicConstants.rashi(r.endRashiIndex)
                                q.isEmpty() || g.sanskrit.lowercase().contains(q) || g.english.lowercase().contains(q) ||
                                    g.hindi.contains(q) || r1.sanskrit.lowercase().contains(q) || r2.sanskrit.lowercase().contains(q)
                            }
                            filteredRanges.forEachIndexed { idx, r ->
                                if (idx > 0) HorizontalDivider(color = desk.hairline)
                                val g = VedicConstants.grah(r.id)
                                val r1 = VedicConstants.rashi(r.startRashiIndex).shortLabel(lang)
                                val r2 = VedicConstants.rashi(r.endRashiIndex).shortLabel(lang)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text(
                                            text = g.label(lang) + if (r.isRetrograde) " (R)" else "",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "$r1 ${r.startDms}  →  $r2 ${r.endDms}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    val changed = r.rashiChangesDuringDay || r.nakshatraChangesDuringDay
                                    StatusPill(
                                        text = when {
                                            r.rashiChangesDuringDay -> bi(lang, "Rashi changes", "राशि परिवर्तन")
                                            r.nakshatraChangesDuringDay -> bi(lang, "Nakshatra changes", "नक्षत्र परिवर्तन")
                                            else -> bi(lang, "Invariant", "स्थिर")
                                        },
                                        fg = if (changed) desk.warningFg else desk.finalFg,
                                        bg = if (changed) desk.warningBg else desk.finalBg
                                    )
                                }
                            }
                        } else {
                            val allRows = buildList {
                                c.lagna?.let { add(it) }
                                addAll(c.grahas)
                            }.filter { g ->
                                val gm = VedicConstants.grah(g.id)
                                val rm = VedicConstants.rashi(g.rashiIndex)
                                val nm = VedicConstants.nakshatra(g.nakshatraIndex)
                                q.isEmpty() || gm.sanskrit.lowercase().contains(q) || gm.english.lowercase().contains(q) ||
                                    gm.hindi.contains(q) || rm.sanskrit.lowercase().contains(q) || rm.english.lowercase().contains(q) ||
                                    nm.nameEn.lowercase().contains(q) || nm.nameHi.contains(q)
                            }
                            allRows.forEachIndexed { idx, g ->
                                if (idx > 0) HorizontalDivider(color = desk.hairline)
                                val gm = VedicConstants.grah(g.id)
                                val rm = VedicConstants.rashi(g.rashiIndex)
                                val nm = VedicConstants.nakshatra(g.nakshatraIndex)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.1f)) {
                                        Text(
                                            text = gm.shortLabel(lang) + if (g.isRetrograde) " (R)" else "",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (g.id == VedicConstants.LAGNA) cs.secondary else cs.onSurface
                                        )
                                        Text(
                                            text = rm.label(lang),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = g.dmsInRashi,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoDataFamily)
                                        )
                                        Text(
                                            text = "${nm.label(lang)} · P${g.pada}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusPill(
                                            text = "B${g.bhav ?: "?"}",
                                            fg = cs.onSecondaryContainer,
                                            bg = cs.secondaryContainer,
                                            mono = true
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val fact = "${gm.sanskrit}${if (g.isRetrograde) " (R)" else ""}: ${rm.sanskrit} ${g.dmsInRashi} • Bhav ${g.bhav ?: "—"} • ${nm.nameEn} Pada ${g.pada}"
                                            onCopyFactToJyotish(selectedChart.versionNumber, "Placement", fact)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = bi(lang, "Copy to Jyotish notes", "ज्योतिष टिप्पणियों में कॉपी करें"),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bhav Lords & Occupants table
                if (c.bhavs.isNotEmpty()) {
                    item {
                        DossierCard {
                            Text(
                                text = bi(
                                    lang,
                                    "Bhav Lords & Occupants (${selectedChart.settings.houseConvention.en})",
                                    "भाव स्वामी एवं स्थित ग्रह"
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            c.bhavs.forEachIndexed { idx, bhav ->
                                if (idx > 0) HorizontalDivider(color = desk.hairline)
                                val rashi = VedicConstants.rashi(bhav.rashiIndex)
                                val lord = VedicConstants.grah(bhav.lordId)
                                val occ = bhav.occupantIds.joinToString(", ") { VedicConstants.grah(it).shortLabel(lang) }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Bhav ${bhav.bhavNumber}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoDataFamily),
                                        modifier = Modifier.width(86.dp),
                                        color = cs.secondary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rashi.shortLabel(lang)} (${rashi.number}) · ${bi(lang, "Lord", "स्वामी")}: ${lord.shortLabel(lang)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (occ.isNotEmpty()) {
                                            Text(
                                                text = "${bi(lang, "Occupants", "ग्रह")}: $occ",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = VedicConstants.formatDms(bhav.cuspStartDeg % 30.0),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.outline
                                    )
                                }
                            }
                        }
                    }
                }

                // Vimshottari Mahadasha & Antardasha Timeline
                item {
                    DossierCard(accentBarColor = cs.secondary) {
                        Text(
                            text = bi(lang, "Vimshottari Mahadasha & Antardasha", "विंशोत्तरी महादशा एवं अंतर्दशा"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        if (c.dasha == null) {
                            NoticeBanner(
                                text = bi(
                                    lang,
                                    "Exact Vimshottari balance and dates cannot be determined because birth time is Unknown. Possible Chandra nakshatras on this date: " +
                                        c.unknownTimePossibleNakshatras.joinToString(", ") { VedicConstants.nakshatra(it).nameEn } + ".",
                                    "जन्म समय अज्ञात होने के कारण विंशोत्तरी दशा निर्धारित नहीं की जा सकती। संभावित चन्द्र नक्षत्र: " +
                                        c.unknownTimePossibleNakshatras.joinToString(", ") { VedicConstants.nakshatra(it).nameHi } + "."
                                ),
                                isWarning = true
                            )
                        } else {
                            val startNak = VedicConstants.nakshatra(c.dasha.startingNakshatraIndex)
                            Text(
                                text = "${startNak.label(lang)} · ${c.dasha.balanceSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = bi(
                                    lang,
                                    "Calculated strictly from birth data (${selectedChart.settings.dashaYearMode.en}). Never inferred from symptoms.",
                                    "केवल जन्म विवरण से गणना। लक्षणों से अनुमानित नहीं।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.outline
                            )
                            Spacer(Modifier.height(8.dp))
                            val today = remember { LocalDate.now().toString() }
                            c.dasha.mahadashas.forEach { md ->
                                val isCurrentMd = today >= md.startDate && today < md.endDate
                                val key = "${md.lordId}_${md.startDate}"
                                val expanded = expandedMdLord == key || (expandedMdLord == null && isCurrentMd)
                                HorizontalDivider(color = desk.hairline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedMdLord = if (expanded) "" else key }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "${VedicConstants.grah(md.lordId).label(lang)} (${md.years}y)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isCurrentMd) cs.secondary else cs.onSurface
                                            )
                                            if (isCurrentMd) {
                                                CalculatedBadge(bi(lang, "ACTIVE", "वर्तमान"))
                                            }
                                        }
                                        Text(
                                            text = "${md.startDate}  →  ${md.endDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onCopyFactToJyotish(
                                                selectedChart.versionNumber,
                                                "Dasha",
                                                "${VedicConstants.grah(md.lordId).sanskrit} Mahadasha: ${md.startDate} to ${md.endDate} (${md.years}y)"
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = bi(lang, "Copy Mahadasha", "महादशा कॉपी"), modifier = Modifier.size(16.dp))
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        md.antardashas.forEach { ad ->
                                            val isCurrentAd = isCurrentMd && !ad.endedBeforeBirth && today >= ad.startDate && today < ad.endDate
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${VedicConstants.grah(md.lordId).abbrEn}/${VedicConstants.grah(ad.lordId).shortLabel(lang)}" +
                                                        if (ad.endedBeforeBirth) " (pre-birth)" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = when {
                                                        ad.endedBeforeBirth -> cs.outline
                                                        isCurrentAd -> cs.secondary
                                                        else -> cs.onSurface
                                                    },
                                                    fontWeight = if (isCurrentAd) FontWeight.Bold else FontWeight.Normal
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${ad.startDate} → ${ad.endDate}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (ad.endedBeforeBirth) cs.outline else cs.onSurfaceVariant
                                                    )
                                                    if (!ad.endedBeforeBirth) {
                                                        IconButton(
                                                            onClick = {
                                                                onCopyFactToJyotish(
                                                                    selectedChart.versionNumber,
                                                                    "Dasha",
                                                                    "${VedicConstants.grah(md.lordId).sanskrit} MD / ${VedicConstants.grah(ad.lordId).sanskrit} AD: ${ad.startDate} to ${ad.endDate}"
                                                                )
                                                            }
                                                        ) {
                                                            Icon(Icons.Outlined.ContentCopy, contentDescription = bi(lang, "Copy Antardasha", "अंतर्दशा कॉपी"), modifier = Modifier.size(14.dp))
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
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BirthDetailsCalculatorCard(
    initialBirth: BirthDetails?,
    initialSettings: CalculationSettings,
    latestVisitId: String?,
    onCalculateAndSave: (BirthDetails, CalculationSettings, String?, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme

    var dob by rememberSaveable { mutableStateOf(initialBirth?.dateOfBirth.orEmpty()) }
    var time by rememberSaveable { mutableStateOf(initialBirth?.localTime.orEmpty()) }
    var accuracy by rememberSaveable { mutableStateOf(initialBirth?.timeAccuracy ?: TimeAccuracy.EXACT) }
    var uncertaintyMin by rememberSaveable { mutableStateOf((initialBirth?.uncertaintyMinutes ?: 30).toString()) }
    var locationQuery by rememberSaveable { mutableStateOf(initialBirth?.locationName.orEmpty()) }
    var latStr by rememberSaveable { mutableStateOf(initialBirth?.latitude?.toString().orEmpty()) }
    var lonStr by rememberSaveable { mutableStateOf(initialBirth?.longitude?.toString().orEmpty()) }
    var tzId by rememberSaveable { mutableStateOf(initialBirth?.timeZoneId ?: "Asia/Kolkata") }
    var confirmed by rememberSaveable { mutableStateOf(false) }
    var versionNote by rememberSaveable { mutableStateOf("") }

    var ayanamsa by rememberSaveable { mutableStateOf(initialSettings.ayanamsa) }
    var houseConv by rememberSaveable { mutableStateOf(initialSettings.houseConvention) }
    var nodeMode by rememberSaveable { mutableStateOf(initialSettings.nodeMode) }
    var dashaYear by rememberSaveable { mutableStateOf(initialSettings.dashaYearMode) }
    var showTzMenu by remember { mutableStateOf(false) }

    val suggestions = remember(locationQuery) { LocationGazetteer.search(locationQuery, 6) }
    val offsetPreview = remember(dob, time, tzId) { VedicAstrologyEngine.previewUtcOffset(dob, time, tzId) }

    DossierCard(accentBarColor = cs.secondary) {
        Text(
            text = bi(lang, "Birth Details (Separate from Clinical Intake)", "जन्म विवरण (नैदानिक विवरण से अलग)"),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = bi(
                lang,
                "Location lookup is 100% offline using the built-in gazetteer or manual coordinates. Saving creates a new immutable chart version without overwriting earlier charts.",
                "स्थान खोज पूर्णतः ऑफ़लाइन है। सहेजने पर पुराना चार्ट बदले बिना नया संस्करण बनेगा।"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = dob,
            onValueChange = { dob = it },
            label = { Text(bi(lang, "Date of birth (YYYY-MM-DD) *", "जन्म तिथि (YYYY-MM-DD) *")) },
            placeholder = { Text("1990-05-15") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("birth_dob_input")
        )
        Spacer(Modifier.height(8.dp))

        Text(bi(lang, "Time accuracy", "समय की सटीकता"), style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TimeAccuracy.entries.forEach { acc ->
                FilterChip(
                    selected = accuracy == acc,
                    onClick = { accuracy = acc },
                    label = { Text(bi(lang, acc.en, acc.hi)) }
                )
            }
        }

        if (accuracy != TimeAccuracy.UNKNOWN) {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = time,
                onValueChange = { time = it },
                label = { Text(bi(lang, "Local birth time (24h HH:MM or HH:MM:SS) *", "स्थानीय जन्म समय (HH:MM:SS) *")) },
                placeholder = { Text("06:42:00") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("birth_time_input")
            )
            if (accuracy == TimeAccuracy.APPROXIMATE) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = uncertaintyMin,
                    onValueChange = { uncertaintyMin = it.filter(Char::isDigit) },
                    label = { Text(bi(lang, "Uncertainty window (± minutes)", "अनिश्चितता सीमा (± मिनट)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Spacer(Modifier.height(6.dp))
            NoticeBanner(
                text = bi(
                    lang,
                    "Noon will NOT be substituted. Lagna, bhav placements, and exact dasha will be marked undetermined; full-day planetary ranges will be shown.",
                    "दोपहर का समय स्वतः नहीं लिया जाएगा। लग्न और दशा अनिर्धारित रहेंगे।"
                ),
                isWarning = true
            )
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = locationQuery,
            onValueChange = {
                locationQuery = it
                confirmed = false
            },
            label = { Text(bi(lang, "Birth place (search offline list or type) *", "जन्म स्थान *")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("birth_location_input")
        )
        if (suggestions.isNotEmpty() && suggestions.none { it.displayLabel.equals(locationQuery.trim(), ignoreCase = true) }) {
            Surface(
                border = BorderStroke(1.dp, LocalDeskColors.current.hairline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Column {
                    suggestions.forEach { place ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    locationQuery = place.displayLabel
                                    latStr = place.latitude.toString()
                                    lonStr = place.longitude.toString()
                                    tzId = place.timeZoneId
                                    confirmed = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(place.displayLabel, style = MaterialTheme.typography.bodySmall)
                            Text(place.timeZoneId, style = MaterialTheme.typography.labelSmall, color = cs.outline)
                        }
                        HorizontalDivider(color = LocalDeskColors.current.hairline)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = latStr,
                onValueChange = { latStr = it; confirmed = false },
                label = { Text(bi(lang, "Latitude (°N+)", "अक्षांश")) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lonStr,
                onValueChange = { lonStr = it; confirmed = false },
                label = { Text(bi(lang, "Longitude (°E+)", "देशांतर")) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        Box {
            OutlinedTextField(
                value = tzId,
                onValueChange = { tzId = it; confirmed = false },
                label = { Text(bi(lang, "IANA Time Zone *", "समय क्षेत्र *")) },
                singleLine = true,
                supportingText = {
                    Text(offsetPreview ?: bi(lang, "Enter valid IANA zone (e.g. Asia/Kolkata)", "मान्य IANA समय क्षेत्र दर्ज करें"))
                },
                trailingIcon = {
                    TextButton(onClick = { showTzMenu = true }) { Text(bi(lang, "Pick", "चुनें")) }
                },
                modifier = Modifier.fillMaxWidth()
            )
            DropdownMenu(expanded = showTzMenu, onDismissRequest = { showTzMenu = false }) {
                LocationGazetteer.commonTimeZones.forEach { z ->
                    DropdownMenuItem(
                        text = { Text(z) },
                        onClick = {
                            tzId = z
                            confirmed = false
                            showTzMenu = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(bi(lang, "Ayanamsa", "अयनांश"), style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AyanamsaType.entries.forEach { a ->
                FilterChip(
                    selected = ayanamsa == a,
                    onClick = { ayanamsa = a },
                    label = { Text(bi(lang, a.en, a.hi), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(bi(lang, "House Convention", "भाव प्रणाली"), style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HouseConvention.entries.forEach { h ->
                FilterChip(
                    selected = houseConv == h,
                    onClick = { houseConv = h },
                    label = { Text(bi(lang, h.en, h.hi), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NodeMode.entries.forEach { n ->
                FilterChip(
                    selected = nodeMode == n,
                    onClick = { nodeMode = n },
                    label = { Text(bi(lang, n.en, n.hi), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DashaYearMode.entries.forEach { d ->
                FilterChip(
                    selected = dashaYear == d,
                    onClick = { dashaYear = d },
                    label = { Text(bi(lang, d.en, d.hi), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = versionNote,
            onValueChange = { versionNote = it },
            label = { Text(bi(lang, "Version note / source of birth time (optional)", "संस्करण टिप्पणी (वैकल्पिक)")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = confirmed,
                onCheckedChange = { confirmed = it },
                modifier = Modifier.testTag("birth_confirm_checkbox")
            )
            Text(
                text = bi(
                    lang,
                    "I confirm the selected birth location (${latStr.ifBlank { "?" }}, ${lonStr.ifBlank { "?" }}) and time zone ($tzId${offsetPreview?.let { " · $it" }.orEmpty()}).",
                    "मैं चुने गए जन्म स्थान और समय क्षेत्र की पुष्टि करता/करती हूँ।"
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(10.dp))
        val lat = latStr.toDoubleOrNull()
        val lon = lonStr.toDoubleOrNull()
        val canSubmit = dob.isNotBlank() &&
            (accuracy == TimeAccuracy.UNKNOWN || time.isNotBlank()) &&
            locationQuery.isNotBlank() && lat != null && lon != null &&
            tzId.isNotBlank() && confirmed

        Button(
            onClick = {
                onCalculateAndSave(
                    BirthDetails(
                        dateOfBirth = dob.trim(),
                        localTime = if (accuracy == TimeAccuracy.UNKNOWN) "" else time.trim(),
                        timeAccuracy = accuracy,
                        uncertaintyMinutes = uncertaintyMin.toIntOrNull()?.coerceIn(5, 360) ?: 30,
                        locationName = locationQuery.trim(),
                        latitude = lat!!,
                        longitude = lon!!,
                        timeZoneId = tzId.trim(),
                        locationConfirmed = true
                    ),
                    CalculationSettings(ayanamsa, houseConv, nodeMode, dashaYear),
                    latestVisitId,
                    versionNote.trim()
                )
            },
            enabled = canSubmit,
            colors = ButtonDefaults.buttonColors(containerColor = cs.secondary),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("calculate_chart_button")
        ) {
            Text(bi(lang, "Calculate & Save New Chart Version", "गणना करें और नया संस्करण सहेजें"))
        }
    }
}
