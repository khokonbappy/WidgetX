package com.widgetx.core.backup

import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLibraryBackupTest {

    @Test
    fun `bundle round-trips valid widgets and favorites`() {
        val spec = WidgetSpec(
            id = "rig_01",
            name = "Apex Rig",
            category = WidgetCategory.GAMING,
            components = listOf(WidgetComponent.Clock(id = "clk_1")),
        )
        val bundle = WidgetXBackupBundle(
            exportedAtMillis = 123456L,
            favoriteTemplateIds = listOf("tpl_neon_clock"),
            widgets = listOf(BackupWidgetEntry(spec = spec, collectionName = "Gaming Setup", isFavorite = true)),
        )

        val encoded = WidgetLibraryBackup.encodeBundle(bundle)
        val report = WidgetLibraryBackup.decodeAndValidateBundle(encoded)

        assertNull(report.errorMessage)
        assertEquals(1, report.validWidgets.size)
        assertEquals(0, report.rejectedCount)
        assertEquals("Gaming Setup", report.validWidgets.first().collectionName)
        assertTrue("tpl_neon_clock" in report.favoriteTemplateIds)
    }

    @Test
    fun `restore rejects malicious entry while keeping valid entry`() {
        val good = WidgetSpec(
            id = "good_01",
            name = "Good",
            category = WidgetCategory.BATTERY,
            components = listOf(WidgetComponent.BatteryIndicator(id = "b1")),
        )
        val bad = WidgetSpec(
            id = "bad_01",
            name = "Bad",
            category = WidgetCategory.GAMING,
            components = listOf(WidgetComponent.Text(id = "t1", colorHex = "javascript:alert(1)")),
        )
        val bundle = WidgetXBackupBundle(
            widgets = listOf(BackupWidgetEntry(good), BackupWidgetEntry(bad)),
        )

        val encoded = WidgetLibraryBackup.encodeBundle(bundle)
        val report = WidgetLibraryBackup.decodeAndValidateBundle(encoded)

        assertEquals(1, report.validWidgets.size)
        assertEquals(1, report.rejectedCount)
        assertEquals("good_01", report.validWidgets.first().spec.id)
    }

    @Test
    fun `single spec import validates strictly`() {
        val spec = WidgetSpec(
            id = "single_01",
            name = "Single",
            category = WidgetCategory.CLOCK_TIME,
            components = listOf(WidgetComponent.Clock(id = "c1")),
        )
        val exported = WidgetLibraryBackup.exportSingleSpec(spec)
        assertNotNull(WidgetLibraryBackup.importSingleSpec(exported))
        assertNull(WidgetLibraryBackup.importSingleSpec("{invalid"))
    }
}
