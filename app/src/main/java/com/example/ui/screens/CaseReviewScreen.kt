package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.astrology.VedicAstrologyEngine
import com.example.astrology.VedicConstants
import com.example.data.DecryptedVaultSnapshot
import com.example.domain.model.CaseRecord
import com.example.domain.model.ChartVersion
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.TreatmentStatus
import com.example.export.ExportKind
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.security.AppPreferences
import com.example.ui.CaseTab
import com.example.ui.DeskUiState
import com.example.ui.MainViewModel
import com.example.ui.MobileReviewMode
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DemoBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.LanguageToggleButton
import com.example.ui.components.NorthIndianChart
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeAccuracyPill
import com.example.ui.components.TreatmentStatusPill
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseReviewScreen(
    caseRecord: CaseRecord,
    uiState: DeskUiState,
    preferences: AppPreferences,
    snapshot: DecryptedVaultSnapshot,
    viewModel: MainViewModel,
    onExportMarkdown: (kind: ExportKind, omitId: Boolean) -> Unit,
    onPrintExport: (kind: ExportKind, omitId: Boolean) -> Unit,
    onPrintFinalisedTreatment: (treatment: TreatmentRecord, omitId: Boolean) -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    BackHandler {
        when {
            uiState.showReferenceSheet -> viewModel.closeReferenceSheet()
            uiState.showExportDialog -> viewModel.setShowExportDialog(false)
            uiState.activeCaseTab != CaseTab.SUMMARY -> viewModel.selectCaseTab(CaseTab.SUMMARY)
            else -> viewModel.closeCase()
        }
    }

    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    val visits = remember(snapshot.visits, caseRecord.id) {
        snapshot.visits.filter { it.caseId == caseRecord.id }.sortedByDescending { it.visitNumber }
    }
    val charts = remember(snapshot.charts, caseRecord.id) {
        snapshot.charts.filter { it.caseId == caseRecord.id }.sortedByDescending { it.versionNumber }
    }
    val selectedChart = remember(charts, uiState.selectedChartVersionId) {
        charts.firstOrNull { it.id == uiState.selectedChartVersionId } ?: charts.firstOrNull()
    }
    val jyotish = remember(snapshot.jyotishNotes, caseRecord.id) {
        snapshot.jyotishNotes[caseRecord.id] ?: JyotishNotesRecord(caseId = caseRecord.id)
    }
    val treatments = remember(snapshot.treatments, caseRecord.id) {
        snapshot.treatments.filter { it.caseId == caseRecord.id }
            .sortedWith(compareByDescending<TreatmentRecord> { it.createdAtMillis }.thenByDescending { it.versionNumber })
    }
    val bookmarkedIds = remember(snapshot.bookmarks, caseRecord.id) {
        snapshot.bookmarks.filter { it.caseId == caseRecord.id }.map { it.referenceId }.toSet()
    }

    var showEditMeta by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = cs.background,
        snackbarHost = snackbarHost,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
                    navigationIcon = {
                        IconButton(
                            onClick = viewModel::closeCase,
                            modifier = Modifier.testTag("case_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = bi(lang, "Back to dashboard", "डैशबोर्ड पर लौटें")
                            )
                        }
                    },
                    title = {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = caseRecord.caseCode,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoDataFamily),
                                    color = cs.primary,
                                    maxLines = 1
                                )
                                if (caseRecord.isDemo) DemoBadge()
                            }
                            Text(
                                text = caseRecord.patientName.ifBlank {
                                    bi(lang, "Case Review · Unnamed", "केस समीक्षा · नाम दर्ज नहीं")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = viewModel::openReferenceSheet,
                            modifier = Modifier.testTag("workspace_open_reference_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = bi(lang, "Open Reference Library", "संदर्भ पुस्तकालय खोलें"),
                                tint = cs.tertiary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setShowExportDialog(true) },
                            modifier = Modifier.testTag("workspace_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = bi(lang, "Export or Print", "निर्यात या प्रिंट")
                            )
                        }
                        IconButton(onClick = { showEditMeta = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = bi(lang, "Edit case ID or name", "केस विवरण संपादित करें")
                            )
                        }
                        LanguageToggleButton(language = lang, onToggle = viewModel::toggleLanguage)
                        Spacer(Modifier.width(4.dp))
                    }
                )
                HorizontalDivider(color = desk.hairline)
                ScrollableTabRow(
                    selectedTabIndex = uiState.activeCaseTab.ordinal,
                    containerColor = cs.surface,
                    contentColor = cs.primary,
                    edgePadding = 12.dp,
                    divider = { HorizontalDivider(color = desk.hairline) }
                ) {
                    CaseTab.entries.forEach { tab ->
                        val selected = uiState.activeCaseTab == tab
                        Tab(
                            selected = selected,
                            onClick = { viewModel.selectCaseTab(tab) },
                            text = {
                                Text(
                                    text = bi(lang, tab.en, tab.hi),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("case_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Crossfade(
                targetState = uiState.activeCaseTab,
                animationSpec = tween(durationMillis = 120),
                label = "case_tab"
            ) { activeTab ->
            when (activeTab) {
                CaseTab.SUMMARY -> CaseReviewSummaryPane(
                    visits = visits,
                    charts = charts,
                    selectedChart = selectedChart,
                    jyotish = jyotish,
                    treatments = treatments,
                    mobileMode = uiState.mobileReviewMode,
                    onSelectMobileMode = viewModel::setMobileReviewMode,
                    onSelectChartVersion = viewModel::selectChartVersion,
                    onOpenTab = viewModel::selectCaseTab,
                    onOpenTodayOutlook = viewModel::openTodayOutlook,
                    onOpenReferenceSheet = viewModel::openReferenceSheet
                )
                CaseTab.CLINICAL -> ClinicalHistoryTab(
                    caseId = caseRecord.id,
                    visits = visits,
                    onAddVisit = { viewModel.addVisit(it) },
                    onUpdateVisit = { viewModel.updateVisit(it) }
                )
                CaseTab.KUNDLI -> KundliDashaTab(
                    caseId = caseRecord.id,
                    visits = visits,
                    charts = charts,
                    selectedChart = selectedChart,
                    defaultSettings = preferences.defaultCalculationSettings,
                    onSelectChartVersion = viewModel::selectChartVersion,
                    onCalculateAndSave = { birth, settings, visitId, note ->
                        viewModel.calculateAndSaveChart(caseRecord.id, birth, settings, visitId, note)
                    },
                    onCopyFactToJyotish = { versionNum, category, text ->
                        viewModel.copyFactToJyotish(caseRecord.id, versionNum, category, text)
                    }
                )
                CaseTab.JYOTISH -> JyotishNotesTab(
                    caseId = caseRecord.id,
                    jyotish = jyotish,
                    selectedChart = selectedChart,
                    onSaveNotes = viewModel::saveJyotishNotes,
                    onCopyFact = { v, cat, text -> viewModel.copyFactToJyotish(caseRecord.id, v, cat, text) },
                    onRemoveFact = { viewModel.removeChartFactRef(caseRecord.id, it) },
                    onAddObservation = { viewModel.addDatedObservation(caseRecord.id, it) },
                    onRemoveObservation = { viewModel.removeDatedObservation(caseRecord.id, it) },
                    onAddUpaay = { viewModel.addUpaay(caseRecord.id, it) },
                    onRemoveUpaay = { viewModel.removeUpaay(caseRecord.id, it) },
                    onOpenSuggestedUpaay = viewModel::openSuggestedUpaay
                )
                CaseTab.REFERENCE -> key(caseRecord.id) {
                    HomeopathyWorkspaceScreen(
                        caseId = caseRecord.id,
                        selectedChart = selectedChart,
                        selectedSubTab = uiState.homeopathySubTab,
                        onSelectSubTab = viewModel::selectHomeopathySubTab,
                        onOpenKundliTab = { viewModel.selectCaseTab(CaseTab.KUNDLI) },
                        existingUpaays = jyotish.upaayEntries,
                        onSaveUpaay = { viewModel.addUpaay(caseRecord.id, it) },
                        references = snapshot.references,
                        bookmarkedIds = bookmarkedIds,
                        onSearchReferences = viewModel::searchReferences,
                        onSaveReference = viewModel::saveReference,
                        onDeleteReference = viewModel::deleteReference,
                        onToggleBookmark = { refId -> viewModel.toggleBookmark(caseRecord.id, refId) }
                    )
                }
                CaseTab.TREATMENT -> TreatmentRecordTab(
                    caseId = caseRecord.id,
                    visits = visits,
                    treatments = treatments,
                    finaliserName = preferences.effectiveFinaliserName,
                    onSaveDraft = { viewModel.saveTreatmentDraft(it) },
                    onDeleteDraft = { viewModel.deleteTreatmentDraft(it) },
                    onFinalise = { viewModel.finaliseTreatment(it) },
                    onAmend = { prevId, updated, reason, finNow ->
                        viewModel.amendTreatment(prevId, updated, reason, finNow)
                    },
                    onDiscontinue = { id, reason -> viewModel.discontinueTreatment(id, reason) },
                    onPrintFinalised = onPrintFinalisedTreatment
                )
                CaseTab.TIMELINE -> FollowUpTimelineTab(
                    visits = visits,
                    charts = charts,
                    jyotish = jyotish,
                    treatments = treatments,
                    onAddVisitClick = { viewModel.selectCaseTab(CaseTab.CLINICAL) },
                    onOpenTreatmentClick = { viewModel.selectCaseTab(CaseTab.TREATMENT) }
                )
            }
            }
        }
    }

    // In-workspace Reference Library modal sheet — always opens with a brand-new blank query.
    if (uiState.showReferenceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeReferenceSheet,
            sheetState = sheetState,
            containerColor = cs.background
        ) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp)) {
                key(uiState.referenceSheetSessionKey) {
                    ReferenceLibraryScreen(
                        references = snapshot.references,
                        activeCaseId = caseRecord.id,
                        bookmarkedIds = bookmarkedIds,
                        onSearch = viewModel::searchReferences,
                        onSaveReference = viewModel::saveReference,
                        onDeleteReference = viewModel::deleteReference,
                        onToggleBookmark = { refId -> viewModel.toggleBookmark(caseRecord.id, refId) },
                        isSheet = true
                    )
                }
            }
        }
    }

    if (uiState.showExportDialog) {
        ExportCaseDialog(
            caseRecord = caseRecord,
            onDismiss = { viewModel.setShowExportDialog(false) },
            onSaveMarkdown = { kind, omit ->
                viewModel.setShowExportDialog(false)
                onExportMarkdown(kind, omit)
            },
            onPrint = { kind, omit ->
                viewModel.setShowExportDialog(false)
                onPrintExport(kind, omit)
            }
        )
    }

    if (showEditMeta) {
        EditCaseMetaDialog(
            caseRecord = caseRecord,
            onDismiss = { showEditMeta = false },
            onSave = { code, name ->
                viewModel.updateCaseMeta(caseRecord.id, code, name)
                showEditMeta = false
            },
            onRequestDelete = {
                showEditMeta = false
                showDeleteConfirm = true
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(bi(lang, "Delete Case?", "केस हटाएँ?")) },
            text = {
                Text(
                    bi(
                        lang,
                        "Permanently delete ${caseRecord.caseCode} and all its visits, charts, Jyotish notes, and treatment records from this device? This cannot be undone unless you have an encrypted backup.",
                        "${caseRecord.caseCode} और उसके सभी विज़िट, कुंडली, टिप्पणियाँ एवं उपचार अभिलेख इस डिवाइस से स्थायी रूप से हट जाएँगे।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteCase(caseRecord.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error)
                ) {
                    Text(bi(lang, "Delete", "हटाएँ"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(bi(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaseReviewSummaryPane(
    visits: List<ClinicalVisit>,
    charts: List<ChartVersion>,
    selectedChart: ChartVersion?,
    jyotish: JyotishNotesRecord,
    treatments: List<TreatmentRecord>,
    mobileMode: MobileReviewMode,
    onSelectMobileMode: (MobileReviewMode) -> Unit,
    onSelectChartVersion: (String) -> Unit,
    onOpenTab: (CaseTab) -> Unit,
    onOpenTodayOutlook: () -> Unit,
    onOpenReferenceSheet: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            // Side-by-side desktop/tablet Case Review workspace
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ClinicalSummaryPanel(
                            visits = visits,
                            treatments = treatments,
                            onOpenTab = onOpenTab,
                            onOpenReferenceSheet = onOpenReferenceSheet
                        )
                    }
                }
                VerticalDivider(color = desk.hairline)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        KundliSummaryPanel(
                            charts = charts,
                            selectedChart = selectedChart,
                            jyotish = jyotish,
                            onSelectChartVersion = onSelectChartVersion,
                            onOpenTab = onOpenTab,
                            onOpenTodayOutlook = onOpenTodayOutlook,
                            compact = false
                        )
                    }
                }
            }
        } else {
            // Mobile Case Review: unified split view (both panels visible without switching screens)
            // plus quick segmented toggle for focused reading.
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = cs.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MobileReviewMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = mobileMode == mode,
                                    onClick = { onSelectMobileMode(mode) },
                                    label = { Text(bi(lang, mode.en, mode.hi), style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                        HorizontalDivider(color = desk.hairline)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (mobileMode == MobileReviewMode.SPLIT || mobileMode == MobileReviewMode.CLINICAL) {
                        item {
                            ClinicalSummaryPanel(
                                visits = visits,
                                treatments = treatments,
                                onOpenTab = onOpenTab,
                                onOpenReferenceSheet = onOpenReferenceSheet
                            )
                        }
                    }
                    if (mobileMode == MobileReviewMode.SPLIT || mobileMode == MobileReviewMode.KUNDLI) {
                        item {
                            KundliSummaryPanel(
                                charts = charts,
                                selectedChart = selectedChart,
                                jyotish = jyotish,
                                onSelectChartVersion = onSelectChartVersion,
                                onOpenTab = onOpenTab,
                                onOpenTodayOutlook = onOpenTodayOutlook,
                                compact = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClinicalSummaryPanel(
    visits: List<ClinicalVisit>,
    treatments: List<TreatmentRecord>,
    onOpenTab: (CaseTab) -> Unit,
    onOpenReferenceSheet: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    val latestVisit = visits.firstOrNull()
    val latestFinalTx = treatments.firstOrNull { it.status == TreatmentStatus.FINALISED }
    val draftCount = treatments.count { it.status == TreatmentStatus.DRAFT }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionRuleHeader(
            title = bi(lang, "Clinical Case Record", "नैदानिक केस अभिलेख"),
            accent = cs.primary,
            trailing = {
                StatusPill(
                    text = bi(lang, "CLINICAL", "नैदानिक"),
                    fg = cs.onPrimaryContainer,
                    bg = cs.primaryContainer,
                    mono = true
                )
            }
        )

        // Return-visit snapshot: what was prescribed last time + last visit date
        DossierCard(accentBarColor = cs.primary) {
            Text(
                text = bi(lang, "LAST FINALISED TREATMENT ENTRY", "पिछला अंतिम उपचार अभिलेख"),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            if (latestFinalTx != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = latestFinalTx.remedyOrProductName,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TreatmentStatusPill(latestFinalTx.status)
                }
                val details = listOfNotNull(
                    latestFinalTx.potency.takeIf { it.isNotBlank() && it != "—" },
                    latestFinalTx.dose.takeIf { it.isNotBlank() && it != "—" },
                    latestFinalTx.frequency.takeIf { it.isNotBlank() },
                    latestFinalTx.duration.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (details.isNotBlank()) {
                    Text(details, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = bi(
                        lang,
                        "Decision: ${latestFinalTx.decisionDate} · v${latestFinalTx.versionNumber}",
                        "निर्णय: ${latestFinalTx.decisionDate} · v${latestFinalTx.versionNumber}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.outline
                )
            } else {
                Text(
                    text = bi(lang, "No finalised treatment recorded yet.", "अभी कोई अंतिम उपचार दर्ज नहीं है।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            if (draftCount > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = bi(lang, "$draftCount draft entry(s) awaiting manual finalisation.", "$draftCount प्रारूप अंतिम किए जाने की प्रतीक्षा में।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = desk.draftFg
                )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenTab(CaseTab.TREATMENT) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Medication, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi(lang, "Treatment Record", "उपचार अभिलेख"))
                }
                OutlinedButton(
                    onClick = onOpenReferenceSheet,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi(lang, "Open Reference", "संदर्भ खोलें"))
                }
            }
        }

        // Clinical timeline preview (recent visits)
        DossierCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bi(lang, "Clinical Timeline (${visits.size})", "नैदानिक क्रम (${visits.size})"),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = { onOpenTab(CaseTab.CLINICAL) }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(bi(lang, "Add / Edit", "जोड़ें"))
                }
            }
            if (visits.isEmpty()) {
                Text(
                    text = bi(lang, "No clinical visits recorded yet.", "अभी कोई विज़िट दर्ज नहीं है।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                visits.take(4).forEachIndexed { idx, v ->
                    if (idx > 0) HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Visit #${v.visitNumber} · ${v.visitDate}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoDataFamily),
                            color = cs.primary
                        )
                        if (v.nextFollowUpDate.isNotBlank()) {
                            Text(
                                text = "FU ${v.nextFollowUpDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    if (v.chiefConcern.isNotBlank()) {
                        Text(
                            text = v.chiefConcern,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (v.practitionerAssessment.isNotBlank()) {
                        Text(
                            text = "${bi(lang, "Assessment", "मूल्यांकन")}: ${v.practitionerAssessment}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (visits.size > 4 || latestVisit != null) {
                    TextButton(onClick = { onOpenTab(CaseTab.TIMELINE) }) {
                        Text(bi(lang, "View full timeline", "पूरा क्रम देखें"))
                    }
                }
            }
        }
    }
}

@Composable
private fun KundliSummaryPanel(
    charts: List<ChartVersion>,
    selectedChart: ChartVersion?,
    jyotish: JyotishNotesRecord,
    onSelectChartVersion: (String) -> Unit,
    onOpenTab: (CaseTab) -> Unit,
    onOpenTodayOutlook: () -> Unit,
    compact: Boolean
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionRuleHeader(
            title = bi(lang, "Kundli, Dasha & Jyotish Notes", "कुंडली, दशा एवं ज्योतिष टिप्पणियाँ"),
            accent = cs.secondary,
            trailing = {
                StatusPill(
                    text = bi(lang, "JYOTISH", "ज्योतिष"),
                    fg = cs.onSecondaryContainer,
                    bg = cs.secondaryContainer,
                    mono = true
                )
            }
        )

        DossierCard(accentBarColor = cs.secondary) {
            if (selectedChart == null) {
                Text(
                    text = bi(lang, "No kundli calculated yet.", "अभी कोई कुंडली गणना नहीं हुई है।"),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bi(
                        lang,
                        "Enter separate birth details and confirm location & time zone to compute the D1 Lagna chart and Vimshottari Dasha.",
                        "D1 लग्न कुंडली और विंशोत्तरी दशा की गणना के लिए जन्म विवरण दर्ज करें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onOpenTab(CaseTab.KUNDLI) },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.secondary)
                ) {
                    Text(bi(lang, "Enter Birth Details", "जन्म विवरण दर्ज करें"))
                }
            } else {
                val c = selectedChart.computed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CalculatedBadge("D1 · v${selectedChart.versionNumber}")
                        TimeAccuracyPill(c.timeAccuracy)
                    }
                    TextButton(onClick = { onOpenTab(CaseTab.KUNDLI) }) {
                        Text(bi(lang, "Full Chart", "पूर्ण कुंडली"))
                    }
                }
                if (charts.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        charts.take(5).forEach { ch ->
                            FilterChip(
                                selected = ch.id == selectedChart.id,
                                onClick = { onSelectChartVersion(ch.id) },
                                label = { Text("v${ch.versionNumber}") }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    NorthIndianChart(
                        chart = c,
                        compact = compact,
                        modifier = Modifier.widthIn(max = 310.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${selectedChart.birthDetails.dateOfBirth} · " +
                        (if (c.timeAccuracy == TimeAccuracy.UNKNOWN) bi(lang, "Time unknown", "समय अज्ञात") else selectedChart.birthDetails.localTime) +
                        " · ${selectedChart.birthDetails.locationName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = "${selectedChart.settings.ayanamsa.en}: ${c.ayanamsaDms} · ${selectedChart.settings.houseConvention.en}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.outline
                )

                // Active Vimshottari Dasha
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = desk.hairline)
                Spacer(Modifier.height(8.dp))
                val activeDasha = remember(c.dasha) {
                    VedicAstrologyEngine.findActiveDasha(c.dasha, LocalDate.now())
                }
                Text(
                    text = bi(lang, "CURRENT VIMSHOTTARI DASHA", "वर्तमान विंशोत्तरी दशा"),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                if (c.timeAccuracy == TimeAccuracy.UNKNOWN || c.dasha == null) {
                    Text(
                        text = bi(
                            lang,
                            "Undetermined (birth time unknown). Dasha is never inferred from symptoms.",
                            "अनिर्धारित (जन्म समय अज्ञात)।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = desk.warningFg
                    )
                } else if (activeDasha != null) {
                    val md = VedicConstants.grah(activeDasha.first.lordId).shortLabel(lang)
                    val ad = activeDasha.second?.let { VedicConstants.grah(it.lordId).shortLabel(lang) } ?: "—"
                    Text(
                        text = "$md MD / $ad AD",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.secondary
                    )
                    val span = activeDasha.second?.let { "${it.startDate} → ${it.endDate}" }
                        ?: "${activeDasha.first.startDate} → ${activeDasha.first.endDate}"
                    Text(span, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                } else {
                    Text(
                        text = c.dasha.balanceSummary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenTodayOutlook,
                    modifier = Modifier.testTag("summary_open_outlook_button")
                ) {
                    Text(bi(lang, "See Today's Kundli Health Outlook →", "आज का कुंडली स्वास्थ्य अनुमान देखें →"))
                }
            }
        }

        // Last Jyotish observation snippet (for return visits)
        DossierCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bi(lang, "Practitioner’s Jyotish Notes", "ज्योतिष टिप्पणियाँ"),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = { onOpenTab(CaseTab.JYOTISH) }) {
                    Text(bi(lang, "Open Notes", "टिप्पणियाँ खोलें"))
                }
            }
            val snippet = jyotish.bhavGrahDashaObservations.ifBlank { jyotish.traditionalInterpretation }
            if (snippet.isBlank() && jyotish.chartFactRefs.isEmpty()) {
                Text(
                    text = bi(lang, "No Jyotish notes recorded yet.", "अभी कोई ज्योतिष टिप्पणी नहीं।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                if (snippet.isNotBlank()) {
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (jyotish.chartFactRefs.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bi(
                            lang,
                            "${jyotish.chartFactRefs.size} copied fact(s) · ${jyotish.datedObservations.size} dated observation(s) · ${jyotish.upaayEntries.size} upaay note(s)",
                            "${jyotish.chartFactRefs.size} कॉपी किए गए तथ्य · ${jyotish.datedObservations.size} तिथिवार अवलोकन · ${jyotish.upaayEntries.size} उपाय"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.outline
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportCaseDialog(
    caseRecord: CaseRecord,
    onDismiss: () -> Unit,
    onSaveMarkdown: (ExportKind, Boolean) -> Unit,
    onPrint: (ExportKind, Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedKind by rememberSaveable { mutableStateOf(ExportKind.A_CLINICAL) }
    var omitIdentifying by rememberSaveable { mutableStateOf(false) }
    var confirmPrivatePrint by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Export / Print Case Records", "केस अभिलेख निर्यात / प्रिंट")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = bi(
                        lang,
                        "Records are kept strictly separate. Nothing is uploaded or shared automatically.",
                        "अभिलेख स्पष्ट रूप से अलग रखे जाते हैं। कुछ भी स्वतः अपलोड नहीं होता।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExportKind.entries.forEach { kind ->
                    val selected = selectedKind == kind
                    Surface(
                        onClick = {
                            selectedKind = kind
                            confirmPrivatePrint = false
                        },
                        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else LocalDeskColors.current.hairline
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${kind.code}. ${bi(lang, kind.titleEn, kind.titleHi)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val desc = when (kind) {
                                    ExportKind.A_CLINICAL -> bi(lang, "Clinical visits & treatment records only. Excludes kundli and upaay.", "केवल नैदानिक विज़िट और उपचार। कुंडली/उपाय शामिल नहीं।")
                                    ExportKind.B_JYOTISH -> bi(lang, "Calculated chart, dasha, Jyotish notes & upaay only. Excludes clinical records.", "केवल कुंडली, दशा एवं ज्योतिष टिप्पणियाँ।")
                                    ExportKind.C_COMBINED_PRIVATE -> bi(lang, "Visibly separated into Calculated Chart, Jyotish Interpretation, and Clinical Decision. Private internal use only.", "तीन अलग खंडों में संयुक्त समीक्षा। केवल निजी उपयोग हेतु।")
                                }
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = omitIdentifying, onCheckedChange = { omitIdentifying = it })
                    Text(
                        text = bi(lang, "Omit identifying patient name (${caseRecord.patientName.ifBlank { "none" }})", "रोगी का नाम हटाएँ"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (selectedKind == ExportKind.C_COMBINED_PRIVATE) {
                    NoticeBanner(
                        text = bi(
                            lang,
                            "Export C is a private internal review and is NOT intended for patient-facing printouts.",
                            "निर्यात C निजी आंतरिक समीक्षा है; रोगी को देने वाले प्रिंटआउट के लिए नहीं।"
                        ),
                        isWarning = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmPrivatePrint, onCheckedChange = { confirmPrivatePrint = it })
                        Text(
                            text = bi(lang, "Confirm internal practitioner-only use before printing Export C", "केवल आंतरिक उपयोग की पुष्टि करें"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onPrint(selectedKind, omitIdentifying) },
                    enabled = selectedKind != ExportKind.C_COMBINED_PRIVATE || confirmPrivatePrint
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(bi(lang, "Print", "प्रिंट"))
                }
                Button(
                    onClick = { onSaveMarkdown(selectedKind, omitIdentifying) },
                    modifier = Modifier.testTag("export_save_button")
                ) {
                    Text(bi(lang, "Save File", "फ़ाइल सहेजें"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}

@Composable
private fun EditCaseMetaDialog(
    caseRecord: CaseRecord,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onRequestDelete: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var code by rememberSaveable { mutableStateOf(caseRecord.caseCode) }
    var name by rememberSaveable { mutableStateOf(caseRecord.patientName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Edit Case Details", "केस विवरण संपादित करें")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(bi(lang, "Case ID", "केस आईडी")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(bi(lang, "Patient Name", "रोगी का नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = onRequestDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi(lang, "Delete this case", "यह केस हटाएँ"))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(code, name) }, enabled = code.isNotBlank()) {
                Text(bi(lang, "Save", "सहेजें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(bi(lang, "Cancel", "रद्द करें")) }
        }
    )
}
