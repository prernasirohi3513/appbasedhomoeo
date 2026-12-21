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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.astrology.VedicAstrologyEngine
import com.example.data.local.CaseDeskDatabase
import com.example.domain.model.AyanamsaType
import com.example.domain.model.DashaYearMode
import com.example.domain.model.HouseConvention
import com.example.domain.model.NodeMode
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.security.AppPreferences
import com.example.security.VaultCrypto
import com.example.ui.DeskUiState
import com.example.ui.MainViewModel
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalDeskColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBackupScreen(
    preferences: AppPreferences,
    uiState: DeskUiState,
    viewModel: MainViewModel,
    onRequestBackupExport: (passphrase: String) -> Unit,
    onRequestBackupImport: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current
    val context = LocalContext.current

    var labelInput by rememberSaveable(preferences.practitionerLabel) { mutableStateOf(preferences.practitionerLabel) }
    var showChangePassDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupPassDialog by rememberSaveable { mutableStateOf(false) }
    var restorePassInput by remember { mutableStateOf("") }

    val dbPath = context.getDatabasePath(CaseDeskDatabase.DATABASE_NAME).absolutePath
    val prefsDir = "${context.applicationInfo.dataDir}/shared_prefs/case_desk_vault_prefs.xml"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Settings, Security & Backup", "सेटिंग्स, सुरक्षा एवं बैकअप"),
                    accent = cs.primary
                )
            }

            // Readiness checklist
            item {
                val r = preferences.readiness
                DossierCard(accentBarColor = if (r.allVerified) desk.finalFg else desk.warningFg) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bi(lang, "Practice Readiness Checklist", "उपयोग-पूर्व सत्यापन सूची"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        StatusPill(
                            text = if (r.allVerified) bi(lang, "VERIFIED", "सत्यापित") else bi(lang, "DEMO / EVAL", "मूल्यांकन"),
                            fg = if (r.allVerified) desk.finalFg else desk.warningFg,
                            bg = if (r.allVerified) desk.finalBg else desk.warningBg,
                            mono = true
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bi(
                            lang,
                            "Do not treat this software as ready for real patient records until you have independently verified all four items below.",
                            "नीचे दिए चारों बिंदु सत्यापित करने तक इस ऐप को वास्तविक रोगी अभिलेखों के लिए उपयोग न करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    ChecklistRow(
                        checked = r.verifiedAccessControl,
                        label = bi(lang, "Verified vault passphrase lock, auto-lock, and device screen lock", "पासफ़्रेज़ लॉक, ऑटो-लॉक और डिवाइस लॉक सत्यापित"),
                        onToggle = { viewModel.updateReadiness(r.copy(verifiedAccessControl = it)) }
                    )
                    ChecklistRow(
                        checked = r.verifiedLocalStorage,
                        label = bi(lang, "Reviewed local storage location and encryption limitations below", "स्थानीय संग्रहण व एन्क्रिप्शन सीमाएँ पढ़ीं"),
                        onToggle = { viewModel.updateReadiness(r.copy(verifiedLocalStorage = it)) }
                    )
                    ChecklistRow(
                        checked = r.verifiedBackupRestore,
                        label = bi(lang, "Tested creating and restoring an encrypted backup with a fictional case", "काल्पनिक केस से एन्क्रिप्टेड बैकअप व रीस्टोर जाँचा"),
                        onToggle = { viewModel.updateReadiness(r.copy(verifiedBackupRestore = it)) }
                    )
                    ChecklistRow(
                        checked = r.verifiedRecordHandlingRules,
                        label = bi(lang, "Confirmed compliance with applicable local health-record & privacy rules", "लागू स्थानीय स्वास्थ्य-अभिलेख नियम सत्यापित"),
                        onToggle = { viewModel.updateReadiness(r.copy(verifiedRecordHandlingRules = it)) }
                    )
                }
            }

            // Encrypted Backup & Restore
            item {
                DossierCard(accentBarColor = cs.primary) {
                    Text(bi(lang, "Encrypted Backup & Restore", "एन्क्रिप्टेड बैकअप एवं रीस्टोर"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = bi(
                            lang,
                            "Backups are explicit practitioner actions saved as AES-256-GCM encrypted files (.pcdb) using PBKDF2-HMAC-SHA256 (210,000 iterations). Android cloud auto-backup is disabled.",
                            "बैकअप आपकी स्पष्ट अनुमति से AES-256-GCM एन्क्रिप्टेड फ़ाइल (.pcdb) के रूप में सहेजे जाते हैं। Android क्लाउड ऑटो-बैकअप बंद है।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showBackupPassDialog = true },
                            modifier = Modifier.testTag("create_backup_button")
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(lang, "Create Encrypted Backup", "एन्क्रिप्टेड बैकअप बनाएँ"))
                        }
                        OutlinedButton(
                            onClick = onRequestBackupImport,
                            modifier = Modifier.testTag("restore_backup_button")
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(lang, "Restore from Backup", "बैकअप से रीस्टोर करें"))
                        }
                    }
                }
            }

            // Security & Vault Lock
            item {
                DossierCard {
                    Text(bi(lang, "Vault Security & Lock", "तिजोरी सुरक्षा एवं लॉक"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(bi(lang, "Block screenshots & recents preview", "स्क्रीनशॉट व रीसेंट्स पूर्वावलोकन रोकें"), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = bi(
                                    lang,
                                    "Optional (FLAG_SECURE). Off by default so live previews remain visible; enabling it hides screenshots, recents, and remote emulator streams as a black screen.",
                                    "वैकल्पिक (FLAG_SECURE)। लाइव पूर्वावलोकन के लिए डिफ़ॉल्ट रूप से बंद; चालू करने पर स्क्रीनशॉट, रीसेंट्स और रिमोट स्ट्रीम काले दिखते हैं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.blockScreenshots,
                            onCheckedChange = viewModel::updateBlockScreenshots,
                            modifier = Modifier.testTag("block_screenshots_switch")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(bi(lang, "Auto-lock after backgrounding", "बैकग्राउंड में ऑटो-लॉक अवधि"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 5, 15, 30).forEach { min ->
                            FilterChip(
                                selected = preferences.autoLockMinutes == min,
                                onClick = { viewModel.updateAutoLockMinutes(min) },
                                label = { Text("${min}m") }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showChangePassDialog = true }) {
                            Icon(Icons.Outlined.Password, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(lang, "Change Passphrase", "पासफ़्रेज़ बदलें"))
                        }
                        OutlinedButton(onClick = viewModel::lockVault) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(lang, "Lock Vault Now", "अभी लॉक करें"))
                        }
                    }
                }
            }

            // Language, Appearance & Practitioner Label
            item {
                DossierCard {
                    Text(bi(lang, "Language, Display & Audit Label", "भाषा, प्रदर्शन एवं ऑडिट लेबल"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(bi(lang, "Interface labels (notes may be written in either language)", "इंटरफ़ेस भाषा"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { l ->
                            FilterChip(
                                selected = preferences.language == l,
                                onClick = { viewModel.setLanguage(l) },
                                label = { Text(l.displayName) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(bi(lang, "Theme", "थीम"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.darkThemeOverride != true,
                            onClick = { viewModel.updateDarkTheme(false) },
                            label = { Text(bi(lang, "White / Light", "सफेद / हल्का")) }
                        )
                        FilterChip(
                            selected = preferences.darkThemeOverride == true,
                            onClick = { viewModel.updateDarkTheme(true) },
                            label = { Text(bi(lang, "Dark", "गहरा")) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text(bi(lang, "Practitioner audit label (optional)", "चिकित्सक नाम/लेबल (वैकल्पिक)")) },
                        supportingText = { Text(bi(lang, "Stamped on finalised treatment records. Blank defaults to 'Authorised Practitioner'.", "अंतिम उपचार अभिलेख पर दर्ज होता है।")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { viewModel.updatePractitionerLabel(labelInput) }) {
                        Text(bi(lang, "Save Label", "लेबल सहेजें"))
                    }
                }
            }

            // Default Jyotish Calculation Settings
            item {
                val s = preferences.defaultCalculationSettings
                DossierCard(accentBarColor = cs.secondary) {
                    Text(bi(lang, "Default Kundli Calculation Settings", "डिफ़ॉल्ट कुंडली गणना सेटिंग्स"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(bi(lang, "Ayanamsa", "अयनांश"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AyanamsaType.entries.forEach { a ->
                            FilterChip(
                                selected = s.ayanamsa == a,
                                onClick = { viewModel.updateDefaultCalcSettings(s.copy(ayanamsa = a)) },
                                label = { Text(bi(lang, a.en, a.hi), style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(bi(lang, "House Convention", "भाव प्रणाली"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HouseConvention.entries.forEach { h ->
                            FilterChip(
                                selected = s.houseConvention == h,
                                onClick = { viewModel.updateDefaultCalcSettings(s.copy(houseConvention = h)) },
                                label = { Text(bi(lang, h.en, h.hi), style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NodeMode.entries.forEach { n ->
                            FilterChip(
                                selected = s.nodeMode == n,
                                onClick = { viewModel.updateDefaultCalcSettings(s.copy(nodeMode = n)) },
                                label = { Text(bi(lang, n.en, n.hi), style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashaYearMode.entries.forEach { d ->
                            FilterChip(
                                selected = s.dashaYearMode == d,
                                onClick = { viewModel.updateDefaultCalcSettings(s.copy(dashaYearMode = d)) },
                                label = { Text(bi(lang, d.en, d.hi), style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            // Documentation: Guide, Storage, Security Boundaries, Dependencies & Limitations
            item {
                DossierCard {
                    Text(bi(lang, "Quick Practitioner Guide & Documentation", "त्वरित मार्गदर्शिका एवं दस्तावेज़ीकरण"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    DocSection(
                        title = "How to use (5 steps)",
                        body = "1. Create a case: Tap New Case, enter a unique Case ID (and optional patient name for return-visit lookup).\n" +
                            "2. Calculate a chart: Open Kundli & Dasha, enter birth details, pick from the offline city list (or enter coordinates), verify the UTC offset, tick Confirm location & time zone, and tap Calculate & Save New Chart Version. Corrections always append a new version.\n" +
                            "3. Record clinical notes: Open Clinical History and tap Add Visit. Tag provenance (patient reported / practitioner observed / documented in report). Leave blank fields blank.\n" +
                            "4. Record & amend a manual treatment: Open Practitioner’s Treatment Record, tap New Entry, save a Draft, then tap Finalise Practitioner Entry and confirm verbatim values. Use Amend to create a new version while preserving the earlier finalised entry.\n" +
                            "5. Backup & restore: In Settings, tap Create Encrypted Backup, choose a passphrase, and save the .pcdb file. Test restoring it via Restore from Backup."
                    )
                    HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    DocSection(
                        title = "Storage locations & security model",
                        body = "• Database (app-private SQLite): $dbPath\n" +
                            "• Vault metadata & non-PII preferences: $prefsDir\n" +
                            "• Record encryption: AES-256-GCM per row with unique random 96-bit IV and row-bound AAD (`table:id`). A random 256-bit Data Encryption Key is wrapped by your passphrase via PBKDF2-HMAC-SHA256 (210,000 iterations) and held only in memory while unlocked; cleared on lock.\n" +
                            "• Network & privacy: Zero INTERNET permission. Zero external AI, analytics, telemetry, or cloud auto-backup (`allowBackup=\"false\"`). Location lookup is 100% offline.\n" +
                            "• Updating the app: Before updating or migrating devices, create and verify an encrypted .pcdb backup."
                    )
                    HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    DocSection(
                        title = "Known limitations (transparent disclosure)",
                        body = "• Payload-level encryption vs full-file SQLCipher: Patient names, clinical notes, birth details, Jyotish notes, and treatments are stored strictly as AES-256-GCM ciphertext, but SQLite table structure, opaque UUIDs, row counts, and integer timestamps remain unencrypted metadata. Combine with Android full-device encryption and a strong screen lock.\n" +
                            "• Ephemeris scope: Powered by ${VedicAstrologyEngine.ENGINE_NAME}. Typical geocentric planetary accuracy is within arcseconds to ~1 arcminute across 1900–2100. For borderline cusps/degrees within 1 arcminute or pre-1900 dates, cross-check with a full Swiss Ephemeris/DE441 table.\n" +
                            "• Chart scope: Currently computes D1 (Lagna) chart and Vimshottari Mahadasha/Antardasha. Divisional charts (D9/Navamsa, etc.), Ashtakavarga, and Pratyantardasha are not yet included.\n" +
                            "• Clinical boundary: This app does not diagnose, recommend remedies, suggest potencies/doses, or claim dasha causation or therapeutic effect for upaay."
                    )
                    HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    DocSection(
                        title = "Core dependencies",
                        body = "• Jetpack Compose & Material 3 (UI)\n" +
                            "• AndroidX Room 2.7.0 + KSP (local SQLite persistence)\n" +
                            "• Astronomy Engine 2.1.19 (com.github.cosinekitty:astronomy via JitPack, MIT)\n" +
                            "• Moshi 1.15.2 (JSON serialization for encrypted payloads & backups)\n" +
                            "• Android JDK desugaring 2.1.5 (java.time & IANA time zones on API 24+)\n" +
                            "• Standard JVM/Android javax.crypto (PBKDF2WithHmacSHA256, AES/GCM/NoPadding)\n" +
                            "• Robolectric 4.16.1 & JUnit 4 (local JVM acceptance tests)"
                    )
                }
            }
        }
    }

    if (showBackupPassDialog) {
        var bp by remember { mutableStateOf("") }
        var bpConfirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupPassDialog = false },
            title = { Text(bi(lang, "Encrypt Backup File", "बैकअप फ़ाइल एन्क्रिप्ट करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        bi(lang, "Choose a passphrase (min ${VaultCrypto.MIN_PASSPHRASE_LENGTH} chars) to protect the exported .pcdb backup file.", "बैकअप फ़ाइल को सुरक्षित करने के लिए पासफ़्रेज़ चुनें (कम से कम ${VaultCrypto.MIN_PASSPHRASE_LENGTH} अक्षर)।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = bp,
                        onValueChange = { bp = it },
                        label = { Text(bi(lang, "Backup passphrase", "बैकअप पासफ़्रेज़")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bpConfirm,
                        onValueChange = { bpConfirm = it },
                        label = { Text(bi(lang, "Confirm passphrase", "पुष्टि करें")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackupPassDialog = false
                        onRequestBackupExport(bp)
                    },
                    enabled = bp.length >= VaultCrypto.MIN_PASSPHRASE_LENGTH && bp == bpConfirm
                ) { Text(bi(lang, "Choose Save Location", "स्थान चुनें")) }
            },
            dismissButton = { TextButton(onClick = { showBackupPassDialog = false }) { Text(bi(lang, "Cancel", "रद्द करें")) } }
        )
    }

    if (showChangePassDialog) {
        var cur by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var conf by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePassDialog = false },
            title = { Text(bi(lang, "Change Vault Passphrase", "पासफ़्रेज़ बदलें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cur, onValueChange = { cur = it }, label = { Text(bi(lang, "Current passphrase", "वर्तमान पासफ़्रेज़")) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = next, onValueChange = { next = it }, label = { Text(bi(lang, "New passphrase (min 8)", "नया पासफ़्रेज़")) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = conf, onValueChange = { conf = it }, label = { Text(bi(lang, "Confirm new passphrase", "पुष्टि करें")) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.changePassphrase(cur, next, conf) { showChangePassDialog = false }
                    },
                    enabled = cur.isNotEmpty() && next.length >= VaultCrypto.MIN_PASSPHRASE_LENGTH && next == conf
                ) { Text(bi(lang, "Update", "अपडेट करें")) }
            },
            dismissButton = { TextButton(onClick = { showChangePassDialog = false }) { Text(bi(lang, "Cancel", "रद्द करें")) } }
        )
    }

    uiState.pendingRestorePreview?.let { (rawJson, summary) ->
        AlertDialog(
            onDismissRequest = viewModel::cancelRestorePreview,
            title = { Text(bi(lang, "Confirm Backup Restore", "बैकअप रीस्टोर की पुष्टि करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoticeBanner(
                        text = bi(
                            lang,
                            "Restoring will replace all current records on this device with the backup contents below.",
                            "रीस्टोर करने पर इस डिवाइस के सभी वर्तमान अभिलेख इस बैकअप से बदल जाएँगे।"
                        ),
                        isWarning = true
                    )
                    Text(
                        text = "Exported: ${summary.exportedAtUtc}\n" +
                            "Cases: ${summary.caseCount}\n" +
                            "Clinical visits: ${summary.visitCount}\n" +
                            "Chart versions: ${summary.chartCount}\n" +
                            "Treatment entries: ${summary.treatmentCount}\n" +
                            "Reference entries: ${summary.referenceCount}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = restorePassInput,
                        onValueChange = { restorePassInput = it },
                        label = { Text(bi(lang, "Re-enter backup passphrase to confirm", "पुष्टि हेतु बैकअप पासफ़्रेज़")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = restorePassInput
                        restorePassInput = ""
                        viewModel.confirmRestore(rawJson, p)
                    },
                    enabled = restorePassInput.isNotEmpty()
                ) { Text(bi(lang, "Replace & Restore", "बदलें और रीस्टोर करें")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    restorePassInput = ""
                    viewModel.cancelRestorePreview()
                }) { Text(bi(lang, "Cancel", "रद्द करें")) }
            }
        )
    }
}

@Composable
private fun ChecklistRow(checked: Boolean, label: String, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DocSection(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
    Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
