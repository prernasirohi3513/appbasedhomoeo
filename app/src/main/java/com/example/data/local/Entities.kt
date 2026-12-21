package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cases")
data class EncryptedCaseEntity(
    @PrimaryKey val id: String,
    val updatedAtMillis: Long,
    val isDemo: Boolean,
    val encryptedPayload: String
)

@Entity(
    tableName = "clinical_visits",
    indices = [Index("caseId")]
)
data class EncryptedVisitEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val visitNumber: Int,
    val createdAtMillis: Long,
    val encryptedPayload: String
)

@Entity(
    tableName = "chart_versions",
    indices = [Index("caseId")]
)
data class EncryptedChartEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val versionNumber: Int,
    val createdAtMillis: Long,
    val encryptedPayload: String
)

@Entity(tableName = "jyotish_notes")
data class EncryptedJyotishEntity(
    @PrimaryKey val caseId: String,
    val updatedAtMillis: Long,
    val encryptedPayload: String
)

@Entity(
    tableName = "treatments",
    indices = [Index("caseId"), Index("seriesId")]
)
data class EncryptedTreatmentEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val seriesId: String,
    val versionNumber: Int,
    val createdAtMillis: Long,
    val encryptedPayload: String
)

@Entity(tableName = "reference_entries")
data class EncryptedReferenceEntity(
    @PrimaryKey val id: String,
    val updatedAtMillis: Long,
    val encryptedPayload: String
)

@Entity(
    tableName = "case_bookmarks",
    indices = [Index("caseId"), Index("referenceId")]
)
data class EncryptedBookmarkEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val referenceId: String,
    val createdAtMillis: Long,
    val encryptedPayload: String
)
