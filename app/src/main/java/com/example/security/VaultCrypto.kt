package com.example.security

import com.squareup.moshi.JsonClass
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class VaultLockedException(message: String = "Vault is locked. Authenticate before accessing records.") :
    SecurityException(message)

class InvalidPassphraseException(message: String = "Incorrect passphrase or corrupted vault data.") :
    SecurityException(message)

@JsonClass(generateAdapter = true)
data class EncryptedBackupEnvelope(
    val format: String = BACKUP_FORMAT,
    val version: Int = BACKUP_VERSION,
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String
) {
    companion object {
        const val BACKUP_FORMAT = "private_case_desk_backup"
        const val BACKUP_VERSION = 1
    }
}

data class WrappedKeyBundle(
    val saltBase64: String,
    val iterations: Int,
    val wrappedDekBase64: String
)

/**
 * Authenticated encryption primitives using PBKDF2-HMAC-SHA256 + AES-256-GCM.
 * Uses java.util.Base64 (desugared on Android API 24+) so it executes identically on JVM and device.
 */
object VaultCrypto {
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    const val DEFAULT_ITERATIONS = 210_000
    const val MIN_ITERATIONS = 100_000
    const val MAX_ITERATIONS = 2_000_000
    const val MIN_PASSPHRASE_LENGTH = 8
    const val KEY_LENGTH_BYTES = 32
    const val SALT_LENGTH_BYTES = 16
    const val IV_LENGTH_BYTES = 12
    const val GCM_TAG_BITS = 128

    private const val DEK_WRAP_AAD = "private-case-desk:dek-wrap:v1"
    private const val BACKUP_AAD = "private-case-desk:backup:v1"

    private val secureRandom = SecureRandom()
    private val b64Encoder = Base64.getEncoder()
    private val b64Decoder = Base64.getDecoder()

    fun generateRandomBytes(length: Int): ByteArray = ByteArray(length).also { secureRandom.nextBytes(it) }

    fun generateDek(): ByteArray = generateRandomBytes(KEY_LENGTH_BYTES)

    fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        require(iterations >= MIN_ITERATIONS) { "KDF iteration count must be at least $MIN_ITERATIONS." }
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_LENGTH_BYTES * 8)
        return try {
            SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun wrapDek(dek: ByteArray, passphrase: CharArray, iterations: Int = DEFAULT_ITERATIONS): WrappedKeyBundle {
        require(dek.size == KEY_LENGTH_BYTES)
        val salt = generateRandomBytes(SALT_LENGTH_BYTES)
        val kek = deriveKey(passphrase, salt, iterations)
        return try {
            val wrapped = encryptBytes(dek, kek, DEK_WRAP_AAD)
            WrappedKeyBundle(
                saltBase64 = b64Encoder.encodeToString(salt),
                iterations = iterations,
                wrappedDekBase64 = b64Encoder.encodeToString(wrapped)
            )
        } finally {
            Arrays.fill(kek, 0)
        }
    }

    fun unwrapDek(bundle: WrappedKeyBundle, passphrase: CharArray): ByteArray {
        if (bundle.iterations < MIN_ITERATIONS) {
            throw InvalidPassphraseException("Unsupported KDF iteration count.")
        }
        val salt = try {
            b64Decoder.decode(bundle.saltBase64)
        } catch (_: IllegalArgumentException) {
            throw InvalidPassphraseException()
        }
        val wrapped = try {
            b64Decoder.decode(bundle.wrappedDekBase64)
        } catch (_: IllegalArgumentException) {
            throw InvalidPassphraseException()
        }
        val kek = deriveKey(passphrase, salt, bundle.iterations)
        return try {
            decryptBytes(wrapped, kek, DEK_WRAP_AAD)
        } catch (_: GeneralSecurityException) {
            throw InvalidPassphraseException()
        } finally {
            Arrays.fill(kek, 0)
        }
    }

    /** Encrypts UTF-8 text into `Base64(12-byte IV || ciphertext || 16-byte GCM tag)`. */
    fun encryptString(plaintext: String, key: ByteArray, aad: String): String {
        val encrypted = encryptBytes(plaintext.toByteArray(StandardCharsets.UTF_8), key, aad)
        return b64Encoder.encodeToString(encrypted)
    }

    fun decryptString(encoded: String, key: ByteArray, aad: String): String {
        val raw = b64Decoder.decode(encoded)
        val plain = decryptBytes(raw, key, aad)
        return String(plain, StandardCharsets.UTF_8)
    }

    fun encryptBytes(plaintext: ByteArray, key: ByteArray, aad: String): ByteArray {
        require(key.size == KEY_LENGTH_BYTES) { "AES-256 key required." }
        val iv = generateRandomBytes(IV_LENGTH_BYTES)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad.toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext)
        return ByteArray(iv.size + ciphertext.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(ciphertext, 0, this, iv.size, ciphertext.size)
        }
    }

    fun decryptBytes(ivAndCiphertext: ByteArray, key: ByteArray, aad: String): ByteArray {
        require(key.size == KEY_LENGTH_BYTES) { "AES-256 key required." }
        if (ivAndCiphertext.size < IV_LENGTH_BYTES + (GCM_TAG_BITS / 8)) {
            throw GeneralSecurityException("Ciphertext too short.")
        }
        val iv = ivAndCiphertext.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertext = ivAndCiphertext.copyOfRange(IV_LENGTH_BYTES, ivAndCiphertext.size)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad.toByteArray(StandardCharsets.UTF_8))
        return cipher.doFinal(ciphertext)
    }

    fun encryptBackup(
        payloadJson: String,
        backupPassphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS
    ): EncryptedBackupEnvelope {
        val salt = generateRandomBytes(SALT_LENGTH_BYTES)
        val iv = generateRandomBytes(IV_LENGTH_BYTES)
        val key = deriveKey(backupPassphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(BACKUP_AAD.toByteArray(StandardCharsets.UTF_8))
            val ciphertext = cipher.doFinal(payloadJson.toByteArray(StandardCharsets.UTF_8))
            EncryptedBackupEnvelope(
                iterations = iterations,
                saltBase64 = b64Encoder.encodeToString(salt),
                ivBase64 = b64Encoder.encodeToString(iv),
                ciphertextBase64 = b64Encoder.encodeToString(ciphertext)
            )
        } finally {
            Arrays.fill(key, 0)
        }
    }

    fun decryptBackup(envelope: EncryptedBackupEnvelope, backupPassphrase: CharArray): String {
        if (envelope.format != EncryptedBackupEnvelope.BACKUP_FORMAT ||
            envelope.version != EncryptedBackupEnvelope.BACKUP_VERSION ||
            envelope.kdf != KDF_ALGORITHM ||
            envelope.iterations !in MIN_ITERATIONS..MAX_ITERATIONS
        ) {
            throw InvalidPassphraseException("Unsupported or invalid backup file format.")
        }
        val salt: ByteArray
        val iv: ByteArray
        val ciphertext: ByteArray
        try {
            salt = b64Decoder.decode(envelope.saltBase64)
            iv = b64Decoder.decode(envelope.ivBase64)
            ciphertext = b64Decoder.decode(envelope.ciphertextBase64)
        } catch (_: IllegalArgumentException) {
            throw InvalidPassphraseException("Invalid backup encoding.")
        }
        if (iv.size != IV_LENGTH_BYTES || salt.size < SALT_LENGTH_BYTES) {
            throw InvalidPassphraseException("Invalid backup header parameters.")
        }
        val key = deriveKey(backupPassphrase, salt, envelope.iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(BACKUP_AAD.toByteArray(StandardCharsets.UTF_8))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: GeneralSecurityException) {
            throw InvalidPassphraseException("Backup passphrase is incorrect or the file was altered.")
        } finally {
            Arrays.fill(key, 0)
        }
    }

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean = MessageDigest.isEqual(a, b)

    fun zeroize(bytes: ByteArray?) {
        if (bytes != null) Arrays.fill(bytes, 0)
    }

    fun zeroize(chars: CharArray?) {
        if (chars != null) Arrays.fill(chars, '\u0000')
    }
}
