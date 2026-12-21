package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EncryptedCaseEntity::class,
        EncryptedVisitEntity::class,
        EncryptedChartEntity::class,
        EncryptedJyotishEntity::class,
        EncryptedTreatmentEntity::class,
        EncryptedReferenceEntity::class,
        EncryptedBookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CaseDeskDatabase : RoomDatabase() {
    abstract fun dao(): CaseDeskDao

    companion object {
        const val DATABASE_NAME = "private_case_desk.db"

        fun create(context: Context): CaseDeskDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                CaseDeskDatabase::class.java,
                DATABASE_NAME
            ).build()
    }
}
