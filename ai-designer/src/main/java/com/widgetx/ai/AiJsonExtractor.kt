package com.widgetx.ai

import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.ValidationIssue
import com.widgetx.core.validation.WidgetSpecValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Extracts raw WidgetSpec JSON from model responses (handling optional markdown code fences)
 * and builds strict schema instructions for AI widget generation.
 */
object AiJsonExtractor {
    private val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

    fun extractJsonObject(rawResponse: String): String {
        val trimmed = rawResponse.trim()
        val fencedMatch = fenceRegex.find(trimmed)
        val candidate = fencedMatch?.groupValues?.get(1)?.trim() ?: trimmed
        val start = candidate.indexOf('{')
        val end = candidate.lastIndexOf('}')
        return if (start in 0 until end) candidate.substring(start, end + 1) else candidate
    }

    fun parseGeminiResponseText(body: String): String? = runCatching {
        val root = Json.parseToJsonElement(body).jsonObject
        root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
    }.getOrNull()

    fun parseOpenAiResponseText(body: String): String? = runCatching {
        val root = Json.parseToJsonElement(body).jsonObject
        root["choices"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")
            ?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
    }.getOrNull()

    fun buildGeminiRequestBody(systemPrompt: String, userPrompt: String): String =
        buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", JsonArray(listOf(buildJsonObject { put("text", systemPrompt) })))
            })
            put("contents", JsonArray(listOf(buildJsonObject {
                put("role", "user")
                put("parts", JsonArray(listOf(buildJsonObject { put("text", userPrompt) })))
            })))
            put("generationConfig", buildJsonObject {
                put("responseMimeType", "application/json")
                put("temperature", 0.5)
            })
        }.toString()

    fun buildOpenAiRequestBody(model: String, systemPrompt: String, userPrompt: String): String =
        buildJsonObject {
            put("model", model)
            put("temperature", 0.5)
            put("messages", JsonArray(listOf(
                buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                },
                buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                },
            )))
        }.toString()

    fun extractValidatedSpec(rawModelText: String): AiDesignOutcome {
        val cleaned = extractJsonObject(rawModelText)
        val result = WidgetSpecValidator.parseAndValidate(cleaned)
        val valid = result.spec
        return if (result.isValid && valid != null) {
            AiDesignOutcome.ValidDesign(valid)
        } else {
            AiDesignOutcome.InvalidOutput(
                result.errors.ifEmpty {
                    listOf(ValidationIssue("root", "Model output could not be validated."))
                }
            )
        }
    }

    const val SYSTEM_SCHEMA_PROMPT: String = """
You are the WIDGET X JSON Widget Designer.
Return ONLY a single valid JSON object conforming strictly to schemaVersion 1 (no prose, no unknown keys).
Allowed top-level keys: schemaVersion (1), id (regex ^[a-zA-Z0-9._-]{1,64}$), name (1..60 chars),
category (one of: CLOCK_TIME, WEATHER, BATTERY, DEVICE_INFO, NETWORK, MUSIC, PRODUCTIVITY, FINANCE, PHOTO_PERSONAL, GAMING),
description, dimensions ({preset: SMALL|MEDIUM|LARGE|WIDE_COMPACT, columns: 1..5, rows: 1..5, cornerRadiusDp: 0..48, minWidthDp, minHeightDp}),
background ({type: SOLID|LINEAR_GRADIENT|GLASSMORPHIC|TRANSPARENT, primaryColorHex, secondaryColorHex, opacity: 0..1, gradientAngleDeg, glowColorHex, glowIntensity: 0..1}),
palette ({primaryHex, secondaryHex, accentHex, onSurfaceHex, onSurfaceMutedHex}),
typography ({displayFont: ORBITRON|RAJDHANI|SYSTEM_SANS|SYSTEM_MONO, bodyFont, baseSizeSp: 8..48}),
border ({enabled, colorHex, widthDp: 0..6, opacity: 0..1}),
padding ({horizontalDp: 0..40, verticalDp: 0..40}),
components (array of typed objects with discriminator "type": text, clock, battery, progress, icon, shape, image, weather, music, calendar, countdown, metric_tile, container),
defaultAction ({type: OPEN_APP|OPEN_ROUTE|OPEN_SYSTEM_SETTINGS|REFRESH_WIDGET, target}),
tags, isBuiltIn (false).
All colors MUST be #RRGGBB or #AARRGGBB hex strings.
Clock supports optional timeZoneId (valid IANA ID like Asia/Dhaka, UTC, Asia/Tokyo) and label.
Countdown requires targetIsoDate (YYYY-MM-DD) and label.
Allowed icons: bolt, battery, clock, wifi, cpu, memory, storage, music, weather, calendar, shield, gaming, spark, globe, heart.
Allowed routes: home, explore, create, ai_designer, my_widgets, settings.
Allowed bindings: NONE, TIME_24H, TIME_12H, TIME_SECONDS, DATE_FULL, DATE_SHORT, DAY_OF_WEEK, BATTERY_PERCENT, BATTERY_STATUS, BATTERY_TEMP, BATTERY_HEALTH, BATTERY_VOLTAGE, BATTERY_PLUG_TYPE, RAM_USED_PERCENT, RAM_SUMMARY, STORAGE_USED_PERCENT, STORAGE_SUMMARY, CPU_INFO, CPU_USAGE_PERCENT, SYSTEM_UPTIME, DEVICE_MODEL, ANDROID_VERSION, NETWORK_TYPE, NETWORK_STATUS, NETWORK_DOWN_SPEED, NETWORK_UP_SPEED, WEATHER_TEMP, WEATHER_FEELS_LIKE, WEATHER_CONDITION, WEATHER_HUMIDITY, WEATHER_WIND, WEATHER_HOURLY, WEATHER_FORECAST, MUSIC_TITLE, MUSIC_ARTIST, CALENDAR_NEXT_EVENT.
Never include code, URLs, or scripts.
"""
}
