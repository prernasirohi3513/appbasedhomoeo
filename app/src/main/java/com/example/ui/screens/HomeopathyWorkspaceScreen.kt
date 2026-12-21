package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.astrology.AstroHomeopathyEngine
import com.example.astrology.AstroHomeopathyReport
import com.example.astrology.CorrelatedRemedy
import com.example.astrology.SuggestedUpaay
import com.example.domain.model.ChartVersion
import com.example.domain.model.ReferenceEntry
import com.example.domain.model.UpaayEntry
import com.example.domain.model.VerificationStatus
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.HomeopathySubTab
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeAccuracyPill
import com.example.ui.components.todayIso
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@Composable
fun HomeopathyWorkspaceScreen(
    caseId: String,
    selectedChart: ChartVersion?,
    selectedSubTab: HomeopathySubTab,
    onSelectSubTab: (HomeopathySubTab) -> Unit,
    onOpenKundliTab: () -> Unit,
    existingUpaays: List<UpaayEntry>,
    onSaveUpaay: (UpaayEntry) -> Unit,
    references: List<ReferenceEntry>,
    bookmarkedIds: Set<String>,
    onSearchReferences: (String) -> List<ReferenceEntry>,
    onSaveReference: (ReferenceEntry) -> Unit,
    onDeleteReference: (String) -> Unit,
    onToggleBookmark: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    var selectedDateIso by rememberSaveable(caseId) { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate.now() }
    }

    val cachedInitial = remember(selectedChart?.id, selectedChart?.versionNumber, selectedDate) {
        selectedChart?.let { AstroHomeopathyEngine.getCached(it, selectedDate) }
    }
    val report by produceState<AstroHomeopathyReport?>(
        initialValue = cachedInitial,
        key1 = selectedChart?.id,
        key2 = selectedChart?.versionNumber,
        key3 = selectedDate
    ) {
        val chart = selectedChart
        if (chart == null) {
            value = null
            return@produceState
        }
        val hit = AstroHomeopathyEngine.getCached(chart, selectedDate)
        if (hit != null) {
            value = hit
        } else {
            value = withContext(Dispatchers.Default) {
                AstroHomeopathyEngine.analyze(chart, selectedDate)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = cs.surface, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HomeopathySubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedSubTab == tab,
                            onClick = { onSelectSubTab(tab) },
                            label = { Text(bi(lang, tab.en, tab.hi), style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.testTag("homeo_subtab_${tab.name.lowercase(Locale.US)}")
                        )
                    }
                }
                HorizontalDivider(color = desk.hairline)
            }
        }

        Crossfade(
            targetState = selectedSubTab,
            animationSpec = tween(durationMillis = 120),
            label = "homeo_subtab",
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
            if (activeTab == HomeopathySubTab.LIBRARY) {
                ReferenceLibraryScreen(
                    references = references,
                    activeCaseId = caseId,
                    bookmarkedIds = bookmarkedIds,
                    onSearch = onSearchReferences,
                    onSaveReference = onSaveReference,
                    onDeleteReference = onDeleteReference,
                    onToggleBookmark = onToggleBookmark
                )
            } else if (selectedChart == null) {
                NoChartYetPane(onOpenKundliTab = onOpenKundliTab)
            } else {
                val readyReport = report
                if (readyReport == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = cs.primary, strokeWidth = 3.dp)
                            Text(
                                text = bi(lang, "Preparing Kundli guidance…", "कुंडली मार्गदर्शन तैयार हो रहा है…"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    when (activeTab) {
                        HomeopathySubTab.OUTLOOK -> AstroTodayOutlookPane(
                            report = readyReport,
                            selectedDate = selectedDate,
                            onSelectDate = { selectedDateIso = it.toString() },
                            onOpenKundliTab = onOpenKundliTab,
                            existingUpaays = existingUpaays,
                            onSaveUpaay = onSaveUpaay
                        )
                        HomeopathySubTab.REMEDIES -> CorrelatedRemediesPane(
                            report = readyReport,
                            references = references,
                            bookmarkedIds = bookmarkedIds,
                            onSaveReference = onSaveReference,
                            onToggleBookmark = onToggleBookmark
                        )
                        HomeopathySubTab.TIMELINE -> AstroAgeTimelinePane(
                            report = readyReport,
                            onOpenKundliTab = onOpenKundliTab
                        )
                        HomeopathySubTab.UPAAY -> SuggestedUpaayPane(
                            report = readyReport,
                            existingUpaays = existingUpaays,
                            onSaveUpaay = onSaveUpaay
                        )
                        HomeopathySubTab.LIBRARY -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun NoChartYetPane(onOpenKundliTab: () -> Unit) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
        DossierCard(
            accentBarColor = cs.secondary,
            modifier = Modifier.widthIn(max = 680.dp)
        ) {
            Text(
                text = bi(lang, "Calculate a Kundli first", "पहले कुंडली गणना करें"),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = bi(
                    lang,
                    "Enter date of birth, birth time (or mark Unknown), and location in the Kundli & Dasha tab to see traditional Kundli-correlated remedies, date/age-wise period themes, and suggested upaay.",
                    "कुंडली से संबंधित पारंपरिक दवा संदर्भ, आयु-वार अवधि और सुझाए गए उपाय देखने के लिए पहले कुंडली एवं दशा टैब में जन्म विवरण दर्ज करें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenKundliTab,
                colors = ButtonDefaults.buttonColors(containerColor = cs.secondary),
                modifier = Modifier.testTag("open_kundli_from_homeo_button")
            ) {
                Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(bi(lang, "Enter Birth Details", "जन्म विवरण दर्ज करें"))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChartStudyHeader(report: AstroHomeopathyReport) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current
    Surface(
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, desk.hairline),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CalculatedBadge("CHART v${report.chartVersionNumber}")
                TimeAccuracyPill(report.timeAccuracy)
                report.currentAgeLabel?.let { age ->
                    StatusPill(
                        text = bi(lang, "Age ${age.en}", "आयु ${age.hi}"),
                        fg = cs.onPrimaryContainer,
                        bg = cs.primaryContainer,
                        mono = true
                    )
                }
            }
            Text(
                text = bi(lang, "DOB: ${report.dateOfBirth}", "जन्म तिथि: ${report.dateOfBirth}") +
                    (report.currentDashaSummary?.let { "  ·  ${it.get(lang)}" }.orEmpty()),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoDataFamily),
                color = cs.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CorrelatedRemediesPane(
    report: AstroHomeopathyReport,
    references: List<ReferenceEntry>,
    bookmarkedIds: Set<String>,
    onSaveReference: (ReferenceEntry) -> Unit,
    onToggleBookmark: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme

    val refByLowerName = remember(references) {
        references.associateBy { it.remedyName.trim().lowercase(Locale.US) }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Kundli-Correlated Medicines", "कुंडली से संबंधित होम्योपैथी दवाएँ"),
                    accent = cs.tertiary
                )
                ChartStudyHeader(report)
                Spacer(Modifier.height(8.dp))
                NoticeBanner(
                    text = bi(
                        lang,
                        "Traditional astro-homeopathy study guide derived strictly from Chart v${report.chartVersionNumber}. Not a medical diagnosis or prescription. No potency or dose is suggested — clinical decisions stay strictly manual in Practitioner’s Treatment Record.",
                        "यह चार्ट v${report.chartVersionNumber} पर आधारित पारंपरिक ज्योतिष-होम्योपैथी अध्ययन मार्गदर्शिका है। यह चिकित्सीय निदान या पर्ची नहीं है। कोई पोटेंसी/खुराक नहीं दी गई है; उपचार निर्णय केवल चिकित्सक द्वारा स्वतंत्र रूप से लिया जाएगा।"
                    ),
                    isWarning = true
                )
            }

            if (report.isUnknownTime) {
                item {
                    NoticeBanner(
                        text = bi(
                            lang,
                            "Birth time is Unknown (noon NOT substituted). Only date-level planetary themes are shown; Lagna, Bhav 6/8/12, and active Dasha correlations are omitted.",
                            "जन्म समय अज्ञात है (दोपहर स्वतः नहीं ली गई)। केवल तिथि-आधारित ग्रह संदर्भ दिखाए गए हैं; लग्न, भाव 6/8/12 और दशा शामिल नहीं हैं।"
                        )
                    )
                }
            }

            itemsIndexed(report.remedies, key = { _, r -> r.profile.id }) { idx, item ->
                val savedRef = refByLowerName[item.profile.name.lowercase(Locale.US)]
                val isBookmarked = savedRef != null && savedRef.id in bookmarkedIds
                RemedyCorrelationCard(
                    rank = idx + 1,
                    item = item,
                    savedRef = savedRef,
                    isBookmarked = isBookmarked,
                    onSaveToLibrary = {
                        val now = System.currentTimeMillis()
                        onSaveReference(
                            ReferenceEntry(
                                id = "",
                                remedyName = item.profile.name,
                                synonyms = item.profile.synonyms,
                                textTitle = item.profile.traditionalSource,
                                contentNotes = "${item.profile.affinitySummary.en}\n\n${item.profile.constitutionalTheme.en}",
                                isBuiltInSample = false,
                                createdAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                    },
                    onToggleBookmark = { savedRef?.let { onToggleBookmark(it.id) } }
                )
            }

            item {
                Text(
                    text = bi(
                        lang,
                        "Showing top ${report.remedies.size} classical study correspondences ordered by calculated chart links (Lagna, Chandra, Surya, active Dasha, and Bhav 6/8/12). Use Full Library to search or add your own Materia Medica notes.",
                        "गणना किए गए चार्ट संबंधों के अनुसार शीर्ष ${report.remedies.size} पारंपरिक अध्ययन संदर्भ दिखाए जा रहे हैं।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemedyCorrelationCard(
    rank: Int,
    item: CorrelatedRemedy,
    savedRef: ReferenceEntry?,
    isBookmarked: Boolean,
    onSaveToLibrary: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    DossierCard(accentBarColor = cs.tertiary) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = "#$rank",
                        fg = cs.onTertiaryContainer,
                        bg = cs.tertiaryContainer,
                        mono = true
                    )
                    Text(
                        text = item.profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                }
                if (item.profile.synonyms.isNotBlank()) {
                    Text(
                        text = item.profile.synonyms,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            if (savedRef != null) {
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = bi(lang, "Toggle bookmark", "बुकमार्क बदलें"),
                        tint = if (isBookmarked) cs.tertiary else cs.outline
                    )
                }
            } else {
                TextButton(onClick = onSaveToLibrary) {
                    Icon(Icons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(bi(lang, "Save", "सहेजें"))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item.triggers.forEach { tr ->
                CalculatedBadge("${tr.tag} · ${tr.detail.get(lang)}")
            }
        }

        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 10.dp))

        Text(
            text = bi(lang, "WHY THIS MEDICINE FITS THIS KUNDLI", "यह दवा इस कुंडली से क्यों मेल खाती है"),
            style = MaterialTheme.typography.labelSmall,
            color = cs.tertiary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.simpleSummary.get(lang),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = cs.onSurface
        )
        if (item.reasonPoints.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                item.reasonPoints.forEach { pt ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "•  ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pt.get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, desk.hairline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = item.howItHelps.get(lang),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(10.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "${bi(lang, "Body areas", "संबंधित अंग")}: ${item.primaryFocusAreas.get(lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = bi(
                lang,
                "Study reference only · No potency or dose suggested · ${item.profile.traditionalSource}",
                "केवल अध्ययन संदर्भ · कोई पोटेंसी/खुराक नहीं"
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
            color = cs.outline
        )
    }
}

@Composable
private fun SuggestedUpaayPane(
    report: AstroHomeopathyReport,
    existingUpaays: List<UpaayEntry>,
    onSaveUpaay: (UpaayEntry) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    var showAllAges by rememberSaveable { mutableStateOf(false) }

    val savedPractices = remember(existingUpaays) {
        existingUpaays.map { it.practice.trim().lowercase(Locale.US) }.toSet()
    }
    val visibleAgeUpaays = remember(report.ageUpaays, showAllAges) {
        if (showAllAges) report.ageUpaays
        else report.ageUpaays.filter { !it.triggerLabel.en.endsWith("Past") }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Kundli-Suggested Traditional Upaay", "कुंडली आधारित सुझाए गए उपाय"),
                    accent = cs.secondary
                )
                ChartStudyHeader(report)
                Spacer(Modifier.height(8.dp))
                NoticeBanner(
                    text = bi(
                        lang,
                        "Optional cultural and spiritual practices derived from classical Jyotish symbolism. They do not cure or prevent disease and never replace medical care. Saved entries stay strictly inside Jyotish Notes (excluded from clinical printouts).",
                        "ये पारंपरिक ज्योतिष पर आधारित वैकल्पिक सांस्कृतिक/आध्यात्मिक अभ्यास हैं। ये किसी रोग का इलाज या रोकथाम नहीं करते और चिकित्सा देखभाल का विकल्प नहीं हैं। सहेजे गए उपाय केवल ज्योतिष टिप्पणियों में रहते हैं।"
                    ),
                    isWarning = true
                )
            }

            item {
                Text(
                    text = bi(lang, "Chart-Wide / Lifelong Support", "संपूर्ण कुंडली / आजीवन उपाय"),
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.secondary
                )
            }
            items(report.lifetimeUpaays, key = { it.id }) { upaay ->
                SuggestedUpaayCard(
                    upaay = upaay,
                    isSaved = upaay.practice.en.trim().lowercase(Locale.US) in savedPractices ||
                        upaay.practice.hi.trim().lowercase(Locale.US) in savedPractices,
                    onSave = {
                        onSaveUpaay(
                            UpaayEntry(
                                id = UUID.randomUUID().toString(),
                                practice = upaay.practice.get(lang),
                                reasonForNoting = "${upaay.title.get(lang)} (${upaay.triggerLabel.get(lang)}): ${upaay.whyItHelps.get(lang)}",
                                sourceText = "Traditional Jyotish reference (Chart v${report.chartVersionNumber})",
                                verificationStatus = VerificationStatus.ORAL_TRADITION,
                                notedDate = todayIso(),
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(lang, "Age-Period / Dasha Upaay", "आयु-अवधि / दशा अनुसार उपाय"),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.secondary,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    if (report.ageUpaays.isNotEmpty()) {
                        FilterChip(
                            selected = showAllAges,
                            onClick = { showAllAges = !showAllAges },
                            label = { Text(if (showAllAges) bi(lang, "All ages", "सभी आयु") else bi(lang, "Current & upcoming", "वर्तमान व आगामी")) }
                        )
                    }
                }
            }

            if (report.isUnknownTime || report.ageUpaays.isEmpty()) {
                item {
                    NoticeBanner(
                        text = bi(
                            lang,
                            "Birth time is required to determine age-period (Vimshottari Dasha) upaay windows. Noon has not been substituted.",
                            "आयु-अवधि (विंशोत्तरी दशा) उपाय देखने के लिए जन्म समय आवश्यक है।"
                        )
                    )
                }
            } else {
                items(visibleAgeUpaays, key = { it.id }) { upaay ->
                    SuggestedUpaayCard(
                        upaay = upaay,
                        isSaved = upaay.practice.en.trim().lowercase(Locale.US) in savedPractices ||
                            upaay.practice.hi.trim().lowercase(Locale.US) in savedPractices,
                        onSave = {
                            onSaveUpaay(
                                UpaayEntry(
                                    id = UUID.randomUUID().toString(),
                                    practice = upaay.practice.get(lang),
                                    reasonForNoting = "${upaay.title.get(lang)} · ${upaay.agePeriodContext?.get(lang).orEmpty()} (${upaay.triggerLabel.get(lang)}): ${upaay.whyItHelps.get(lang)}",
                                    sourceText = "Traditional Jyotish reference (Chart v${report.chartVersionNumber})",
                                    verificationStatus = VerificationStatus.ORAL_TRADITION,
                                    notedDate = todayIso(),
                                    createdAtMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestedUpaayCard(
    upaay: SuggestedUpaay,
    isSaved: Boolean,
    onSave: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    DossierCard(accentBarColor = cs.secondary) {
        Text(
            text = upaay.title.get(lang),
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface
        )
        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CalculatedBadge(upaay.triggerLabel.get(lang))
            upaay.agePeriodContext?.let {
                StatusPill(it.get(lang), cs.onSecondaryContainer, cs.secondaryContainer, mono = true)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = upaay.dayAndSymbol.get(lang),
            style = MaterialTheme.typography.labelSmall,
            color = cs.outline
        )
        HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
        Text(
            text = bi(lang, "SUGGESTED PRACTICE", "सुझाया गया अभ्यास"),
            style = MaterialTheme.typography.labelSmall,
            color = cs.secondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(upaay.practice.get(lang), style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(
            text = bi(lang, "WHY IT HELPS (IN SIMPLE WORDS)", "यह क्यों सहायक है (सरल भाषा में)"),
            style = MaterialTheme.typography.labelSmall,
            color = cs.secondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(upaay.whyItHelps.get(lang), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onSave,
            enabled = !isSaved,
            modifier = Modifier.testTag("save_upaay_${upaay.id}")
        ) {
            Icon(
                imageVector = if (isSaved) Icons.Outlined.Check else Icons.Outlined.BookmarkAdd,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (isSaved) bi(lang, "Saved to Upaay Notes", "उपाय टिप्पणियों में सहेजा गया")
                else bi(lang, "Save to Upaay Notes", "उपाय टिप्पणियों में सहेजें")
            )
        }
    }
}
