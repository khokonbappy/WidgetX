package com.widgetx.core.validation

import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType
import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetSpec
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSpecValidatorTest {

    @Test
    fun `valid spec passes validation and round-trips JSON`() {
        val spec = WidgetSpec(
            id = "cyber_clock_01",
            name = "Neon Pulse Clock",
            category = WidgetCategory.CLOCK_TIME,
            description = "Futuristic digital clock with live battery bar",
            components = listOf(
                WidgetComponent.Clock(id = "clk_main", use24Hour = true, showDate = true),
                WidgetComponent.ProgressBar(
                    id = "bat_bar",
                    label = "PWR",
                    binding = WidgetDataBinding.BATTERY_PERCENT,
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "home"),
        )

        val encoded = WidgetSpecValidator.encodeToJson(spec)
        val result = WidgetSpecValidator.parseAndValidate(encoded)

        assertTrue("Expected valid spec, got: ${result.errors}", result.isValid)
        assertNotNull(result.spec)
    }

    @Test
    fun `invalid hex color is rejected`() {
        val spec = WidgetSpec(
            id = "bad_color",
            name = "Bad Color",
            category = WidgetCategory.GAMING,
            components = listOf(
                WidgetComponent.Text(id = "t1", text = "Hello", colorHex = "javascript:alert(1)")
            ),
        )

        val result = WidgetSpecValidator.validate(spec)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.path.contains("colorHex") })
    }

    @Test
    fun `unsupported route and unsafe image URI are rejected`() {
        val spec = WidgetSpec(
            id = "unsafe_widget",
            name = "Unsafe",
            category = WidgetCategory.PHOTO_PERSONAL,
            components = listOf(
                WidgetComponent.Image(id = "img1", uri = "https://evil.example/payload.png"),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "shell_exec"),
        )

        val result = WidgetSpecValidator.validate(spec)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.path.contains("uri") })
        assertTrue(result.errors.any { it.path.contains("defaultAction") })
    }

    @Test
    fun `excessive nesting depth is rejected`() {
        var nested: WidgetComponent = WidgetComponent.Text(id = "leaf", text = "Deep")
        repeat(6) { idx ->
            nested = WidgetComponent.Container(id = "c_$idx", children = listOf(nested))
        }
        val spec = WidgetSpec(
            id = "deep_nested",
            name = "Deep",
            category = WidgetCategory.DEVICE_INFO,
            components = listOf(nested),
        )

        val result = WidgetSpecValidator.validate(spec)
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.message.contains("nesting depth") })
    }
}
