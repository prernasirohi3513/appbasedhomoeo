package com.example.data

import androidx.room.withTransaction
import com.example.astrology.VedicAstrologyEngine
import com.example.data.local.CaseDeskDatabase
import com.example.data.local.EncryptedBookmarkEntity
import com.example.data.local.EncryptedCaseEntity
import com.example.data.local.EncryptedChartEntity
import com.example.data.local.EncryptedJyotishEntity
import com.example.data.local.EncryptedReferenceEntity
import com.example.data.local.EncryptedTreatmentEntity
import com.example.data.local.EncryptedVisitEntity
import com.example.domain.model.BackupPayload
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.CaseRecord
import com.example.domain.model.CaseReferenceBookmark
import com.example.domain.model.ChartFactRef
import com.example.domain.model.ChartVersion
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.DatedObservation
import com.example.domain.model.JyotishNotesRecord
import com.example.domain.model.ReferenceEntry
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.TreatmentStatus
import com.example.domain.model.UpaayEntry
import com.example.security.EncryptedBackupEnvelope
import com.example.security.VaultCrypto
import com.example.security.VaultLockedException
import com.example.security.VaultSessionManager
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

data class DecryptedVaultSnapshot(
    val cases: List<CaseRecord> = emptyList(),
    val visits: List<ClinicalVisit> = emptyList(),
    val charts: List<ChartVersion> = emptyList(),
    val jyotishNotes: Map<String, JyotishNotesRecord> = emptyMap(),
    val treatments: List<TreatmentRecord> = emptyList(),
    val references: List<ReferenceEntry> = emptyList(),
    val bookmarks: List<CaseReferenceBookmark> = emptyList()
)

data class RestoreSummary(
    val caseCount: Int,
    val visitCount: Int,
    val chartCount: Int,
    val treatmentCount: Int,
    val referenceCount: Int,
    val exportedAtUtc: String
)

/**
 * Single source of truth enforcing:
 * 1. Data-layer access control: every read/write requires the unlocked in-memory DEK.
 * 2. AES-256-GCM field/payload encryption with per-row AAD (`table:id`).
 * 3. Strict domain separation:
 *    - Clinical edits never recalculate charts or modify treatments.
 *    - Chart versions are append-only (never silently overwrite an older chart).
 *    - Reference bookmarks never alter clinical visits or treatment records.
 *    - Finalised treatments are immutable; amendments preserve prior versions verbatim.
 */
class CaseDeskRepository(
    private val db: CaseDeskDatabase,
    private val vault: VaultSessionManager,
    moshiInstance: Moshi? = null
) {
    private val dao = db.dao()
    private val moshi: Moshi = moshiInstance ?: Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val caseAdapter = moshi.adapter(CaseRecord::class.java)
    private val visitAdapter = moshi.adapter(ClinicalVisit::class.java)
    private val chartAdapter = moshi.adapter(ChartVersion::class.java)
    private val jyotishAdapter = moshi.adapter(JyotishNotesRecord::class.java)
    private val treatmentAdapter = moshi.adapter(TreatmentRecord::class.java)
    private val referenceAdapter = moshi.adapter(ReferenceEntry::class.java)
    private val bookmarkAdapter = moshi.adapter(CaseReferenceBookmark::class.java)
    private val backupAdapter = moshi.adapter(BackupPayload::class.java)
    private val envelopeAdapter = moshi.adapter(EncryptedBackupEnvelope::class.java)

    private val _snapshot = MutableStateFlow(DecryptedVaultSnapshot())
    val snapshot: StateFlow<DecryptedVaultSnapshot> = _snapshot.asStateFlow()

    fun clearInMemorySnapshot() {
        _snapshot.value = DecryptedVaultSnapshot()
    }

    suspend fun reloadIfUnlocked(): DecryptedVaultSnapshot = withContext(Dispatchers.IO) {
        if (!vault.isUnlocked()) {
            _snapshot.value = DecryptedVaultSnapshot()
            throw VaultLockedException()
        }
        val loaded = vault.withDek { dek ->
            val cases = dao.getAllCases().map { decrypt(it.encryptedPayload, dek, "cases:${it.id}", caseAdapter) }
            val visits = dao.getAllVisits().map { decrypt(it.encryptedPayload, dek, "visits:${it.id}", visitAdapter) }
            val charts = dao.getAllCharts().map { decrypt(it.encryptedPayload, dek, "charts:${it.id}", chartAdapter) }
            val jyotish = dao.getAllJyotishNotes()
                .map { decrypt(it.encryptedPayload, dek, "jyotish:${it.caseId}", jyotishAdapter) }
                .associateBy { it.caseId }
            val treatments = dao.getAllTreatments().map { decrypt(it.encryptedPayload, dek, "treatments:${it.id}", treatmentAdapter) }
            val references = dao.getAllReferences().map { decrypt(it.encryptedPayload, dek, "references:${it.id}", referenceAdapter) }
            val bookmarks = dao.getAllBookmarks().map { decrypt(it.encryptedPayload, dek, "bookmarks:${it.id}", bookmarkAdapter) }
            DecryptedVaultSnapshot(cases, visits, charts, jyotish, treatments, references, bookmarks)
        }
        _snapshot.value = loaded
        loaded
    }

    /** Direct read helper enforcing vault lock at the data layer. */
    suspend fun getAllCases(): List<CaseRecord> = reloadIfUnlocked().cases

    suspend fun createCase(caseCode: String, patientName: String, isDemo: Boolean = false): CaseRecord =
        withContext(Dispatchers.IO) {
            val trimmedCode = caseCode.trim()
            require(trimmedCode.isNotEmpty()) { "Case ID is required." }
            val current = reloadIfUnlocked()
            require(current.cases.none { it.caseCode.equals(trimmedCode, ignoreCase = true) }) {
                "Case ID '$trimmedCode' already exists."
            }
            val now = System.currentTimeMillis()
            val record = CaseRecord(
                id = UUID.randomUUID().toString(),
                caseCode = trimmedCode,
                patientName = patientName.trim(),
                createdAtMillis = now,
                updatedAtMillis = now,
                isDemo = isDemo
            )
            vault.withDek { dek ->
                dao.upsertCase(
                    EncryptedCaseEntity(
                        id = record.id,
                        updatedAtMillis = now,
                        isDemo = isDemo,
                        encryptedPayload = encrypt(record, dek, "cases:${record.id}", caseAdapter)
                    )
                )
            }
            reloadIfUnlocked()
            record
        }

    suspend fun updateCaseMeta(caseId: String, caseCode: String, patientName: String) =
        withContext(Dispatchers.IO) {
            val trimmedCode = caseCode.trim()
            require(trimmedCode.isNotEmpty()) { "Case ID is required." }
            val snap = reloadIfUnlocked()
            val existing = snap.cases.firstOrNull { it.id == caseId }
                ?: throw IllegalArgumentException("Case not found.")
            require(snap.cases.none { it.id != caseId && it.caseCode.equals(trimmedCode, ignoreCase = true) }) {
                "Case ID '$trimmedCode' already exists."
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                caseCode = trimmedCode,
                patientName = patientName.trim(),
                updatedAtMillis = now
            )
            vault.withDek { dek ->
                dao.upsertCase(
                    EncryptedCaseEntity(
                        id = updated.id,
                        updatedAtMillis = now,
                        isDemo = updated.isDemo,
                        encryptedPayload = encrypt(updated, dek, "cases:${updated.id}", caseAdapter)
                    )
                )
            }
            reloadIfUnlocked()
        }

    suspend fun deleteCase(caseId: String) = withContext(Dispatchers.IO) {
        vault.withDek { /* enforce unlocked */ }
        db.withTransaction {
            dao.deleteBookmarksForCase(caseId)
            dao.deleteTreatmentsForCase(caseId)
            dao.deleteJyotishNotesForCase(caseId)
            dao.deleteChartsForCase(caseId)
            dao.deleteVisitsForCase(caseId)
            dao.deleteCase(caseId)
        }
        reloadIfUnlocked()
    }

    // --- CLINICAL VISITS (Strictly isolated from charts, dasha, and treatments) ---

    suspend fun addClinicalVisit(visit: ClinicalVisit): ClinicalVisit = withContext(Dispatchers.IO) {
        val snap = reloadIfUnlocked()
        val existingCount = snap.visits.count { it.caseId == visit.caseId }
        val now = System.currentTimeMillis()
        val saved = visit.copy(
            id = if (visit.id.isBlank()) UUID.randomUUID().toString() else visit.id,
            visitNumber = existingCount + 1,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        vault.withDek { dek ->
            dao.upsertVisit(
                EncryptedVisitEntity(
                    id = saved.id,
                    caseId = saved.caseId,
                    visitNumber = saved.visitNumber,
                    createdAtMillis = saved.createdAtMillis,
                    encryptedPayload = encrypt(saved, dek, "visits:${saved.id}", visitAdapter)
                )
            )
        }
        touchCase(saved.caseId, now)
        reloadIfUnlocked()
        saved
    }

    suspend fun updateClinicalVisit(visit: ClinicalVisit): ClinicalVisit = withContext(Dispatchers.IO) {
        val snap = reloadIfUnlocked()
        val existing = snap.visits.firstOrNull { it.id == visit.id && it.caseId == visit.caseId }
            ?: throw IllegalArgumentException("Visit not found.")
        val now = System.currentTimeMillis()
        val updated = visit.copy(
            visitNumber = existing.visitNumber,
            createdAtMillis = existing.createdAtMillis,
            updatedAtMillis = now
        )
        vault.withDek { dek ->
            dao.upsertVisit(
                EncryptedVisitEntity(
                    id = updated.id,
                    caseId = updated.caseId,
                    visitNumber = updated.visitNumber,
                    createdAtMillis = updated.createdAtMillis,
                    encryptedPayload = encrypt(updated, dek, "visits:${updated.id}", visitAdapter)
                )
            )
        }
        touchCase(updated.caseId, now)
        reloadIfUnlocked()
        updated
    }

    // --- KUNDLI CHART VERSIONS (Append-only, strictly isolated from clinical/treatments/reference) ---

    suspend fun calculateAndSaveNewChartVersion(
        caseId: String,
        birthDetails: BirthDetails,
        settings: CalculationSettings,
        linkedVisitId: String? = null,
        versionNote: String = ""
    ): ChartVersion = withContext(Dispatchers.IO) {
        require(birthDetails.locationConfirmed) {
            "Confirm the selected birth location and time zone before saving a chart."
        }
        val snap = reloadIfUnlocked()
        require(snap.cases.any { it.id == caseId }) { "Case not found." }
        val nextVersion = (snap.charts.filter { it.caseId == caseId }.maxOfOrNull { it.versionNumber } ?: 0) + 1
        val computed = VedicAstrologyEngine.calculate(birthDetails, settings)
        val now = System.currentTimeMillis()
        val version = ChartVersion(
            id = UUID.randomUUID().toString(),
            caseId = caseId,
            versionNumber = nextVersion,
            linkedVisitId = linkedVisitId,
            versionNote = versionNote.trim(),
            birthDetails = birthDetails,
            settings = settings,
            computed = computed,
            createdAtMillis = now
        )
        vault.withDek { dek ->
            dao.insertChart(
                EncryptedChartEntity(
                    id = version.id,
                    caseId = version.caseId,
                    versionNumber = version.versionNumber,
                    createdAtMillis = now,
                    encryptedPayload = encrypt(version, dek, "charts:${version.id}", chartAdapter)
                )
            )
        }
        touchCase(caseId, now)
        reloadIfUnlocked()
        version
    }

    // --- JYOTISH NOTES, LIFE SKETCH & UPAAY (Separate from clinical record) ---

    suspend fun saveJyotishNotes(record: JyotishNotesRecord) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = record.copy(updatedAtMillis = now)
        vault.withDek { dek ->
            dao.upsertJyotishNotes(
                EncryptedJyotishEntity(
                    caseId = updated.caseId,
                    updatedAtMillis = now,
                    encryptedPayload = encrypt(updated, dek, "jyotish:${updated.caseId}", jyotishAdapter)
                )
            )
        }
        touchCase(updated.caseId, now)
        reloadIfUnlocked()
    }

    suspend fun appendChartFactRef(caseId: String, chartVersionNumber: Int, category: String, factText: String) {
        val snap = reloadIfUnlocked()
        val existing = snap.jyotishNotes[caseId] ?: JyotishNotesRecord(caseId = caseId)
        val ref = ChartFactRef(
            id = UUID.randomUUID().toString(),
            chartVersionNumber = chartVersionNumber,
            category = category,
            factText = factText,
            copiedAtMillis = System.currentTimeMillis()
        )
        saveJyotishNotes(existing.copy(chartFactRefs = existing.chartFactRefs + ref))
    }

    suspend fun removeChartFactRef(caseId: String, refId: String) {
        val snap = reloadIfUnlocked()
        val existing = snap.jyotishNotes[caseId] ?: return
        saveJyotishNotes(existing.copy(chartFactRefs = existing.chartFactRefs.filterNot { it.id == refId }))
    }

    suspend fun addDatedObservation(caseId: String, observation: DatedObservation) {
        val snap = reloadIfUnlocked()
        val existing = snap.jyotishNotes[caseId] ?: JyotishNotesRecord(caseId = caseId)
        saveJyotishNotes(existing.copy(datedObservations = listOf(observation) + existing.datedObservations))
    }

    suspend fun removeDatedObservation(caseId: String, obsId: String) {
        val snap = reloadIfUnlocked()
        val existing = snap.jyotishNotes[caseId] ?: return
        saveJyotishNotes(existing.copy(datedObservations = existing.datedObservations.filterNot { it.id == obsId }))
    }

    suspend fun addUpaayEntry(caseId: String, entry: UpaayEntry) {
        val snap = reloadIfUnlocked()
        val existing = snap.jyotishNotes[caseId] ?: JyotishNotesRecord(caseId = caseId)
        saveJyotishNotes(existing.copy(upaayEntries = listOf(entry) + existing.upaayEntries))
    }

    suspend fun removeUpaayEntry(caseId: String, entryId: String) {
        val snap = reloadIfUnlocked()
        val existing = snap.jyotishNotes[caseId] ?: return
        saveJyotishNotes(existing.copy(upaayEntries = existing.upaayEntries.filterNot { it.id == entryId }))
    }

    // --- HOMEOPATHY REFERENCE LIBRARY (Strictly decoupled from clinical & treatment records) ---

    suspend fun saveReferenceEntry(entry: ReferenceEntry) = withContext(Dispatchers.IO) {
        require(entry.remedyName.isNotBlank() || entry.textTitle.isNotBlank()) {
            "Enter a remedy name or text title."
        }
        val now = System.currentTimeMillis()
        val saved = entry.copy(
            id = if (entry.id.isBlank()) UUID.randomUUID().toString() else entry.id,
            createdAtMillis = if (entry.createdAtMillis == 0L) now else entry.createdAtMillis,
            updatedAtMillis = now
        )
        vault.withDek { dek ->
            dao.upsertReference(
                EncryptedReferenceEntity(
                    id = saved.id,
                    updatedAtMillis = now,
                    encryptedPayload = encrypt(saved, dek, "references:${saved.id}", referenceAdapter)
                )
            )
        }
        reloadIfUnlocked()
    }

    suspend fun deleteReferenceEntry(referenceId: String) = withContext(Dispatchers.IO) {
        vault.withDek { /* enforce unlocked */ }
        dao.deleteReference(referenceId)
        reloadIfUnlocked()
    }

    /**
     * Intentionally manual search across the reference library only.
     * Never accepts clinical notes or chart data, never ranks by symptoms.
     */
    fun searchReferences(references: List<ReferenceEntry>, query: String): List<ReferenceEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return references.sortedBy { it.remedyName.lowercase().ifEmpty { it.textTitle.lowercase() } }
        return references.filter {
            it.remedyName.lowercase().contains(q) ||
                it.synonyms.lowercase().contains(q) ||
                it.textTitle.lowercase().contains(q) ||
                it.chapterOrPage.lowercase().contains(q)
        }.sortedBy { it.remedyName.lowercase().ifEmpty { it.textTitle.lowercase() } }
    }

    suspend fun toggleBookmark(caseId: String, referenceId: String) = withContext(Dispatchers.IO) {
        val snap = reloadIfUnlocked()
        val existing = snap.bookmarks.firstOrNull { it.caseId == caseId && it.referenceId == referenceId }
        if (existing != null) {
            vault.withDek { /* enforce unlocked */ }
            dao.deleteBookmark(caseId, referenceId)
        } else {
            val now = System.currentTimeMillis()
            val bm = CaseReferenceBookmark(
                id = UUID.randomUUID().toString(),
                caseId = caseId,
                referenceId = referenceId,
                createdAtMillis = now
            )
            vault.withDek { dek ->
                dao.upsertBookmark(
                    EncryptedBookmarkEntity(
                        id = bm.id,
                        caseId = bm.caseId,
                        referenceId = bm.referenceId,
                        createdAtMillis = now,
                        encryptedPayload = encrypt(bm, dek, "bookmarks:${bm.id}", bookmarkAdapter)
                    )
                )
            }
        }
        reloadIfUnlocked()
    }

    // --- PRACTITIONER-AUTHORED TREATMENT RECORDS (Manual-only, immutable once finalised) ---

    suspend fun saveTreatmentDraft(draft: TreatmentRecord): TreatmentRecord = withContext(Dispatchers.IO) {
        val snap = reloadIfUnlocked()
        val existing = snap.treatments.firstOrNull { it.id == draft.id }
        if (existing != null && existing.status != TreatmentStatus.DRAFT) {
            throw IllegalStateException("Finalised, amended, or discontinued entries cannot be edited directly. Use Amend instead.")
        }
        val now = System.currentTimeMillis()
        val id = existing?.id ?: UUID.randomUUID().toString()
        val saved = draft.copy(
            id = id,
            seriesId = existing?.seriesId ?: draft.seriesId.ifBlank { id },
            versionNumber = existing?.versionNumber ?: 1,
            status = TreatmentStatus.DRAFT,
            finalisedBy = null,
            finalisedAtMillis = null,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        vault.withDek { dek ->
            dao.upsertTreatment(
                EncryptedTreatmentEntity(
                    id = saved.id,
                    caseId = saved.caseId,
                    seriesId = saved.seriesId,
                    versionNumber = saved.versionNumber,
                    createdAtMillis = saved.createdAtMillis,
                    encryptedPayload = encrypt(saved, dek, "treatments:${saved.id}", treatmentAdapter)
                )
            )
        }
        touchCase(saved.caseId, now)
        reloadIfUnlocked()
        saved
    }

    suspend fun deleteTreatmentDraft(treatmentId: String) = withContext(Dispatchers.IO) {
        val snap = reloadIfUnlocked()
        val existing = snap.treatments.firstOrNull { it.id == treatmentId } ?: return@withContext
        require(existing.status == TreatmentStatus.DRAFT) {
            "Only Draft entries can be deleted."
        }
        vault.withDek { /* enforce unlocked */ }
        dao.deleteTreatment(treatmentId)
        reloadIfUnlocked()
    }

    suspend fun finaliseTreatment(treatmentId: String, finalisedBy: String): TreatmentRecord =
        withContext(Dispatchers.IO) {
            val snap = reloadIfUnlocked()
            val existing = snap.treatments.firstOrNull { it.id == treatmentId }
                ?: throw IllegalArgumentException("Treatment entry not found.")
            require(existing.status == TreatmentStatus.DRAFT) { "Entry is already ${existing.status.en}." }
            require(existing.remedyOrProductName.isNotBlank()) { "Enter a remedy or product name before finalising." }
            val now = System.currentTimeMillis()
            val finalised = existing.copy(
                status = TreatmentStatus.FINALISED,
                finalisedBy = finalisedBy.trim().ifEmpty { "Authorised Practitioner" },
                finalisedAtMillis = now,
                statusChangedAtMillis = now,
                updatedAtMillis = now
            )
            vault.withDek { dek ->
                dao.upsertTreatment(
                    EncryptedTreatmentEntity(
                        id = finalised.id,
                        caseId = finalised.caseId,
                        seriesId = finalised.seriesId,
                        versionNumber = finalised.versionNumber,
                        createdAtMillis = finalised.createdAtMillis,
                        encryptedPayload = encrypt(finalised, dek, "treatments:${finalised.id}", treatmentAdapter)
                    )
                )
            }
            touchCase(finalised.caseId, now)
            reloadIfUnlocked()
            finalised
        }

    /**
     * Preserves the earlier finalised version verbatim (marking its status AMENDED) and creates
     * a new version (`versionNumber + 1`) linked via `previousVersionId` and `seriesId`.
     */
    suspend fun amendTreatment(
        previousId: String,
        updatedFields: TreatmentRecord,
        amendmentReason: String,
        finaliseImmediately: Boolean,
        finalisedBy: String
    ): TreatmentRecord = withContext(Dispatchers.IO) {
        require(amendmentReason.isNotBlank()) { "Enter a brief reason for amending this entry." }
        val snap = reloadIfUnlocked()
        val previous = snap.treatments.firstOrNull { it.id == previousId }
            ?: throw IllegalArgumentException("Original treatment entry not found.")
        require(previous.status == TreatmentStatus.FINALISED) {
            "Only a Finalised entry can be amended."
        }
        val now = System.currentTimeMillis()
        val archivedPrev = previous.copy(
            status = TreatmentStatus.AMENDED,
            statusChangedAtMillis = now,
            updatedAtMillis = now
        )
        val newId = UUID.randomUUID().toString()
        val newVersion = updatedFields.copy(
            id = newId,
            caseId = previous.caseId,
            seriesId = previous.seriesId,
            versionNumber = previous.versionNumber + 1,
            previousVersionId = previous.id,
            amendmentReason = amendmentReason.trim(),
            status = if (finaliseImmediately) TreatmentStatus.FINALISED else TreatmentStatus.DRAFT,
            finalisedBy = if (finaliseImmediately) finalisedBy.trim().ifEmpty { "Authorised Practitioner" } else null,
            finalisedAtMillis = if (finaliseImmediately) now else null,
            statusChangedAtMillis = now,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        if (finaliseImmediately) {
            require(newVersion.remedyOrProductName.isNotBlank()) {
                "Enter a remedy or product name before finalising."
            }
        }
        vault.withDek { dek ->
            db.withTransaction {
                dao.upsertTreatment(
                    EncryptedTreatmentEntity(
                        id = archivedPrev.id,
                        caseId = archivedPrev.caseId,
                        seriesId = archivedPrev.seriesId,
                        versionNumber = archivedPrev.versionNumber,
                        createdAtMillis = archivedPrev.createdAtMillis,
                        encryptedPayload = encrypt(archivedPrev, dek, "treatments:${archivedPrev.id}", treatmentAdapter)
                    )
                )
                dao.upsertTreatment(
                    EncryptedTreatmentEntity(
                        id = newVersion.id,
                        caseId = newVersion.caseId,
                        seriesId = newVersion.seriesId,
                        versionNumber = newVersion.versionNumber,
                        createdAtMillis = newVersion.createdAtMillis,
                        encryptedPayload = encrypt(newVersion, dek, "treatments:${newVersion.id}", treatmentAdapter)
                    )
                )
            }
        }
        touchCase(previous.caseId, now)
        reloadIfUnlocked()
        newVersion
    }

    suspend fun discontinueTreatment(treatmentId: String, reason: String) = withContext(Dispatchers.IO) {
        val snap = reloadIfUnlocked()
        val existing = snap.treatments.firstOrNull { it.id == treatmentId }
            ?: throw IllegalArgumentException("Treatment entry not found.")
        require(existing.status == TreatmentStatus.FINALISED) {
            "Only a Finalised entry can be discontinued."
        }
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = TreatmentStatus.DISCONTINUED,
            statusNote = reason.trim().ifEmpty { "Discontinued by practitioner" },
            statusChangedAtMillis = now,
            updatedAtMillis = now
        )
        vault.withDek { dek ->
            dao.upsertTreatment(
                EncryptedTreatmentEntity(
                    id = updated.id,
                    caseId = updated.caseId,
                    seriesId = updated.seriesId,
                    versionNumber = updated.versionNumber,
                    createdAtMillis = updated.createdAtMillis,
                    encryptedPayload = encrypt(updated, dek, "treatments:${updated.id}", treatmentAdapter)
                )
            )
        }
        touchCase(existing.caseId, now)
        reloadIfUnlocked()
    }

    // --- ENCRYPTED BACKUP & RESTORE ---

    suspend fun exportEncryptedBackupJson(backupPassphrase: String): String = withContext(Dispatchers.IO) {
        require(backupPassphrase.length >= VaultCrypto.MIN_PASSPHRASE_LENGTH) {
            "Backup passphrase must be at least ${VaultCrypto.MIN_PASSPHRASE_LENGTH} characters."
        }
        val snap = reloadIfUnlocked()
        val payload = BackupPayload(
            schemaVersion = 1,
            exportedAtUtc = Instant.now().toString(),
            cases = snap.cases,
            visits = snap.visits,
            charts = snap.charts,
            jyotishNotes = snap.jyotishNotes.values.toList(),
            treatments = snap.treatments,
            references = snap.references,
            bookmarks = snap.bookmarks
        )
        val json = backupAdapter.toJson(payload)
        val chars = backupPassphrase.toCharArray()
        try {
            val envelope = VaultCrypto.encryptBackup(json, chars)
            envelopeAdapter.toJson(envelope)
        } finally {
            VaultCrypto.zeroize(chars)
        }
    }

    suspend fun inspectEncryptedBackup(backupJson: String, backupPassphrase: String): RestoreSummary =
        withContext(Dispatchers.IO) {
            val payload = decryptBackupPayload(backupJson, backupPassphrase)
            RestoreSummary(
                caseCount = payload.cases.size,
                visitCount = payload.visits.size,
                chartCount = payload.charts.size,
                treatmentCount = payload.treatments.size,
                referenceCount = payload.references.size,
                exportedAtUtc = payload.exportedAtUtc
            )
        }

    suspend fun restoreFromEncryptedBackup(backupJson: String, backupPassphrase: String): RestoreSummary =
        withContext(Dispatchers.IO) {
            vault.withDek { /* enforce unlocked before overwrite */ }
            val payload = decryptBackupPayload(backupJson, backupPassphrase)
            vault.withDek { dek ->
                db.withTransaction {
                    dao.clearBookmarks()
                    dao.clearReferences()
                    dao.clearTreatments()
                    dao.clearJyotishNotes()
                    dao.clearCharts()
                    dao.clearVisits()
                    dao.clearCases()

                    dao.upsertCases(payload.cases.map {
                        EncryptedCaseEntity(it.id, it.updatedAtMillis, it.isDemo, encrypt(it, dek, "cases:${it.id}", caseAdapter))
                    })
                    dao.upsertVisits(payload.visits.map {
                        EncryptedVisitEntity(it.id, it.caseId, it.visitNumber, it.createdAtMillis, encrypt(it, dek, "visits:${it.id}", visitAdapter))
                    })
                    dao.upsertCharts(payload.charts.map {
                        EncryptedChartEntity(it.id, it.caseId, it.versionNumber, it.createdAtMillis, encrypt(it, dek, "charts:${it.id}", chartAdapter))
                    })
                    dao.upsertJyotishNotesList(payload.jyotishNotes.map {
                        EncryptedJyotishEntity(it.caseId, it.updatedAtMillis, encrypt(it, dek, "jyotish:${it.caseId}", jyotishAdapter))
                    })
                    dao.upsertTreatments(payload.treatments.map {
                        EncryptedTreatmentEntity(it.id, it.caseId, it.seriesId, it.versionNumber, it.createdAtMillis, encrypt(it, dek, "treatments:${it.id}", treatmentAdapter))
                    })
                    dao.upsertReferences(payload.references.map {
                        EncryptedReferenceEntity(it.id, it.updatedAtMillis, encrypt(it, dek, "references:${it.id}", referenceAdapter))
                    })
                    dao.upsertBookmarks(payload.bookmarks.map {
                        EncryptedBookmarkEntity(it.id, it.caseId, it.referenceId, it.createdAtMillis, encrypt(it, dek, "bookmarks:${it.id}", bookmarkAdapter))
                    })
                }
            }
            reloadIfUnlocked()
            RestoreSummary(
                caseCount = payload.cases.size,
                visitCount = payload.visits.size,
                chartCount = payload.charts.size,
                treatmentCount = payload.treatments.size,
                referenceCount = payload.references.size,
                exportedAtUtc = payload.exportedAtUtc
            )
        }

    private fun decryptBackupPayload(backupJson: String, backupPassphrase: String): BackupPayload {
        val envelope = envelopeAdapter.fromJson(backupJson)
            ?: throw IllegalArgumentException("Unrecognised backup file.")
        val chars = backupPassphrase.toCharArray()
        val plaintext = try {
            VaultCrypto.decryptBackup(envelope, chars)
        } finally {
            VaultCrypto.zeroize(chars)
        }
        val payload = backupAdapter.fromJson(plaintext)
            ?: throw IllegalArgumentException("Backup payload could not be parsed.")
        require(payload.schemaVersion == 1) { "Unsupported backup schema version: ${payload.schemaVersion}" }
        return payload
    }

    private suspend fun touchCase(caseId: String, now: Long) {
        val existing = _snapshot.value.cases.firstOrNull { it.id == caseId } ?: return
        val updated = existing.copy(updatedAtMillis = now)
        vault.withDek { dek ->
            dao.upsertCase(
                EncryptedCaseEntity(
                    id = updated.id,
                    updatedAtMillis = now,
                    isDemo = updated.isDemo,
                    encryptedPayload = encrypt(updated, dek, "cases:${updated.id}", caseAdapter)
                )
            )
        }
    }

    private fun <T> encrypt(value: T, dek: ByteArray, aad: String, adapter: JsonAdapter<T>): String {
        val json = adapter.toJson(value)
        return VaultCrypto.encryptString(json, dek, aad)
    }

    private fun <T> decrypt(encoded: String, dek: ByteArray, aad: String, adapter: JsonAdapter<T>): T {
        val json = VaultCrypto.decryptString(encoded, dek, aad)
        return adapter.fromJson(json) ?: throw IllegalStateException("Corrupted encrypted record ($aad).")
    }
}
