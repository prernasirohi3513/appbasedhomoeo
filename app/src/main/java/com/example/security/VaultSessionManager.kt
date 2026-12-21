package com.example.security

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.model.AyanamsaType
import com.example.domain.model.CalculationSettings
import com.example.domain.model.DashaYearMode
import com.example.domain.model.HouseConvention
import com.example.domain.model.NodeMode
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VaultState {
    data object NeedsSetup : VaultState
    data object Locked : VaultState
    data object Unlocked : VaultState
}

data class ReadinessChecklist(
    val verifiedAccessControl: Boolean = false,
    val verifiedLocalStorage: Boolean = false,
    val verifiedBackupRestore: Boolean = false,
    val verifiedRecordHandlingRules: Boolean = false
) {
    val allVerified: Boolean
        get() = verifiedAccessControl && verifiedLocalStorage && verifiedBackupRestore && verifiedRecordHandlingRules
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val practitionerLabel: String = "",
    val defaultCalculationSettings: CalculationSettings = CalculationSettings(),
    val autoLockMinutes: Int = 5,
    val blockScreenshots: Boolean = false,
    val darkThemeOverride: Boolean? = null,
    val readiness: ReadinessChecklist = ReadinessChecklist()
) {
    val effectiveFinaliserName: String
        get() = practitionerLabel.trim().ifEmpty { "Authorised Practitioner" }
}

/**
 * Holds the unwrapped 256-bit Data Encryption Key strictly in volatile memory while unlocked.
 * Enforces data-layer gating: repository calls requireDek(), throwing VaultLockedException when locked.
 */
class VaultSessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()
    private var inMemoryDek: ByteArray? = null
    private var failedAttempts: Int = 0
    private var lockedUntilMillis: Long = 0L

    private val _vaultState = MutableStateFlow<VaultState>(
        if (hasConfiguredVault()) VaultState.Locked else VaultState.NeedsSetup
    )
    val vaultState: StateFlow<VaultState> = _vaultState.asStateFlow()

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val _sessionVersion = MutableStateFlow(0L)
    val sessionVersion: StateFlow<Long> = _sessionVersion.asStateFlow()

    fun hasConfiguredVault(): Boolean =
        !prefs.getString(KEY_SALT, null).isNullOrBlank() &&
            !prefs.getString(KEY_WRAPPED_DEK, null).isNullOrBlank()

    fun remainingCooldownSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = lockedUntilMillis - nowMillis
        return if (diff > 0) ((diff + 999) / 1000).toInt() else 0
    }

    fun createVault(passphrase: String, practitionerLabel: String = "") {
        require(passphrase.length >= VaultCrypto.MIN_PASSPHRASE_LENGTH) {
            "Passphrase must be at least ${VaultCrypto.MIN_PASSPHRASE_LENGTH} characters."
        }
        val chars = passphrase.toCharArray()
        val dek = VaultCrypto.generateDek()
        try {
            val bundle = VaultCrypto.wrapDek(dek, chars)
            synchronized(lock) {
                prefs.edit()
                    .putString(KEY_SALT, bundle.saltBase64)
                    .putInt(KEY_ITERATIONS, bundle.iterations)
                    .putString(KEY_WRAPPED_DEK, bundle.wrappedDekBase64)
                    .putString(KEY_PRACTITIONER_LABEL, practitionerLabel.trim())
                    .apply()
                VaultCrypto.zeroize(inMemoryDek)
                inMemoryDek = dek.copyOf()
                failedAttempts = 0
                lockedUntilMillis = 0L
                _preferences.value = loadPreferences()
                _sessionVersion.value += 1
                _vaultState.value = VaultState.Unlocked
            }
        } finally {
            VaultCrypto.zeroize(chars)
            VaultCrypto.zeroize(dek)
        }
    }

    fun unlock(passphrase: String, nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val wait = remainingCooldownSeconds(nowMillis)
            if (wait > 0) {
                throw InvalidPassphraseException("Too many attempts. Wait $wait seconds before trying again.")
            }
        }
        val bundle = readBundle() ?: throw InvalidPassphraseException("Vault has not been configured.")
        val chars = passphrase.toCharArray()
        val dek = try {
            VaultCrypto.unwrapDek(bundle, chars)
        } catch (e: InvalidPassphraseException) {
            synchronized(lock) {
                failedAttempts += 1
                if (failedAttempts >= 5) {
                    lockedUntilMillis = nowMillis + 15_000L
                }
            }
            throw e
        } finally {
            VaultCrypto.zeroize(chars)
        }
        synchronized(lock) {
            VaultCrypto.zeroize(inMemoryDek)
            inMemoryDek = dek
            failedAttempts = 0
            lockedUntilMillis = 0L
            _sessionVersion.value += 1
            _vaultState.value = VaultState.Unlocked
        }
    }

    fun lock() {
        synchronized(lock) {
            VaultCrypto.zeroize(inMemoryDek)
            inMemoryDek = null
            _sessionVersion.value += 1
            _vaultState.value = if (hasConfiguredVault()) VaultState.Locked else VaultState.NeedsSetup
        }
    }

    fun changePassphrase(currentPassphrase: String, newPassphrase: String) {
        require(newPassphrase.length >= VaultCrypto.MIN_PASSPHRASE_LENGTH) {
            "New passphrase must be at least ${VaultCrypto.MIN_PASSPHRASE_LENGTH} characters."
        }
        val bundle = readBundle() ?: throw InvalidPassphraseException("Vault is not configured.")
        val currentChars = currentPassphrase.toCharArray()
        val newChars = newPassphrase.toCharArray()
        var dek: ByteArray? = null
        try {
            dek = VaultCrypto.unwrapDek(bundle, currentChars)
            val rewrapped = VaultCrypto.wrapDek(dek, newChars)
            synchronized(lock) {
                prefs.edit()
                    .putString(KEY_SALT, rewrapped.saltBase64)
                    .putInt(KEY_ITERATIONS, rewrapped.iterations)
                    .putString(KEY_WRAPPED_DEK, rewrapped.wrappedDekBase64)
                    .apply()
            }
        } finally {
            VaultCrypto.zeroize(currentChars)
            VaultCrypto.zeroize(newChars)
            VaultCrypto.zeroize(dek)
        }
    }

    @PublishedApi
    internal fun copyDekOrThrow(): ByteArray = synchronized(lock) {
        val key = inMemoryDek ?: throw VaultLockedException()
        key.copyOf()
    }

    inline fun <T> withDek(block: (ByteArray) -> T): T {
        val copy = copyDekOrThrow()
        return try {
            block(copy)
        } finally {
            VaultCrypto.zeroize(copy)
        }
    }

    fun isUnlocked(): Boolean = synchronized(lock) { inMemoryDek != null }

    fun updateLanguage(language: AppLanguage) = updatePrefs {
        putString(KEY_LANGUAGE, language.code)
    }

    fun updatePractitionerLabel(label: String) = updatePrefs {
        putString(KEY_PRACTITIONER_LABEL, label.trim())
    }

    fun updateDefaultCalculationSettings(settings: CalculationSettings) = updatePrefs {
        putString(KEY_AYANAMSA, settings.ayanamsa.name)
        putString(KEY_HOUSE, settings.houseConvention.name)
        putString(KEY_NODE, settings.nodeMode.name)
        putString(KEY_DASHA_YEAR, settings.dashaYearMode.name)
    }

    fun updateAutoLockMinutes(minutes: Int) = updatePrefs {
        putInt(KEY_AUTO_LOCK_MIN, minutes.coerceIn(1, 60))
    }

    fun updateBlockScreenshots(enabled: Boolean) = updatePrefs {
        putBoolean(KEY_BLOCK_SCREENSHOTS, enabled)
    }

    fun updateDarkTheme(override: Boolean?) = updatePrefs {
        if (override == null) remove(KEY_DARK_THEME) else putBoolean(KEY_DARK_THEME, override)
    }

    fun updateReadiness(checklist: ReadinessChecklist) = updatePrefs {
        putBoolean(KEY_READY_ACCESS, checklist.verifiedAccessControl)
        putBoolean(KEY_READY_STORAGE, checklist.verifiedLocalStorage)
        putBoolean(KEY_READY_BACKUP, checklist.verifiedBackupRestore)
        putBoolean(KEY_READY_RULES, checklist.verifiedRecordHandlingRules)
    }

    fun prefsFileName(): String = "$PREFS_NAME.xml"

    private fun updatePrefs(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _preferences.value = loadPreferences()
    }

    private fun readBundle(): WrappedKeyBundle? {
        val salt = prefs.getString(KEY_SALT, null) ?: return null
        val wrapped = prefs.getString(KEY_WRAPPED_DEK, null) ?: return null
        val iterations = prefs.getInt(KEY_ITERATIONS, VaultCrypto.DEFAULT_ITERATIONS)
        return WrappedKeyBundle(salt, iterations, wrapped)
    }

    private fun loadPreferences(): AppPreferences {
        val langCode = prefs.getString(KEY_LANGUAGE, AppLanguage.EN.code)
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.EN
        val ayanamsa = runCatching {
            AyanamsaType.valueOf(prefs.getString(KEY_AYANAMSA, AyanamsaType.LAHIRI_CHITRAPAKSHA.name)!!)
        }.getOrDefault(AyanamsaType.LAHIRI_CHITRAPAKSHA)
        val house = runCatching {
            HouseConvention.valueOf(prefs.getString(KEY_HOUSE, HouseConvention.WHOLE_SIGN.name)!!)
        }.getOrDefault(HouseConvention.WHOLE_SIGN)
        val node = runCatching {
            NodeMode.valueOf(prefs.getString(KEY_NODE, NodeMode.MEAN.name)!!)
        }.getOrDefault(NodeMode.MEAN)
        val dashaYear = runCatching {
            DashaYearMode.valueOf(prefs.getString(KEY_DASHA_YEAR, DashaYearMode.GREGORIAN_365_2425.name)!!)
        }.getOrDefault(DashaYearMode.GREGORIAN_365_2425)
        val darkOverride = if (prefs.contains(KEY_DARK_THEME)) prefs.getBoolean(KEY_DARK_THEME, false) else null
        return AppPreferences(
            language = lang,
            practitionerLabel = prefs.getString(KEY_PRACTITIONER_LABEL, "").orEmpty(),
            defaultCalculationSettings = CalculationSettings(ayanamsa, house, node, dashaYear),
            autoLockMinutes = prefs.getInt(KEY_AUTO_LOCK_MIN, 5),
            blockScreenshots = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false),
            darkThemeOverride = darkOverride,
            readiness = ReadinessChecklist(
                verifiedAccessControl = prefs.getBoolean(KEY_READY_ACCESS, false),
                verifiedLocalStorage = prefs.getBoolean(KEY_READY_STORAGE, false),
                verifiedBackupRestore = prefs.getBoolean(KEY_READY_BACKUP, false),
                verifiedRecordHandlingRules = prefs.getBoolean(KEY_READY_RULES, false)
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "case_desk_vault_prefs"
        private const val KEY_SALT = "vault_salt_b64"
        private const val KEY_ITERATIONS = "vault_kdf_iter"
        private const val KEY_WRAPPED_DEK = "vault_wrapped_dek_b64"
        private const val KEY_LANGUAGE = "pref_language"
        private const val KEY_PRACTITIONER_LABEL = "pref_practitioner_label"
        private const val KEY_AYANAMSA = "pref_ayanamsa"
        private const val KEY_HOUSE = "pref_house"
        private const val KEY_NODE = "pref_node"
        private const val KEY_DASHA_YEAR = "pref_dasha_year"
        private const val KEY_AUTO_LOCK_MIN = "pref_auto_lock_min"
        private const val KEY_BLOCK_SCREENSHOTS = "pref_block_screenshots"
        private const val KEY_DARK_THEME = "pref_dark_theme"
        private const val KEY_READY_ACCESS = "ready_access"
        private const val KEY_READY_STORAGE = "ready_storage"
        private const val KEY_READY_BACKUP = "ready_backup"
        private const val KEY_READY_RULES = "ready_rules"
    }
}
