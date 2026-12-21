package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CaseDeskRepository
import com.example.data.DecryptedVaultSnapshot
import com.example.data.DemoDataSeeder
import com.example.data.RestoreSummary
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.DatedObservation
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.ReferenceEntry
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.UpaayEntry
import com.example.i18n.AppLanguage
import com.example.security.AppPreferences
import com.example.security.ReadinessChecklist
import com.example.security.VaultSessionManager
import com.example.security.VaultState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class DashboardTab(val en: String, val hi: String) {
    CASES("Cases", "केस"),
    FOLLOW_UPS("Follow-ups", "फॉलो-अप"),
    REFERENCE("Reference", "संदर्भ"),
    SETTINGS("Settings", "सेटिंग्स")
}

enum class CaseTab(val en: String, val hi: String) {
    SUMMARY("Case Summary", "केस सारांश"),
    CLINICAL("Clinical History", "नैदानिक इतिहास"),
    KUNDLI("Kundli & Dasha", "कुंडली एवं दशा"),
    JYOTISH("Jyotish Notes & Life Sketch", "ज्योतिष एवं जीवन रूपरेखा"),
    REFERENCE("Homeopathy & Kundli", "होम्योपैथी एवं कुंडली"),
    TREATMENT("Practitioner’s Treatment Record", "उपचार अभिलेख"),
    TIMELINE("Follow-up Timeline", "फॉलो-अप क्रम")
}

enum class HomeopathySubTab(val en: String, val hi: String) {
    OUTLOOK("Today's Outlook", "आज का अनुमान"),
    REMEDIES("Kundli Medicines", "कुंडली दवाएँ"),
    TIMELINE("Age Timeline", "आयु क्रम"),
    UPAAY("Upaay Guide", "उपाय"),
    LIBRARY("Full Library", "पुस्तकालय")
}

enum class MobileReviewMode(val en: String, val hi: String) {
    SPLIT("Both Panels", "दोनों पैनल"),
    CLINICAL("Clinical", "नैदानिक"),
    KUNDLI("Kundli", "कुंडली")
}

data class DeskUiState(
    val dashboardTab: DashboardTab = DashboardTab.CASES,
    val openCaseId: String? = null,
    val activeCaseTab: CaseTab = CaseTab.SUMMARY,
    val homeopathySubTab: HomeopathySubTab = HomeopathySubTab.OUTLOOK,
    val selectedChartVersionId: String? = null,
    val mobileReviewMode: MobileReviewMode = MobileReviewMode.SPLIT,
    val caseSearchQuery: String = "",
    val showNewCaseDialog: Boolean = false,
    val showReferenceSheet: Boolean = false,
    val showExportDialog: Boolean = false,
    val referenceSheetSessionKey: Int = 0, // increments to guarantee fresh blank search each open
    val isBusy: Boolean = false,
    val authError: String? = null,
    val snackbarMessage: String? = null,
    val pendingRestorePreview: Pair<String, RestoreSummary>? = null
)

class MainViewModel(
    private val vault: VaultSessionManager,
    private val repository: CaseDeskRepository
) : ViewModel() {
    val vaultState: StateFlow<VaultState> = vault.vaultState
    val preferences: StateFlow<AppPreferences> = vault.preferences
    val snapshot: StateFlow<DecryptedVaultSnapshot> = repository.snapshot

    private val _uiState = MutableStateFlow(DeskUiState())
    val uiState: StateFlow<DeskUiState> = _uiState.asStateFlow()

    private var lastBackgroundMillis: Long = 0L

    fun onAppBackgrounded() {
        lastBackgroundMillis = System.currentTimeMillis()
    }

    fun onAppResumed() {
        val bg = lastBackgroundMillis
        lastBackgroundMillis = 0L
        if (bg > 0L && vault.isUnlocked()) {
            val timeoutMs = preferences.value.autoLockMinutes * 60_000L
            if (System.currentTimeMillis() - bg >= timeoutMs) {
                lockVault()
            }
        }
    }

    fun clearAuthError() = _uiState.update { it.copy(authError = null) }
    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
    fun showMessage(msg: String) = _uiState.update { it.copy(snackbarMessage = msg) }

    fun createVault(passphrase: String, confirm: String, practitionerLabel: String) {
        if (passphrase != confirm) {
            _uiState.update { it.copy(authError = "Passphrases do not match.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null) }
            runCatching {
                withContext(Dispatchers.Default) {
                    vault.createVault(passphrase, practitionerLabel)
                }
                DemoDataSeeder.seedIfEmpty(repository)
                repository.reloadIfUnlocked()
            }.onFailure { e ->
                _uiState.update { it.copy(authError = e.message ?: "Could not create vault.") }
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun unlockVault(passphrase: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null) }
            runCatching {
                withContext(Dispatchers.Default) {
                    vault.unlock(passphrase)
                }
                repository.reloadIfUnlocked()
            }.onFailure { e ->
                _uiState.update { it.copy(authError = e.message ?: "Incorrect passphrase.") }
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun lockVault() {
        vault.lock()
        repository.clearInMemorySnapshot()
        _uiState.value = DeskUiState()
    }

    fun changePassphrase(current: String, next: String, confirm: String, onSuccess: () -> Unit) {
        if (next != confirm) {
            showMessage("New passphrases do not match.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runCatching {
                withContext(Dispatchers.Default) {
                    vault.changePassphrase(current, next)
                }
            }.onSuccess {
                showMessage("Vault passphrase updated.")
                onSuccess()
            }.onFailure { e ->
                showMessage(e.message ?: "Could not update passphrase.")
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    // Navigation & UI toggles
    fun selectDashboardTab(tab: DashboardTab) = _uiState.update { it.copy(dashboardTab = tab) }
    fun updateCaseSearch(query: String) = _uiState.update { it.copy(caseSearchQuery = query) }
    fun setShowNewCaseDialog(show: Boolean) = _uiState.update { it.copy(showNewCaseDialog = show) }

    fun openCase(caseId: String, initialTab: CaseTab = CaseTab.SUMMARY) {
        val latestChartId = snapshot.value.charts
            .filter { it.caseId == caseId }
            .maxByOrNull { it.versionNumber }?.id
        _uiState.update {
            it.copy(
                openCaseId = caseId,
                activeCaseTab = initialTab,
                homeopathySubTab = HomeopathySubTab.OUTLOOK,
                selectedChartVersionId = latestChartId,
                showReferenceSheet = false,
                showExportDialog = false
            )
        }
    }

    fun closeCase() = _uiState.update {
        it.copy(
            openCaseId = null,
            selectedChartVersionId = null,
            showReferenceSheet = false,
            showExportDialog = false
        )
    }

    fun selectCaseTab(tab: CaseTab) = _uiState.update { it.copy(activeCaseTab = tab) }
    fun selectHomeopathySubTab(tab: HomeopathySubTab) = _uiState.update { it.copy(homeopathySubTab = tab) }
    fun openTodayOutlook() = _uiState.update {
        it.copy(activeCaseTab = CaseTab.REFERENCE, homeopathySubTab = HomeopathySubTab.OUTLOOK)
    }
    fun openSuggestedUpaay() = _uiState.update {
        it.copy(activeCaseTab = CaseTab.REFERENCE, homeopathySubTab = HomeopathySubTab.UPAAY)
    }
    fun selectChartVersion(chartId: String) = _uiState.update { it.copy(selectedChartVersionId = chartId) }
    fun setMobileReviewMode(mode: MobileReviewMode) = _uiState.update { it.copy(mobileReviewMode = mode) }

    fun openReferenceSheet() = _uiState.update {
        it.copy(showReferenceSheet = true, referenceSheetSessionKey = it.referenceSheetSessionKey + 1)
    }

    fun closeReferenceSheet() = _uiState.update { it.copy(showReferenceSheet = false) }
    fun setShowExportDialog(show: Boolean) = _uiState.update { it.copy(showExportDialog = show) }

    // Preferences
    fun toggleLanguage() {
        val next = if (preferences.value.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        vault.updateLanguage(next)
    }

    fun setLanguage(lang: AppLanguage) = vault.updateLanguage(lang)
    fun updatePractitionerLabel(label: String) {
        vault.updatePractitionerLabel(label)
        showMessage("Practitioner label saved.")
    }

    fun updateDefaultCalcSettings(settings: CalculationSettings) {
        vault.updateDefaultCalculationSettings(settings)
        showMessage("Default calculation settings saved.")
    }

    fun updateAutoLockMinutes(min: Int) = vault.updateAutoLockMinutes(min)
    fun updateBlockScreenshots(enabled: Boolean) = vault.updateBlockScreenshots(enabled)
    fun updateDarkTheme(override: Boolean?) = vault.updateDarkTheme(override)
    fun updateReadiness(checklist: ReadinessChecklist) = vault.updateReadiness(checklist)

    // Case actions
    fun createCase(caseCode: String, patientName: String) {
        runGuarded("Case created.") {
            val created = repository.createCase(caseCode, patientName)
            _uiState.update { it.copy(showNewCaseDialog = false) }
            openCase(created.id)
        }
    }

    fun updateCaseMeta(caseId: String, caseCode: String, patientName: String) {
        runGuarded("Case details updated.") {
            repository.updateCaseMeta(caseId, caseCode, patientName)
        }
    }

    fun deleteCase(caseId: String) {
        runGuarded("Case deleted.") {
            repository.deleteCase(caseId)
            if (_uiState.value.openCaseId == caseId) closeCase()
        }
    }

    // Clinical visits
    fun addVisit(visit: ClinicalVisit, onSaved: (ClinicalVisit) -> Unit = {}) {
        runGuarded("Follow-up visit saved.") {
            val saved = repository.addClinicalVisit(visit)
            onSaved(saved)
        }
    }

    fun updateVisit(visit: ClinicalVisit) {
        runGuarded("Visit record updated.") {
            repository.updateClinicalVisit(visit)
        }
    }

    // Kundli chart calculation (append-only version)
    fun calculateAndSaveChart(
        caseId: String,
        birthDetails: BirthDetails,
        settings: CalculationSettings,
        linkedVisitId: String?,
        versionNote: String
    ) {
        runGuarded("New chart version calculated and saved.") {
            val version = withContext(Dispatchers.Default) {
                repository.calculateAndSaveNewChartVersion(caseId, birthDetails, settings, linkedVisitId, versionNote)
            }
            _uiState.update { it.copy(selectedChartVersionId = version.id) }
        }
    }

    // Jyotish notes & upaay
    fun saveJyotishNotes(record: JyotishNotesRecord) {
        runGuarded("Jyotish notes saved.") {
            repository.saveJyotishNotes(record)
        }
    }

    fun copyFactToJyotish(caseId: String, chartVersion: Int, category: String, factText: String) {
        runGuarded("Calculated fact copied to Jyotish notes.") {
            repository.appendChartFactRef(caseId, chartVersion, category, factText)
        }
    }

    fun removeChartFactRef(caseId: String, refId: String) {
        runGuarded("Chart reference removed.") {
            repository.removeChartFactRef(caseId, refId)
        }
    }

    fun addDatedObservation(caseId: String, obs: DatedObservation) {
        runGuarded("Dated observation saved.") {
            repository.addDatedObservation(caseId, obs)
        }
    }

    fun removeDatedObservation(caseId: String, obsId: String) {
        runGuarded("Observation removed.") {
            repository.removeDatedObservation(caseId, obsId)
        }
    }

    fun addUpaay(caseId: String, entry: UpaayEntry) {
        runGuarded("Traditional practice note saved.") {
            repository.addUpaayEntry(caseId, entry)
        }
    }

    fun removeUpaay(caseId: String, entryId: String) {
        runGuarded("Traditional practice note removed.") {
            repository.removeUpaayEntry(caseId, entryId)
        }
    }

    // Reference library (strictly decoupled)
    fun searchReferences(query: String): List<ReferenceEntry> =
        repository.searchReferences(snapshot.value.references, query)

    fun saveReference(entry: ReferenceEntry) {
        runGuarded("Reference entry saved.") {
            repository.saveReferenceEntry(entry)
        }
    }

    fun deleteReference(referenceId: String) {
        runGuarded("Reference entry deleted.") {
            repository.deleteReferenceEntry(referenceId)
        }
    }

    fun toggleBookmark(caseId: String, referenceId: String) {
        runGuarded(null) {
            repository.toggleBookmark(caseId, referenceId)
        }
    }

    // Practitioner-authored treatments
    fun saveTreatmentDraft(draft: TreatmentRecord, onSaved: (TreatmentRecord) -> Unit = {}) {
        runGuarded("Treatment draft saved.") {
            val saved = repository.saveTreatmentDraft(draft)
            onSaved(saved)
        }
    }

    fun deleteTreatmentDraft(id: String) {
        runGuarded("Draft deleted.") {
            repository.deleteTreatmentDraft(id)
        }
    }

    fun finaliseTreatment(id: String) {
        runGuarded("Practitioner entry finalised.") {
            repository.finaliseTreatment(id, preferences.value.effectiveFinaliserName)
        }
    }

    fun amendTreatment(
        previousId: String,
        updated: TreatmentRecord,
        reason: String,
        finaliseImmediately: Boolean
    ) {
        runGuarded(if (finaliseImmediately) "Amended version finalised; prior version preserved." else "Amended draft saved; prior version preserved.") {
            repository.amendTreatment(
                previousId = previousId,
                updatedFields = updated,
                amendmentReason = reason,
                finaliseImmediately = finaliseImmediately,
                finalisedBy = preferences.value.effectiveFinaliserName
            )
        }
    }

    fun discontinueTreatment(id: String, reason: String) {
        runGuarded("Treatment entry marked Discontinued.") {
            repository.discontinueTreatment(id, reason)
        }
    }

    // Backup & Restore
    suspend fun buildEncryptedBackupJson(passphrase: String): Result<String> = runCatching {
        withContext(Dispatchers.Default) {
            repository.exportEncryptedBackupJson(passphrase)
        }
    }

    fun previewBackup(backupJson: String, passphrase: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runCatching {
                withContext(Dispatchers.Default) {
                    repository.inspectEncryptedBackup(backupJson, passphrase)
                }
            }.onSuccess { summary ->
                _uiState.update { it.copy(pendingRestorePreview = backupJson to summary) }
            }.onFailure { e ->
                showMessage(e.message ?: "Could not open backup.")
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun cancelRestorePreview() = _uiState.update { it.copy(pendingRestorePreview = null) }

    fun confirmRestore(backupJson: String, passphrase: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runCatching {
                withContext(Dispatchers.Default) {
                    repository.restoreFromEncryptedBackup(backupJson, passphrase)
                }
            }.onSuccess { summary ->
                _uiState.update {
                    it.copy(
                        pendingRestorePreview = null,
                        openCaseId = null,
                        snackbarMessage = "Restored ${summary.caseCount} case(s), ${summary.visitCount} visit(s), ${summary.chartCount} chart(s), ${summary.treatmentCount} treatment(s)."
                    )
                }
            }.onFailure { e ->
                showMessage(e.message ?: "Restore failed.")
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    private fun runGuarded(successMessage: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runCatching { block() }
                .onSuccess { if (successMessage != null) showMessage(successMessage) }
                .onFailure { e -> showMessage(e.message ?: "Operation failed.") }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    companion object {
        fun factory(vault: VaultSessionManager, repository: CaseDeskRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(vault, repository) as T
            }
    }
}
