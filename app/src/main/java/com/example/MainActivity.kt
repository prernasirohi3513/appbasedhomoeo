package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.export.ExportFormatter
import com.example.export.ExportKind
import com.example.export.PrintHelper
import com.example.i18n.LocalAppLanguage
import com.example.security.VaultState
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseReviewScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.CaseDeskTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        val app = application as CaseDeskApplication
        MainViewModel.factory(app.vaultSession, app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.blockScreenshots) {
                if (preferences.blockScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(uiState.snackbarMessage) {
                val msg = uiState.snackbarMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearSnackbar()
                }
            }

            val scope = rememberCoroutineScope()
            var pendingBackupPassphrase by remember { mutableStateOf<String?>(null) }
            var pendingExportMarkdown by remember { mutableStateOf<String?>(null) }
            var importedBackupRawJson by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(vaultState) {
                if (vaultState != VaultState.Unlocked) {
                    pendingBackupPassphrase = null
                    pendingExportMarkdown = null
                    importedBackupRawJson = null
                }
            }

            val backupExportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                val pass = pendingBackupPassphrase
                pendingBackupPassphrase = null
                if (uri != null && pass != null) {
                    scope.launch {
                        val res = viewModel.buildEncryptedBackupJson(pass)
                        res.onSuccess { json ->
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    contentResolver.openOutputStream(uri)?.use { out ->
                                        out.write(json.toByteArray(StandardCharsets.UTF_8))
                                    } ?: error("Could not open destination file.")
                                }
                            }.onSuccess {
                                viewModel.showMessage("Encrypted backup saved.")
                            }.onFailure { e ->
                                viewModel.showMessage(e.message ?: "Failed to write backup.")
                            }
                        }.onFailure { e ->
                            viewModel.showMessage(e.message ?: "Failed to create backup.")
                        }
                    }
                }
            }

            val backupImportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                contentResolver.openInputStream(uri)?.use { input ->
                                    input.readBytes().toString(StandardCharsets.UTF_8)
                                } ?: error("Could not read backup file.")
                            }
                        }.onSuccess { raw ->
                            importedBackupRawJson = raw
                        }.onFailure { e ->
                            viewModel.showMessage(e.message ?: "Failed to read backup.")
                        }
                    }
                }
            }

            val markdownExportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/markdown")
            ) { uri ->
                val content = pendingExportMarkdown
                pendingExportMarkdown = null
                if (uri != null && content != null) {
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                contentResolver.openOutputStream(uri)?.use { out ->
                                    out.write(content.toByteArray(StandardCharsets.UTF_8))
                                } ?: error("Could not open destination file.")
                            }
                        }.onSuccess {
                            viewModel.showMessage("Export file saved locally.")
                        }.onFailure { e ->
                            viewModel.showMessage(e.message ?: "Export failed.")
                        }
                    }
                }
            }

            val darkTheme = preferences.darkThemeOverride ?: false
            LaunchedEffect(darkTheme) {
                if (darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    )
                }
            }

            CompositionLocalProvider(LocalAppLanguage provides preferences.language) {
                CaseDeskTheme(darkTheme = darkTheme) {
                    when (vaultState) {
                        VaultState.NeedsSetup, VaultState.Locked -> {
                            AuthScreen(
                                vaultState = vaultState,
                                isBusy = uiState.isBusy,
                                errorMessage = uiState.authError,
                                onCreateVault = viewModel::createVault,
                                onUnlock = viewModel::unlockVault,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onClearError = viewModel::clearAuthError
                            )
                        }
                        VaultState.Unlocked -> {
                            val openCase = remember(snapshot.cases, uiState.openCaseId) {
                                uiState.openCaseId?.let { id ->
                                    snapshot.cases.firstOrNull { it.id == id }
                                }
                            }
                            if (openCase != null) {
                                CaseReviewScreen(
                                    caseRecord = openCase,
                                    uiState = uiState,
                                    preferences = preferences,
                                    snapshot = snapshot,
                                    viewModel = viewModel,
                                    onExportMarkdown = { kind, omit ->
                                        val visits = snapshot.visits.filter { it.caseId == openCase.id }
                                        val charts = snapshot.charts.filter { it.caseId == openCase.id }
                                        val jyotish = snapshot.jyotishNotes[openCase.id]
                                        val treatments = snapshot.treatments.filter { it.caseId == openCase.id }
                                        val md = ExportFormatter.formatMarkdown(
                                            kind, openCase, visits, charts, jyotish, treatments, omit
                                        )
                                        pendingExportMarkdown = md
                                        val safeCode = openCase.caseCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        markdownExportLauncher.launch("${safeCode}_export_${kind.code}_${LocalDate.now()}.md")
                                    },
                                    onPrintExport = { kind, omit ->
                                        val visits = snapshot.visits.filter { it.caseId == openCase.id }
                                        val charts = snapshot.charts.filter { it.caseId == openCase.id }
                                        val jyotish = snapshot.jyotishNotes[openCase.id]
                                        val treatments = snapshot.treatments.filter { it.caseId == openCase.id }
                                        val html = ExportFormatter.formatHtml(
                                            kind, openCase, visits, charts, jyotish, treatments, omit
                                        )
                                        PrintHelper.printHtml(this, "CaseDesk_${openCase.caseCode}_${kind.code}", html)
                                    },
                                    onPrintFinalisedTreatment = { treatment, omit ->
                                        runCatching {
                                            val html = ExportFormatter.formatFinalisedTreatmentPrintHtml(
                                                openCase, treatment, omit
                                            )
                                            PrintHelper.printHtml(
                                                this,
                                                "Treatment_${openCase.caseCode}_v${treatment.versionNumber}",
                                                html
                                            )
                                        }.onFailure { e ->
                                            viewModel.showMessage(e.message ?: "Could not print treatment.")
                                        }
                                    },
                                    snackbarHost = { SnackbarHost(snackbarHostState) }
                                )
                            } else {
                                DashboardScreen(
                                    uiState = uiState,
                                    preferences = preferences,
                                    snapshot = snapshot,
                                    viewModel = viewModel,
                                    onRequestBackupExport = { pass ->
                                        pendingBackupPassphrase = pass
                                        backupExportLauncher.launch("private_case_desk_backup_${LocalDate.now()}.pcdb.json")
                                    },
                                    onRequestBackupImport = {
                                        backupImportLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                                    },
                                    snackbarHost = { SnackbarHost(snackbarHostState) }
                                )
                            }
                        }
                    }

                    // Prompt for passphrase after selecting a backup file to preview before restoring
                    importedBackupRawJson?.let { raw ->
                        var pass by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { importedBackupRawJson = null },
                            title = { Text("Enter Backup Passphrase") },
                            text = {
                                Column {
                                    Text("Enter the passphrase used when this encrypted backup was created.")
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = pass,
                                        onValueChange = { pass = it },
                                        label = { Text("Backup passphrase") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        importedBackupRawJson = null
                                        viewModel.previewBackup(raw, pass)
                                    },
                                    enabled = pass.isNotEmpty()
                                ) { Text("Inspect Backup") }
                            },
                            dismissButton = {
                                TextButton(onClick = { importedBackupRawJson = null }) { Text("Cancel") }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppResumed()
    }
}
