package com.widgetx.core.backup

import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.WidgetSpecValidator
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupWidgetEntry(
    val spec: WidgetSpec,
    val collectionName: String = "Default",
    val isFavorite: Boolean = false,
)

@Serializable
data class WidgetXBackupBundle(
    val backupVersion: Int = CURRENT_BACKUP_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val favoriteTemplateIds: List<String> = emptyList(),
    val widgets: List<BackupWidgetEntry> = emptyList(),
) {
    companion object {
        const val CURRENT_BACKUP_VERSION = 1
    }
}

data class RestoreReport(
    val validWidgets: List<BackupWidgetEntry>,
    val rejectedCount: Int,
    val favoriteTemplateIds: Set<String>,
    val errorMessage: String? = null,
)

/**
 * Pure Kotlin serializer & strict validator for WIDGET X Backup/Restore and Import/Export.
 * Every restored/imported WidgetSpec passes WidgetSpecValidator before touching Room.
 */
object WidgetLibraryBackup {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        classDiscriminator = "type"
    }

    fun encodeBundle(bundle: WidgetXBackupBundle): String =
        json.encodeToString(WidgetXBackupBundle.serializer(), bundle)

    fun decodeAndValidateBundle(rawJson: String): RestoreReport {
        if (rawJson.length > 2_000_000) {
            return RestoreReport(
                validWidgets = emptyList(),
                rejectedCount = 0,
                favoriteTemplateIds = emptySet(),
                errorMessage = "Backup file exceeds 2 MB safety limit.",
            )
        }
        val parsed = try {
            json.decodeFromString(WidgetXBackupBundle.serializer(), rawJson)
        } catch (e: Exception) {
            return RestoreReport(
                validWidgets = emptyList(),
                rejectedCount = 0,
                favoriteTemplateIds = emptySet(),
                errorMessage = "Invalid backup JSON: ${e.message}",
            )
        }
        if (parsed.backupVersion !in 1..WidgetXBackupBundle.CURRENT_BACKUP_VERSION) {
            return RestoreReport(
                validWidgets = emptyList(),
                rejectedCount = 0,
                favoriteTemplateIds = emptySet(),
                errorMessage = "Unsupported backup version ${parsed.backupVersion}.",
            )
        }

        val valid = mutableListOf<BackupWidgetEntry>()
        var rejected = 0
        parsed.widgets.forEach { entry ->
            val validation = WidgetSpecValidator.validate(entry.spec)
            val checked = validation.spec
            if (validation.isValid && checked != null) {
                valid += entry.copy(
                    spec = checked,
                    collectionName = entry.collectionName.trim().ifEmpty { "Default" }.take(32),
                )
            } else {
                rejected++
            }
        }

        return RestoreReport(
            validWidgets = valid,
            rejectedCount = rejected,
            favoriteTemplateIds = parsed.favoriteTemplateIds.filter { it.isNotBlank() && it.length <= 64 }.toSet(),
        )
    }

    fun exportSingleSpec(spec: WidgetSpec): String =
        WidgetSpecValidator.encodeToJson(spec)

    fun importSingleSpec(rawJson: String): WidgetSpec? =
        WidgetSpecValidator.parseAndValidate(rawJson).spec
}
