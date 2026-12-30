package com.widgetx.library

import com.widgetx.core.validation.WidgetSpecValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInWidgetTemplatesTest {

    @Test
    fun `all 27 built-in templates have unique IDs and pass strict validation`() {
        val templates = BuiltInWidgetTemplates.all
        assertEquals(27, templates.size)
        val ids = templates.map { it.id }
        assertEquals("Duplicate template IDs found", ids.size, ids.toSet().size)

        templates.forEach { spec ->
            val result = WidgetSpecValidator.validate(spec)
            assertTrue(
                "Template '${spec.id}' failed validation: ${result.errors}",
                result.isValid,
            )
            // Also verify full JSON encode/decode round-trip (proves Glance/Room/Backup compatibility)
            val json = WidgetSpecValidator.encodeToJson(spec)
            val roundTrip = WidgetSpecValidator.parseAndValidate(json)
            assertTrue(
                "Template '${spec.id}' failed JSON round-trip: ${roundTrip.errors}",
                roundTrip.isValid,
            )
        }
    }
}
