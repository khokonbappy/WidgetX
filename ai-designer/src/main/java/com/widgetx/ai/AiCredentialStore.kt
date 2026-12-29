package com.widgetx.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AiProvider(val label: String, val defaultModel: String, val defaultEndpoint: String) {
    GEMINI(
        label = "Google Gemini",
        defaultModel = "gemini-2.0-flash",
        defaultEndpoint = "https://generativelanguage.googleapis.com/v1beta/models",
    ),
    OPENAI_COMPATIBLE(
        label = "OpenAI-Compatible",
        defaultModel = "gpt-4o-mini",
        defaultEndpoint = "https://api.openai.com/v1/chat/completions",
    ),
}

data class AiConfig(
    val provider: AiProvider = AiProvider.GEMINI,
    val endpoint: String = AiProvider.GEMINI.defaultEndpoint,
    val model: String = AiProvider.GEMINI.defaultModel,
    val hasApiKey: Boolean = false,
    val maskedKeyHint: String = "",
)

/**
 * Stores AI API keys encrypted with an AndroidKeyStore AES-256-GCM key.
 * Keys are never hardcoded, logged, or returned in full to UI display layers.
 */
class AiCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): AiConfig {
        val providerName = prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.name)
        val provider = runCatching { AiProvider.valueOf(providerName ?: "") }.getOrDefault(AiProvider.GEMINI)
        val endpoint = prefs.getString(KEY_ENDPOINT, provider.defaultEndpoint) ?: provider.defaultEndpoint
        val model = prefs.getString(KEY_MODEL, provider.defaultModel) ?: provider.defaultModel
        val hint = prefs.getString(KEY_HINT, "").orEmpty()
        val hasKey = !prefs.getString(KEY_CIPHERTEXT, null).isNullOrBlank()
        return AiConfig(
            provider = provider,
            endpoint = endpoint,
            model = model,
            hasApiKey = hasKey,
            maskedKeyHint = hint,
        )
    }

    fun saveSettings(provider: AiProvider, endpoint: String, model: String) {
        prefs.edit()
            .putString(KEY_PROVIDER, provider.name)
            .putString(KEY_ENDPOINT, endpoint.trim().ifEmpty { provider.defaultEndpoint })
            .putString(KEY_MODEL, model.trim().ifEmpty { provider.defaultModel })
            .apply()
    }

    fun saveApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val payload = "${Base64.encodeToString(cipher.iv, Base64.NO_WRAP)}:${Base64.encodeToString(encrypted, Base64.NO_WRAP)}"
        val hint = if (trimmed.length >= 4) "••••${trimmed.takeLast(4)}" else "••••"
        prefs.edit()
            .putString(KEY_CIPHERTEXT, payload)
            .putString(KEY_HINT, hint)
            .apply()
    }

    fun readApiKey(): String? {
        val payload = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        val parts = payload.split(':')
        if (parts.size != 2) return null
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_CIPHERTEXT)
            .remove(KEY_HINT)
            .apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "widgetx_ai_vault"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "widgetx_ai_master_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_PROVIDER = "provider"
        const val KEY_ENDPOINT = "endpoint"
        const val KEY_MODEL = "model"
        const val KEY_CIPHERTEXT = "api_key_enc"
        const val KEY_HINT = "api_key_hint"
    }
}
