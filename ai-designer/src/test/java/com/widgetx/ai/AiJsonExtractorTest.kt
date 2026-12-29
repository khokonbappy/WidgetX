package com.widgetx.ai

import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.WidgetSpecValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiJsonExtractorTest {

    @Test
    fun `extracts and validates markdown fenced JSON`() {
        val spec = WidgetSpec(
            id = "ai_neon_clock",
            name = "AI Neon Clock",
            category = WidgetCategory.CLOCK_TIME,
            components = listOf(WidgetComponent.Clock(id = "c1")),
        )
        val fenced = "Here is your design:\n```json\n${WidgetSpecValidator.encodeToJson(spec)}\n```"

        val outcome = AiJsonExtractor.extractValidatedSpec(fenced)
        assertTrue("Expected ValidDesign, got $outcome", outcome is AiDesignOutcome.ValidDesign)
        assertEquals("ai_neon_clock", (outcome as AiDesignOutcome.ValidDesign).spec.id)
    }

    @Test
    fun `rejects malicious color and unknown keys`() {
        val bad = """{"schemaVersion":1,"id":"x1","name":"Bad","category":"GAMING","evilField":true,"background":{"primaryColorHex":"javascript:void(0)"}}"""
        val outcome = AiJsonExtractor.extractValidatedSpec(bad)
        assertTrue("Expected InvalidOutput, got $outcome", outcome is AiDesignOutcome.InvalidOutput)
        assertTrue((outcome as AiDesignOutcome.InvalidOutput).issues.isNotEmpty())
    }

    @Test
    fun `parses Gemini and OpenAI response envelopes`() {
        val geminiEnvelope = """
            {"candidates":[{"content":{"parts":[{"text":"{\"ok\":true}"}]}}]}
        """.trimIndent()
        val openAiEnvelope = """
            {"choices":[{"message":{"content":"{\"ok\":true}"}}]}
        """.trimIndent()

        assertEquals("{\"ok\":true}", AiJsonExtractor.parseGeminiResponseText(geminiEnvelope))
        assertEquals("{\"ok\":true}", AiJsonExtractor.parseOpenAiResponseText(openAiEnvelope))
    }

    @Test
    fun `non-json response yields InvalidOutput`() {
        val outcome = AiJsonExtractor.extractValidatedSpec("Sorry, I cannot help with that.")
        assertTrue(outcome is AiDesignOutcome.InvalidOutput)
    }
}
