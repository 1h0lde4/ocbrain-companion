package ai.ocbrain.companion.connection

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the per-device bearer credential encrypted with an AES-GCM key held by
 * Android Keystore. The credential is never written to plaintext preferences.
 */
object SecureCredentialStore {
    private const val PREFS = "ocbrain_companion_connection"
    private const val KEY_ALIAS = "ocbrain_companion_credential_aes_gcm"
    private const val IV_LENGTH = 12

    fun save(context: Context, pc: PairedPc, credential: String) {
        require(credential.length in 32..128) { "Invalid PC credential length" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(credential.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + ciphertext
        val encoded = Base64.encodeToString(packed, Base64.NO_WRAP)
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("credential_encrypted", encoded)
            .putString("device_id", pc.deviceId)
            .putString("device_name", pc.deviceName)
            .putString("pc_name", pc.pcName)
            .putString("endpoint", pc.endpoint)
            .putString("spki_sha256", pc.spkiSha256)
            .putString("permissions", pc.permissions.joinToString(","))
            .commit()
        check(saved) { "Could not persist the paired PC credential" }
    }

    fun credential(context: Context): String? {
        val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("credential_encrypted", null) ?: return null
        val packed = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            clear(context)
            return null
        }
        if (packed.size <= IV_LENGTH) {
            clear(context)
            return null
        }
        return try {
            val iv = packed.copyOfRange(0, IV_LENGTH)
            val ciphertext = packed.copyOfRange(IV_LENGTH, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        } catch (_: Exception) {
            clear(context)
            null
        }
    }

    fun pairedPc(context: Context): Map<String, String>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString("credential_encrypted", null) == null) return null
        return mapOf(
            "device_id" to (prefs.getString("device_id", "") ?: ""),
            "device_name" to (prefs.getString("device_name", "") ?: ""),
            "pc_name" to (prefs.getString("pc_name", "") ?: ""),
            "endpoint" to (prefs.getString("endpoint", "") ?: ""),
            "spki_sha256" to (prefs.getString("spki_sha256", "") ?: ""),
            "permissions" to (prefs.getString("permissions", "") ?: "")
        )
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        } catch (_: Exception) {
            // Clearing local access remains best-effort if the platform keystore is unavailable.
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
