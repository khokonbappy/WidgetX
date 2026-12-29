package com.widgetx.ai

import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.network.HttpClientProvider
import com.widgetx.core.validation.WidgetSpecValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Real HTTP client supporting Google Gemini and OpenAI-compatible chat endpoints.
 * Reads API keys on-demand from AndroidKeyStore via AiCredentialStore and validates
 * every returned JSON payload through WidgetSpecValidator before surfacing it.
 */
class HttpAiWidgetDesignerClient(
    private val credentialStore: AiCredentialStore,
) : AiWidgetDesignerClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun generate(prompt: String): AiDesignOutcome {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return AiDesignOutcome.NetworkError("Please describe the widget you want to create.")
        }
        return executePrompt("Design a WIDGET X widget matching this description:\n$cleanPrompt")
    }

    override suspend fun modify(currentSpec: WidgetSpec, instruction: String): AiDesignOutcome {
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) {
            return AiDesignOutcome.NetworkError("Please enter a modification instruction.")
        }
        val currentJson = WidgetSpecValidator.encodeToJson(currentSpec)
        val combined = """
Modify the following valid WIDGET X JSON specification according to the instruction.
Preserve unchanged valid fields and return ONLY the updated JSON object.

Instruction: $cleanInstruction

Current JSON:
$currentJson
        """.trimIndent()
        return executePrompt(combined)
    }

    private suspend fun executePrompt(userPrompt: String): AiDesignOutcome = withContext(Dispatchers.IO) {
        val config = credentialStore.loadConfig()
        val apiKey = credentialStore.readApiKey()
        if (apiKey.isNullOrBlank()) {
            return@withContext AiDesignOutcome.NotConfigured
        }

        val request = try {
            when (config.provider) {
                AiProvider.GEMINI -> {
                    val base = config.endpoint.trimEnd('/')
                    val url = "$base/${config.model}:generateContent"
                    val body = AiJsonExtractor.buildGeminiRequestBody(
                        systemPrompt = AiJsonExtractor.SYSTEM_SCHEMA_PROMPT,
                        userPrompt = userPrompt,
                    )
                    Request.Builder()
                        .url(url)
                        .addHeader("x-goog-api-key", apiKey)
                        .post(body.toRequestBody(jsonMediaType))
                        .build()
                }

                AiProvider.OPENAI_COMPATIBLE -> {
                    val body = AiJsonExtractor.buildOpenAiRequestBody(
                        model = config.model,
                        systemPrompt = AiJsonExtractor.SYSTEM_SCHEMA_PROMPT,
                        userPrompt = userPrompt,
                    )
                    Request.Builder()
                        .url(config.endpoint)
                        .addHeader("Authorization", "Bearer $apiKey")
                        .post(body.toRequestBody(jsonMediaType))
                        .build()
                }
            }
        } catch (e: IllegalArgumentException) {
            return@withContext AiDesignOutcome.NetworkError("Invalid endpoint URL: ${e.message}")
        }

        try {
            HttpClientProvider.client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = when (response.code) {
                        401, 403 -> "Authentication rejected (HTTP ${response.code}). Check your API key."
                        429 -> "Rate limit or quota exceeded (HTTP 429)."
                        else -> "AI service error (HTTP ${response.code})."
                    }
                    return@withContext AiDesignOutcome.NetworkError(detail)
                }

                val modelText = when (config.provider) {
                    AiProvider.GEMINI -> AiJsonExtractor.parseGeminiResponseText(rawBody)
                    AiProvider.OPENAI_COMPATIBLE -> AiJsonExtractor.parseOpenAiResponseText(rawBody)
                } ?: return@withContext AiDesignOutcome.NetworkError("AI response did not contain generated text.")

                AiJsonExtractor.extractValidatedSpec(modelText)
            }
        } catch (_: IOException) {
            AiDesignOutcome.NetworkError("Network unavailable or request timed out. Check your connection.")
        } catch (e: Exception) {
            AiDesignOutcome.NetworkError("Unexpected error: ${e.message ?: "unknown"}")
        }
    }
}
