package com.example

import android.app.Application
import com.example.data.CaseDeskRepository
import com.example.data.local.CaseDeskDatabase
import com.example.security.VaultSessionManager

class CaseDeskApplication : Application() {
    val database: CaseDeskDatabase by lazy { CaseDeskDatabase.create(this) }
    val vaultSession: VaultSessionManager by lazy { VaultSessionManager(this) }
    val repository: CaseDeskRepository by lazy { CaseDeskRepository(database, vaultSession) }
}
