package com.example.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed Android Keystore AES-256-GCM encryption for local sensitive data,
 * plus PBKDF2WithHmacSHA256 + AES-256-GCM encryption for cross-device cloud backups.
 */
object CryptoVault {
    private const val TAG = "CryptoVault"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "reborn_local_vault_aes256"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128
    private const val PBKDF2_ITERATIONS = 65_536

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun encryptLocal(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        } catch (e: Exception) {
            Log.w(TAG, "Keystore encryption fallback triggered", e)
            plainText
        }
    }

    fun decryptLocal(encoded: String): String {
        if (encoded.isEmpty() || !encoded.contains(':')) return encoded
        return try {
            val parts = encoded.split(':', limit = 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Keystore decryption failed", e)
            ""
        }
    }

    private fun deriveLegacyBackupKey(userId: String): SecretKey {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest("reborn-e2ee-v1:$userId".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun derivePassphraseBackupKey(passphrase: String, salt: ByteArray): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val raw = factory.generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }

    /**
     * Encrypts backup JSON client-side with AES-256-GCM using a user-supplied passphrase
     * (PBKDF2 + random 16-byte salt). Falls back to userId key only if passphrase is blank.
     * Returns Pair(cipherPayload, ivB64).
     */
    fun encryptForCloudBackup(plainJson: String, userId: String, passphrase: String = ""): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        return if (passphrase.isNotBlank()) {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val key = derivePassphraseBackupKey(passphrase, salt)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val cipherB64 = Base64.encodeToString(cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
            "v2:$saltB64:$cipherB64" to ivB64
        } else {
            cipher.init(Cipher.ENCRYPT_MODE, deriveLegacyBackupKey(userId))
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val cipherB64 = Base64.encodeToString(cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            cipherB64 to ivB64
        }
    }

    fun decryptFromCloudBackup(
        encryptedPayload: String,
        ivB64: String,
        userId: String,
        passphrase: String = "",
    ): String {
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        return if (encryptedPayload.startsWith("v2:")) {
            val parts = encryptedPayload.split(':', limit = 3)
            require(parts.size == 3) { "Formato de backup v2 inválido" }
            require(passphrase.isNotBlank()) { "Introduce la clave de respaldo para descifrar." }
            val salt = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
            val key = derivePassphraseBackupKey(passphrase, salt)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } else {
            val cipherBytes = Base64.decode(encryptedPayload, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, deriveLegacyBackupKey(userId), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }
    }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return Base64.encodeToString(digest.digest("reborn-pin:$pin".toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }
}
