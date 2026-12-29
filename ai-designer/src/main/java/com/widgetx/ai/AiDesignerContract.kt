package com.widgetx.ai

import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.ValidationIssue
import com.widgetx.core.validation.WidgetSpecValidator

sealed interface AiDesignOutcome {
    data class ValidDesign(val spec: WidgetSpec) : AiDesignOutcome
    data class InvalidOutput(val issues: List<ValidationIssue>) : AiDesignOutcome
    data object NotConfigured : AiDesignOutcome
    data class NetworkError(val message: String) : AiDesignOutcome
}

/**
 * Contract for Phase 5 AI Widget Designer.
 * Every raw JSON response returned by an AI endpoint must pass WidgetSpecValidator
 * before entering the preview or Home Screen renderer.
 */
interface AiWidgetDesignerClient {
    suspend fun generate(prompt: String): AiDesignOutcome
    suspend fun modify(currentSpec: WidgetSpec, instruction: String): AiDesignOutcome
}

object AiResponseSanitizer {
    fun validateModelOutput(rawJson: String): AiDesignOutcome {
        val result = WidgetSpecValidator.parseAndValidate(rawJson)
        val valid = result.spec
        return if (result.isValid && valid != null) {
            AiDesignOutcome.ValidDesign(valid)
        } else {
            AiDesignOutcome.InvalidOutput(result.errors)
        }
    }
}
