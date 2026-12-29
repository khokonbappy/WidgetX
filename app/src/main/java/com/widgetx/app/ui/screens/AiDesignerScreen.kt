package com.widgetx.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.widgetx.ai.AiConfig
import com.widgetx.ai.AiDesignOutcome
import com.widgetx.ai.AiWidgetDesignerClient
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.preview.WidgetPreviewRenderer
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.core.validation.ValidationResult
import com.widgetx.core.validation.WidgetSpecValidator
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.library.BuiltInWidgetTemplates
import kotlinx.coroutines.launch

private val EXAMPLE_PROMPTS = listOf(
    "Create a futuristic blue neon digital clock.",
    "Create a purple cyberpunk battery widget.",
    "Design a minimal transparent weather widget.",
    "Create a premium gaming HUD with RAM and storage.",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiDesignerScreen(
    runtimeData: WidgetRuntimeData,
    aiConfig: AiConfig,
    aiClient: AiWidgetDesignerClient,
    onOpenSettings: () -> Unit,
    onEditInBuilder: (WidgetSpec) -> Unit,
    onSaveSpec: (WidgetSpec) -> Unit,
    onPinSpec: (WidgetSpec) -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    val scope = rememberCoroutineScope()

    var prompt by remember { mutableStateOf("") }
    var modifyInstruction by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var lastOutcome by remember { mutableStateOf<AiDesignOutcome?>(null) }
    var currentSpec by remember { mutableStateOf<WidgetSpec?>(null) }

    var showSandbox by remember { mutableStateOf(false) }
    var jsonInput by remember {
        mutableStateOf(WidgetSpecValidator.encodeToJson(BuiltInWidgetTemplates.all.first()))
    }
    var sandboxResult by remember { mutableStateOf<ValidationResult?>(null) }

    fun runGenerate(text: String) {
        if (isLoading) return
        scope.launch {
            isLoading = true
            val outcome = aiClient.generate(text)
            lastOutcome = outcome
            if (outcome is AiDesignOutcome.ValidDesign) {
                currentSpec = outcome.spec
                jsonInput = WidgetSpecValidator.encodeToJson(outcome.spec)
            }
            isLoading = false
        }
    }

    fun runModify(base: WidgetSpec, instruction: String) {
        if (isLoading) return
        scope.launch {
            isLoading = true
            val outcome = aiClient.modify(base, instruction)
            lastOutcome = outcome
            if (outcome is AiDesignOutcome.ValidDesign) {
                currentSpec = outcome.spec
                jsonInput = WidgetSpecValidator.encodeToJson(outcome.spec)
                modifyInstruction = ""
            }
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CyberSectionHeader(
                title = "AI Widget Designer",
                subtitle = "${aiConfig.provider.label} · ${aiConfig.model}",
                trailing = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Configure AI",
                            tint = colors.accentPrimary,
                        )
                    }
                },
            )
        }

        item {
            GlassCard(
                borderColor = if (aiConfig.hasApiKey) colors.statusGood.copy(alpha = 0.5f)
                else colors.statusWarn.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeonBadge(
                        label = if (aiConfig.hasApiKey) "Keystore Ready ${aiConfig.maskedKeyHint}" else "API Key Required",
                        accent = if (aiConfig.hasApiKey) colors.statusGood else colors.statusWarn,
                    )
                    if (!aiConfig.hasApiKey) {
                        Text(
                            text = "Configure",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentPrimary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (aiConfig.hasApiKey) {
                        "API key is encrypted in AndroidKeyStore (AES-256-GCM). Every AI output is strictly validated before rendering."
                    } else {
                        "No API key stored. Open Settings to configure Gemini or an OpenAI-compatible key securely in AndroidKeyStore. No keys are hardcoded."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                if (!aiConfig.hasApiKey) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Open AI Settings")
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Describe Your Widget", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("e.g. Futuristic cyan digital clock with battery bar") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EXAMPLE_PROMPTS.forEach { sample ->
                        FilterChip(
                            selected = prompt == sample,
                            onClick = { prompt = sample },
                            label = { Text(sample.take(28) + "…") },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CyberPrimaryButton(
                        label = if (isLoading) "Generating…" else "Generate",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { runGenerate(prompt) },
                        modifier = Modifier.weight(1f),
                    )
                    if (currentSpec != null) {
                        OutlinedButton(
                            enabled = !isLoading,
                            onClick = { runGenerate(prompt) },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (isLoading) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Contacting ${aiConfig.provider.label} & validating JSON…", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
        }

        // Error / status feedback
        lastOutcome?.let { outcome ->
            if (outcome !is AiDesignOutcome.ValidDesign) {
                item {
                    GlassCard(borderColor = colors.statusError.copy(alpha = 0.6f)) {
                        when (outcome) {
                            AiDesignOutcome.NotConfigured -> {
                                NeonBadge("Not Configured", accent = colors.statusWarn)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Add your API key in Settings before generating designs.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }

                            is AiDesignOutcome.NetworkError -> {
                                NeonBadge("Request Failed", accent = colors.statusError)
                                Spacer(Modifier.height(6.dp))
                                Text(outcome.message, style = MaterialTheme.typography.bodyMedium, color = colors.statusError)
                            }

                            is AiDesignOutcome.InvalidOutput -> {
                                NeonBadge("Rejected (${outcome.issues.size} issues)", accent = colors.statusError)
                                Spacer(Modifier.height(6.dp))
                                outcome.issues.take(5).forEach { issue ->
                                    Text(
                                        text = "• ${issue.path}: ${issue.message}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.statusError,
                                    )
                                }
                            }

                            is AiDesignOutcome.ValidDesign -> Unit
                        }
                    }
                }
            }
        }

        // Generated preview + actions + Modify with Prompt
        currentSpec?.let { spec ->
            item {
                GlassCard(borderColor = colors.statusGood.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NeonBadge("Validated Design", accent = colors.statusGood)
                        Text(spec.dimensions.preset.label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    WidgetPreviewRenderer(
                        spec = spec,
                        runtimeData = runtimeData,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onEditInBuilder(spec) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("  Edit")
                        }
                        CyberPrimaryButton(
                            label = "Save",
                            icon = Icons.Rounded.Save,
                            onClick = { onSaveSpec(spec) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onPinSpec(spec) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Add to Home Screen")
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = modifyInstruction,
                        onValueChange = { modifyInstruction = it },
                        label = { Text("Modify with Prompt") },
                        placeholder = { Text("e.g. Change accent to violet and add RAM bar") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        enabled = !isLoading && modifyInstruction.isNotBlank(),
                        onClick = { runModify(spec, modifyInstruction) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Apply AI Modification")
                    }
                }
            }
        }

        // Collapsible JSON Validator Sandbox
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Manual JSON Validator Sandbox", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    FilterChip(
                        selected = showSandbox,
                        onClick = { showSandbox = !showSandbox },
                        label = { Text(if (showSandbox) "Hide" else "Open") },
                    )
                }
                if (showSandbox) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    CyberPrimaryButton(
                        label = "Validate & Load Preview",
                        icon = Icons.Rounded.VerifiedUser,
                        onClick = {
                            val res = WidgetSpecValidator.parseAndValidate(jsonInput)
                            sandboxResult = res
                            res.spec?.let { currentSpec = it }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    sandboxResult?.let { result ->
                        Spacer(Modifier.height(8.dp))
                        if (result.isValid) {
                            Text("Valid WidgetSpec loaded above.", style = MaterialTheme.typography.bodyMedium, color = colors.statusGood)
                        } else {
                            result.errors.take(4).forEach { issue ->
                                Text(
                                    text = "• ${issue.path}: ${issue.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.statusError,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
