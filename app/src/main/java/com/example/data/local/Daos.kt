package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CaseDeskDao {
    // Cases
    @Query("SELECT * FROM cases ORDER BY updatedAtMillis DESC")
    suspend fun getAllCases(): List<EncryptedCaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCase(entity: EncryptedCaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCases(entities: List<EncryptedCaseEntity>)

    @Query("DELETE FROM cases WHERE id = :caseId")
    suspend fun deleteCase(caseId: String)

    // Clinical Visits
    @Query("SELECT * FROM clinical_visits ORDER BY visitNumber DESC, createdAtMillis DESC")
    suspend fun getAllVisits(): List<EncryptedVisitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisit(entity: EncryptedVisitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisits(entities: List<EncryptedVisitEntity>)

    @Query("DELETE FROM clinical_visits WHERE caseId = :caseId")
    suspend fun deleteVisitsForCase(caseId: String)

    // Chart Versions
    @Query("SELECT * FROM chart_versions ORDER BY versionNumber DESC, createdAtMillis DESC")
    suspend fun getAllCharts(): List<EncryptedChartEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChart(entity: EncryptedChartEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharts(entities: List<EncryptedChartEntity>)

    @Query("DELETE FROM chart_versions WHERE caseId = :caseId")
    suspend fun deleteChartsForCase(caseId: String)

    // Jyotish Notes
    @Query("SELECT * FROM jyotish_notes")
    suspend fun getAllJyotishNotes(): List<EncryptedJyotishEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJyotishNotes(entity: EncryptedJyotishEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJyotishNotesList(entities: List<EncryptedJyotishEntity>)

    @Query("DELETE FROM jyotish_notes WHERE caseId = :caseId")
    suspend fun deleteJyotishNotesForCase(caseId: String)

    // Treatments
    @Query("SELECT * FROM treatments ORDER BY createdAtMillis DESC, versionNumber DESC")
    suspend fun getAllTreatments(): List<EncryptedTreatmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreatment(entity: EncryptedTreatmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreatments(entities: List<EncryptedTreatmentEntity>)

    @Query("DELETE FROM treatments WHERE id = :id")
    suspend fun deleteTreatment(id: String)

    @Query("DELETE FROM treatments WHERE caseId = :caseId")
    suspend fun deleteTreatmentsForCase(caseId: String)

    // Reference Library
    @Query("SELECT * FROM reference_entries ORDER BY updatedAtMillis DESC")
    suspend fun getAllReferences(): List<EncryptedReferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReference(entity: EncryptedReferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferences(entities: List<EncryptedReferenceEntity>)

    @Query("DELETE FROM reference_entries WHERE id = :id")
    suspend fun deleteReference(id: String)

    // Case Reference Bookmarks
    @Query("SELECT * FROM case_bookmarks ORDER BY createdAtMillis DESC")
    suspend fun getAllBookmarks(): List<EncryptedBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(entity: EncryptedBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmarks(entities: List<EncryptedBookmarkEntity>)

    @Query("DELETE FROM case_bookmarks WHERE caseId = :caseId AND referenceId = :referenceId")
    suspend fun deleteBookmark(caseId: String, referenceId: String)

    @Query("DELETE FROM case_bookmarks WHERE caseId = :caseId")
    suspend fun deleteBookmarksForCase(caseId: String)

    // Clear all (used strictly inside restore transaction)
    @Query("DELETE FROM case_bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM reference_entries")
    suspend fun clearReferences()

    @Query("DELETE FROM treatments")
    suspend fun clearTreatments()

    @Query("DELETE FROM jyotish_notes")
    suspend fun clearJyotishNotes()

    @Query("DELETE FROM chart_versions")
    suspend fun clearCharts()

    @Query("DELETE FROM clinical_visits")
    suspend fun clearVisits()

    @Query("DELETE FROM cases")
    suspend fun clearCases()
}
