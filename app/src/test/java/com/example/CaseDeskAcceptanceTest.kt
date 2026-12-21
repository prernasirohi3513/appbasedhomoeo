package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CaseDeskRepository
import com.example.data.DemoDataSeeder
import com.example.data.local.CaseDeskDatabase
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.ClinicalVisit
import com.example.domain.model.Provenance
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.TreatmentRecord
import com.example.domain.model.TreatmentStatus
import com.example.export.ExportFormatter
import com.example.export.ExportKind
import com.example.security.InvalidPassphraseException
import com.example.security.VaultLockedException
import com.example.security.VaultSessionManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies all 7 acceptance criteria from Section 9 against real Room (in-memory),
 * real AES-256-GCM / PBKDF2 cryptography, real repository gating, and real ExportFormatter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CaseDeskAcceptanceTest {

    private lateinit var context: Context
    private lateinit var db: CaseDeskDatabase
    private lateinit var vault: VaultSessionManager
    private lateinit var repo: CaseDeskRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteSharedPreferences("case_desk_vault_prefs")
        db = Room.inMemoryDatabaseBuilder(context, CaseDeskDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        vault = VaultSessionManager(context)
        repo = CaseDeskRepository(db, vault)
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteSharedPreferences("case_desk_vault_prefs")
    }

    @Test
    fun acceptance_1_no_case_accessible_when_locked_and_no_plaintext_in_sqlite() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        val created = repo.createCase("TEST-001", "Aarav Sharma")
        repo.addClinicalVisit(
            ClinicalVisit(
                id = "",
                caseId = created.id,
                visitNumber = 1,
                visitDate = "2026-12-01",
                chiefConcern = "Confidential migraine history",
                createdAtMillis = 1L,
                updatedAtMillis = 1L
            )
        )

        // Inspect raw Room payload bytes to ensure zero plaintext leakage
        val rawCasePayload = db.dao().getAllCases().first().encryptedPayload
        val rawVisitPayload = db.dao().getAllVisits().first().encryptedPayload
        assertFalse(rawCasePayload.contains("Aarav"))
        assertFalse(rawCasePayload.contains("TEST-001"))
        assertFalse(rawVisitPayload.contains("Confidential migraine"))

        // Lock vault and verify data-layer access is refused and in-memory snapshot cleared
        vault.lock()
        repo.clearInMemorySnapshot()
        assertTrue(repo.snapshot.value.cases.isEmpty())
        try {
            repo.getAllCases()
            fail("Expected VaultLockedException when vault is locked")
        } catch (_: VaultLockedException) {
            // Expected
        }

        // Wrong passphrase cannot unlock
        try {
            vault.unlock("WrongPassphrase!")
            fail("Expected InvalidPassphraseException for wrong passphrase")
        } catch (_: InvalidPassphraseException) {
            // Expected
        }

        // Correct passphrase restores access
        vault.unlock("ClinicSecret#2026")
        assertEquals(1, repo.getAllCases().size)
    }

    @Test
    fun acceptance_2_changing_birth_details_creates_new_chart_without_altering_clinical_or_treatment() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        DemoDataSeeder.seedIfEmpty(repo)
        val before = repo.reloadIfUnlocked()
        val demo = before.cases.first()
        val visitsBefore = before.visits
        val treatmentsBefore = before.treatments
        val refsBefore = before.references
        val chartV1 = before.charts.first()

        // Change birth details (different time & date) and save v2
        val newBirth = BirthDetails(
            dateOfBirth = "1989-07-14",
            localTime = "18:15:00",
            timeAccuracy = TimeAccuracy.EXACT,
            locationName = "Jaipur, Rajasthan, India",
            latitude = 26.9124,
            longitude = 75.7873,
            timeZoneId = "Asia/Kolkata",
            locationConfirmed = true
        )
        val chartV2 = repo.calculateAndSaveNewChartVersion(demo.id, newBirth, CalculationSettings(), null, "Corrected time")

        val after = repo.reloadIfUnlocked()
        assertEquals(2, after.charts.size)
        assertEquals(1, chartV1.versionNumber)
        assertEquals(2, chartV2.versionNumber)
        assertNotEquals(chartV1.computed.lagna!!.rashiIndex, chartV2.computed.lagna!!.rashiIndex)
        // Clinical, treatment, and reference records remain identical
        assertEquals(visitsBefore, after.visits)
        assertEquals(treatmentsBefore, after.treatments)
        assertEquals(refsBefore, after.references)
    }

    @Test
    fun acceptance_3_changing_symptom_or_mental_note_never_recalculates_dasha_or_suggests_remedy() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        DemoDataSeeder.seedIfEmpty(repo)
        val before = repo.reloadIfUnlocked()
        val visit = before.visits.first()
        val chartsBefore = before.charts
        val treatmentsBefore = before.treatments

        repo.updateClinicalVisit(
            visit.copy(
                chiefConcern = "Updated severe insomnia and restlessness",
                mentalEmotionalPresentation = "Patient reports feeling anxious before travel",
                chiefConcernProvenance = Provenance.PATIENT_REPORTED
            )
        )

        val after = repo.reloadIfUnlocked()
        assertEquals(chartsBefore, after.charts)
        assertEquals(treatmentsBefore, after.treatments)
    }

    @Test
    fun acceptance_4_reference_bookmark_cannot_populate_prescription_or_clinical_field() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        DemoDataSeeder.seedIfEmpty(repo)
        val before = repo.reloadIfUnlocked()
        val demo = before.cases.first()
        val bookmarkedIds = before.bookmarks.filter { it.caseId == demo.id }.map { it.referenceId }.toSet()
        val ref = before.references.first { it.id !in bookmarkedIds }

        // Bookmark ON
        repo.toggleBookmark(demo.id, ref.id)
        val afterAdd = repo.reloadIfUnlocked()
        assertTrue(afterAdd.bookmarks.any { it.caseId == demo.id && it.referenceId == ref.id })
        assertEquals(before.visits, afterAdd.visits)
        assertEquals(before.treatments, afterAdd.treatments)

        // Bookmark OFF
        repo.toggleBookmark(demo.id, ref.id)
        val afterRemove = repo.reloadIfUnlocked()
        assertFalse(afterRemove.bookmarks.any { it.caseId == demo.id && it.referenceId == ref.id })
        assertEquals(before.visits, afterRemove.visits)
        assertEquals(before.treatments, afterRemove.treatments)
    }

    @Test
    fun acceptance_5_finalised_prescription_amended_without_losing_history() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        val c = repo.createCase("CD-100", "Test Patient")
        val draft = repo.saveTreatmentDraft(
            TreatmentRecord(
                id = "",
                caseId = c.id,
                seriesId = "",
                versionNumber = 1,
                visitDate = "2026-12-01",
                decisionDate = "2026-12-01",
                remedyOrProductName = "Manual Entry Alpha",
                potency = "30",
                dose = "2 drops",
                frequency = "Once daily",
                duration = "7 days",
                createdAtMillis = 1L,
                updatedAtMillis = 1L
            )
        )
        assertEquals(TreatmentStatus.DRAFT, draft.status)
        val v1 = repo.finaliseTreatment(draft.id, "Dr. Example")
        assertEquals(TreatmentStatus.FINALISED, v1.status)
        assertEquals("Dr. Example", v1.finalisedBy)
        assertNotNull(v1.finalisedAtMillis)

        // Direct edit of finalised entry must be rejected
        try {
            repo.saveTreatmentDraft(v1.copy(remedyOrProductName = "Tampered"))
            fail("Expected IllegalStateException when editing finalised treatment directly")
        } catch (_: IllegalStateException) {
            // Expected
        }

        // Amend creates v2 and preserves v1 marked AMENDED
        val v2 = repo.amendTreatment(
            previousId = v1.id,
            updatedFields = v1.copy(frequency = "Alternate days", duration = "14 days"),
            amendmentReason = "Practitioner updated interval at follow-up",
            finaliseImmediately = true,
            finalisedBy = "Dr. Example"
        )
        val all = repo.reloadIfUnlocked().treatments.filter { it.seriesId == v1.seriesId }
        assertEquals(2, all.size)
        val archivedV1 = all.first { it.versionNumber == 1 }
        assertEquals(TreatmentStatus.AMENDED, archivedV1.status)
        assertEquals("Once daily", archivedV1.frequency)
        assertEquals("Dr. Example", archivedV1.finalisedBy)
        assertEquals(TreatmentStatus.FINALISED, v2.status)
        assertEquals(2, v2.versionNumber)
        assertEquals(v1.id, v2.previousVersionId)
    }

    @Test
    fun acceptance_6_clinical_printout_excludes_astrology_and_exports_separate_cleanly() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        DemoDataSeeder.seedIfEmpty(repo)
        val snap = repo.reloadIfUnlocked()
        val demo = snap.cases.first()
        val finalTx = snap.treatments.first { it.status == TreatmentStatus.FINALISED }

        val printHtml = ExportFormatter.formatFinalisedTreatmentPrintHtml(demo, finalTx, omitIdentifyingFields = true)
        assertTrue(printHtml.contains("Sample Demo Entry"))
        assertFalse("Patient name must be omitted", printHtml.contains("Meera Deshmukh"))
        assertFalse(printHtml.contains("Vimshottari", ignoreCase = true))
        assertFalse(printHtml.contains("dhyana", ignoreCase = true))
        assertFalse(printHtml.contains("Karka", ignoreCase = true))

        val exportA = ExportFormatter.formatMarkdown(ExportKind.A_CLINICAL, demo, snap.visits, snap.charts, snap.jyotishNotes[demo.id], snap.treatments, omitIdentifyingFields = false)
        assertTrue(exportA.contains("Intermittent evening frontal headache"))
        assertFalse(exportA.contains("Vimshottari"))
        assertFalse(exportA.contains("dhyana"))

        val exportB = ExportFormatter.formatMarkdown(ExportKind.B_JYOTISH, demo, snap.visits, snap.charts, snap.jyotishNotes[demo.id], snap.treatments, omitIdentifyingFields = false)
        assertTrue(exportB.contains("Vimshottari"))
        assertFalse(exportB.contains("Intermittent evening frontal headache"))
        assertFalse(exportB.contains("Sample Demo Entry"))

        val exportC = ExportFormatter.formatMarkdown(ExportKind.C_COMBINED_PRIVATE, demo, snap.visits, snap.charts, snap.jyotishNotes[demo.id], snap.treatments, omitIdentifyingFields = true)
        assertTrue(exportC.contains("Calculated chart data"))
        assertTrue(exportC.contains("Practitioner’s Jyotish interpretation"))
        assertTrue(exportC.contains("Clinical record and practitioner’s decision"))
        assertFalse(exportC.contains("Meera Deshmukh"))

        // Draft cannot be printed via finalised treatment printer
        val draft = repo.saveTreatmentDraft(finalTx.copy(id = "", seriesId = "", status = TreatmentStatus.DRAFT))
        try {
            ExportFormatter.formatFinalisedTreatmentPrintHtml(demo, draft, omitIdentifyingFields = false)
            fail("Expected IllegalArgumentException for printing a Draft entry")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        // HTML injection escaping check
        val xssCase = demo.copy(patientName = "<script>alert(1)</script>")
        val safeHtml = ExportFormatter.formatFinalisedTreatmentPrintHtml(xssCase, finalTx, omitIdentifyingFields = false)
        assertFalse(safeHtml.contains("<script>"))
        assertTrue(safeHtml.contains("&lt;script&gt;"))
    }

    @Test
    fun acceptance_7_encrypted_backup_and_restore_roundtrip() = runBlocking {
        vault.createVault("ClinicSecret#2026")
        DemoDataSeeder.seedIfEmpty(repo)
        val original = repo.reloadIfUnlocked()

        val backupJson = repo.exportEncryptedBackupJson("BackupKey#9988")
        assertFalse("Backup must not contain plaintext patient name", backupJson.contains("Meera Deshmukh"))
        assertFalse("Backup must not contain plaintext symptom", backupJson.contains("frontal headache"))

        // Wrong backup passphrase fails
        try {
            repo.inspectEncryptedBackup(backupJson, "WrongBackupKey")
            fail("Expected InvalidPassphraseException")
        } catch (_: InvalidPassphraseException) {
            // Expected
        }

        // Delete the case, then restore
        repo.deleteCase(original.cases.first().id)
        assertTrue(repo.getAllCases().isEmpty())

        val summary = repo.restoreFromEncryptedBackup(backupJson, "BackupKey#9988")
        assertEquals(1, summary.caseCount)
        val restored = repo.reloadIfUnlocked()
        assertEquals(original.cases.first().caseCode, restored.cases.first().caseCode)
        assertEquals(original.cases.first().patientName, restored.cases.first().patientName)
        assertEquals(original.visits.size, restored.visits.size)
        assertEquals(original.charts.size, restored.charts.size)
        assertEquals(original.treatments.size, restored.treatments.size)
        assertEquals(original.references.size, restored.references.size)
    }
}
