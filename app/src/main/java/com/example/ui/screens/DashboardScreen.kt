package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.astrology.VedicConstants
import com.example.data.DecryptedVaultSnapshot
import com.example.domain.model.CaseRecord
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentStatus
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.security.AppPreferences
import com.example.ui.CaseTab
import com.example.ui.DashboardTab
import com.example.ui.DeskUiState
import com.example.ui.MainViewModel
import com.example.ui.components.CalculatedBadge
import com.example.ui.components.DemoBadge
import com.example.ui.components.DossierCard
import com.example.ui.components.LanguageToggleButton
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DeskUiState,
    preferences: AppPreferences,
    snapshot: DecryptedVaultSnapshot,
    viewModel: MainViewModel,
    onRequestBackupExport: (passphrase: String) -> Unit,
    onRequestBackupImport: () -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    BackHandler(enabled = uiState.dashboardTab != DashboardTab.CASES) {
        viewModel.selectDashboardTab(DashboardTab.CASES)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        val navItems = listOf(
            Triple(DashboardTab.CASES, Icons.Filled.FolderOpen, Icons.Outlined.FolderOpen),
            Triple(DashboardTab.FOLLOW_UPS, Icons.Filled.EventRepeat, Icons.Outlined.EventRepeat),
            Triple(DashboardTab.REFERENCE, Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
            Triple(DashboardTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings)
        )

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = cs.background,
            snackbarHost = snackbarHost,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, desk.hairline),
                                    modifier = Modifier.size(36.dp).testTag("dashboard_brand_logo")
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.planet_homeo_logo),
                                        contentDescription = bi(lang, "Planet Homeo logo", "प्लैनेट होम्यो लोगो"),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = bi(lang, "Private Case Desk", "निजी केस डेस्क"),
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bi(lang, "Kundli & Homeopathy", "कुंडली एवं होम्योपैथी"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            LanguageToggleButton(
                                language = lang,
                                onToggle = viewModel::toggleLanguage
                            )
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = viewModel::lockVault,
                                modifier = Modifier.testTag("lock_vault_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = bi(lang, "Lock vault", "तिजोरी लॉक करें")
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = desk.hairline)
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = desk.hairline)
                        NavigationBar(containerColor = cs.surface) {
                            navItems.forEach { (tab, filled, outlined) ->
                                val selected = uiState.dashboardTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDashboardTab(tab) },
                                    icon = { Icon(if (selected) filled else outlined, contentDescription = null) },
                                    label = { Text(bi(lang, tab.en, tab.hi), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (uiState.dashboardTab == DashboardTab.CASES) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.setShowNewCaseDialog(true) },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(bi(lang, "New Case", "नया केस")) },
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                        modifier = Modifier.testTag("new_case_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(
                        containerColor = cs.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        navItems.forEach { (tab, filled, outlined) ->
                            val selected = uiState.dashboardTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectDashboardTab(tab) },
                                icon = { Icon(if (selected) filled else outlined, contentDescription = null) },
                                label = { Text(bi(lang, tab.en, tab.hi)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = desk.hairline)
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (uiState.dashboardTab) {
                        DashboardTab.CASES -> RecentCasesPane(
                            query = uiState.caseSearchQuery,
                            onQueryChange = viewModel::updateCaseSearch,
                            preferences = preferences,
                            snapshot = snapshot,
                            onOpenCase = { viewModel.openCase(it) },
                            onOpenSettings = { viewModel.selectDashboardTab(DashboardTab.SETTINGS) },
                            onNewCase = { viewModel.setShowNewCaseDialog(true) }
                        )
                        DashboardTab.FOLLOW_UPS -> FollowUpsPane(
                            snapshot = snapshot,
                            onOpenCase = { viewModel.openCase(it, CaseTab.TIMELINE) }
                        )
                        DashboardTab.REFERENCE -> ReferenceLibraryScreen(
                            references = snapshot.references,
                            activeCaseId = null,
                            bookmarkedIds = emptySet(),
                            onSearch = viewModel::searchReferences,
                            onSaveReference = viewModel::saveReference,
                            onDeleteReference = viewModel::deleteReference,
                            onToggleBookmark = null
                        )
                        DashboardTab.SETTINGS -> SettingsBackupScreen(
                            preferences = preferences,
                            uiState = uiState,
                            viewModel = viewModel,
                            onRequestBackupExport = onRequestBackupExport,
                            onRequestBackupImport = onRequestBackupImport
                        )
                    }
                }
            }
        }
    }

    if (uiState.showNewCaseDialog) {
        val suggestedCode = remember(snapshot.cases) {
            val year = LocalDate.now().year
            val existing = snapshot.cases.map { it.caseCode.uppercase(Locale.US) }.toSet()
            var n = snapshot.cases.size + 1
            var candidate = String.format(Locale.US, "CD-%d-%03d", year, n)
            while (candidate.uppercase(Locale.US) in existing) {
                n += 1
                candidate = String.format(Locale.US, "CD-%d-%03d", year, n)
            }
            candidate
        }
        NewCaseDialog(
            suggestedCode = suggestedCode,
            onDismiss = { viewModel.setShowNewCaseDialog(false) },
            onCreate = { code, name -> viewModel.createCase(code, name) }
        )
    }
}

@Composable
private fun RecentCasesPane(
    query: String,
    onQueryChange: (String) -> Unit,
    preferences: AppPreferences,
    snapshot: DecryptedVaultSnapshot,
    onOpenCase: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onNewCase: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    val filtered = remember(snapshot.cases, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) snapshot.cases
        else snapshot.cases.filter {
            it.caseCode.lowercase().contains(q) || it.patientName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!preferences.readiness.allVerified) {
            item {
                Surface(
                    onClick = onOpenSettings,
                    color = desk.warningBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, desk.warningFg.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bi(
                            lang,
                            "Evaluation mode: Not yet marked ready for real patient records. Tap to review the verification checklist in Settings.",
                            "मूल्यांकन मोड: वास्तविक रोगी अभिलेखों के लिए अभी सत्यापित नहीं। सेटिंग्स में जाँच-सूची देखने के लिए टैप करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = desk.warningFg,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(bi(lang, "Search by Case ID or patient name…", "केस आईडी या रोगी के नाम से खोजें…"))
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = bi(lang, "Clear search", "खोज साफ़ करें"))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("case_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bi(lang, "Recent Cases (${filtered.size})", "हाल के केस (${filtered.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onBackground
                )
                Text(
                    text = bi(lang, "Tap a case to open Case Review", "केस समीक्षा खोलने के लिए टैप करें"),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                DossierCard {
                    Text(
                        text = if (query.isBlank()) {
                            bi(lang, "No private cases yet.", "अभी कोई निजी केस नहीं है।")
                        } else {
                            bi(lang, "No case matched \"$query\".", "\"$query\" से कोई केस नहीं मिला।")
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bi(
                            lang,
                            "Create a case with a unique Case ID (and optional patient name) to open the side-by-side Case Review workspace.",
                            "साइड-बाय-साइड केस समीक्षा खोलने के लिए एक नई केस आईडी बनाएँ।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    if (query.isBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onNewCase) {
                            Text(bi(lang, "New Case", "नया केस"))
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { caseRecord ->
                CaseSummaryCard(
                    caseRecord = caseRecord,
                    snapshot = snapshot,
                    onClick = { onOpenCase(caseRecord.id) }
                )
            }
        }
    }
}

@Composable
private fun CaseSummaryCard(
    caseRecord: CaseRecord,
    snapshot: DecryptedVaultSnapshot,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    val visits = remember(snapshot.visits, caseRecord.id) {
        snapshot.visits.filter { it.caseId == caseRecord.id }.sortedByDescending { it.visitNumber }
    }
    val latestVisit = visits.firstOrNull()
    val latestChart = remember(snapshot.charts, caseRecord.id) {
        snapshot.charts.filter { it.caseId == caseRecord.id }.maxByOrNull { it.versionNumber }
    }
    val latestFinalTx = remember(snapshot.treatments, caseRecord.id) {
        snapshot.treatments
            .filter { it.caseId == caseRecord.id && it.status == TreatmentStatus.FINALISED }
            .maxByOrNull { it.finalisedAtMillis ?: it.createdAtMillis }
    }

    DossierCard(
        onClick = onClick,
        modifier = Modifier.testTag("case_card_${caseRecord.caseCode}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = caseRecord.caseCode,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoDataFamily),
                    color = cs.primary
                )
                if (caseRecord.isDemo) DemoBadge()
            }
            Text(
                text = bi(lang, "${visits.size} visit(s)", "${visits.size} विज़िट"),
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }

        if (caseRecord.patientName.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = caseRecord.patientName,
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = desk.hairline)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bi(lang, "LAST FINALISED ENTRY", "अंतिम उपचार"),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = latestFinalTx?.let {
                        buildString {
                            append(it.remedyOrProductName)
                            if (it.potency.isNotBlank() && it.potency != "—") append(" ${it.potency}")
                        }
                    } ?: bi(lang, "None finalised", "कोई अंतिम नहीं"),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (latestFinalTx != null) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bi(lang, "LATEST KUNDLI", "नवीनतम कुंडली"),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = when {
                        latestChart == null -> bi(lang, "Not calculated", "गणना नहीं")
                        latestChart.computed.timeAccuracy == TimeAccuracy.UNKNOWN ->
                            bi(lang, "Time unknown · v${latestChart.versionNumber}", "समय अज्ञात · v${latestChart.versionNumber}")
                        else -> {
                            val lagnaName = latestChart.computed.lagna?.let {
                                VedicConstants.rashi(it.rashiIndex).shortLabel(lang)
                            } ?: "—"
                            "$lagnaName · v${latestChart.versionNumber}"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = latestVisit?.let {
                    bi(lang, "Last visit: ${it.visitDate}", "अंतिम विज़िट: ${it.visitDate}")
                } ?: bi(lang, "No visits recorded", "कोई विज़िट नहीं"),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            val nextFu = visits.mapNotNull { it.nextFollowUpDate.takeIf(String::isNotBlank) }.maxOrNull()
            if (nextFu != null) {
                StatusPill(
                    text = bi(lang, "Follow-up $nextFu", "फॉलो-अप $nextFu"),
                    fg = cs.onPrimaryContainer,
                    bg = cs.primaryContainer,
                    mono = true
                )
            }
        }
    }
}

@Composable
private fun FollowUpsPane(
    snapshot: DecryptedVaultSnapshot,
    onOpenCase: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val caseById = remember(snapshot.cases) { snapshot.cases.associateBy { it.id } }

    val scheduled = remember(snapshot.visits, caseById) {
        snapshot.visits
            .filter { it.nextFollowUpDate.isNotBlank() && caseById.containsKey(it.caseId) }
            .sortedBy { it.nextFollowUpDate }
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = bi(lang, "Scheduled Follow-ups (${scheduled.size})", "निर्धारित फॉलो-अप (${scheduled.size})"),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = bi(
                    lang,
                    "Sorted by next follow-up date entered on clinical visits.",
                    "नैदानिक विज़िट में दर्ज अगली फॉलो-अप तिथि के अनुसार क्रमबद्ध।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        if (scheduled.isEmpty()) {
            item {
                NoticeBanner(
                    text = bi(
                        lang,
                        "No follow-up dates scheduled yet. Add a Next Follow-up Date inside any clinical visit to track it here.",
                        "अभी कोई फॉलो-अप तिथि निर्धारित नहीं है।"
                    )
                )
            }
        } else {
            items(scheduled, key = { it.id }) { visit ->
                val c = caseById.getValue(visit.caseId)
                DossierCard(onClick = { onOpenCase(c.id) }, accentBarColor = cs.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${c.caseCode}${if (c.patientName.isNotBlank()) " · ${c.patientName}" else ""}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = bi(lang, "From Visit #${visit.visitNumber} (${visit.visitDate})", "विज़िट #${visit.visitNumber} (${visit.visitDate}) से"),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        CalculatedBadge(visit.nextFollowUpDate)
                    }
                    if (visit.followUpPlan.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(visit.followUpPlan, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun NewCaseDialog(
    suggestedCode: String,
    onDismiss: () -> Unit,
    onCreate: (caseCode: String, patientName: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var caseCode by rememberSaveable { mutableStateOf(suggestedCode) }
    var patientName by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(lang, "Create Private Case", "नया निजी केस बनाएँ")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caseCode,
                    onValueChange = { caseCode = it },
                    label = { Text(bi(lang, "Case ID *", "केस आईडी *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_case_code_input")
                )
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it },
                    label = { Text(bi(lang, "Patient Name (for lookup on return visits)", "रोगी का नाम (अगली विज़िट में खोज हेतु)")) },
                    singleLine = true,
                    supportingText = {
                        Text(
                            bi(
                                lang,
                                "Encrypted locally. Can be omitted from any export or printout.",
                                "स्थानीय रूप से एन्क्रिप्टेड। निर्यात या प्रिंट से हटाया जा सकता है।"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("new_case_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(caseCode, patientName) },
                enabled = caseCode.isNotBlank(),
                modifier = Modifier.testTag("new_case_confirm_button")
            ) {
                Text(bi(lang, "Create & Open", "बनाएँ और खोलें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}
