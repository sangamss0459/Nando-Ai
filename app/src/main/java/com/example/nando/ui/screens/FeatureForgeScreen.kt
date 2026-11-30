package com.example.nando.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.aiengine.AiProviderId
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.features.CustomFeatureCategory
import com.example.nando.features.CustomFeatureDraft
import com.example.nando.features.NandoCustomFeature
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.NandoScreenHeader

@Composable
fun FeatureForgeScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit,
    onOpenInChat: (NandoCustomFeature) -> Unit,
    onOpenInVoiceHud: (NandoCustomFeature) -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.customFeatureState.collectAsStateWithLifecycle()

    var ideaInput by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingFeatureId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf(CustomFeatureDraft()) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importCustomFeaturesFromUri(it) }
    }

    LaunchedEffect(state.aiSuggestedDraft) {
        val suggested = state.aiSuggestedDraft ?: return@LaunchedEffect
        editingFeatureId = null
        draft = suggested
        showEditor = true
        viewModel.clearAiFeatureDraft()
    }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                NandoScreenHeader(
                    title = "Phase 4 Feature Forge",
                    subtitle = "${state.features.size} Custom Feature(s) • Upgrade Nando In-App",
                    badgeLabel = "PHASE 4 ACTIVE",
                    backTestTag = "feature_forge_back_button",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = "Import feature pack", tint = NandoColors.ElectricCyan)
                        }
                        if (state.features.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val json = viewModel.exportCustomFeaturesJson()
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "NANDO Custom Features Pack")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Export Nando Features JSON"))
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.IosShare, contentDescription = "Export custom features", tint = NandoColors.ElectricCyan)
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudPanel(
                        title = "AI Feature Builder",
                        trailingBadge = if (state.isDesigningWithAi) "DESIGNING..." else "IN-APP UPGRADE"
                    ) {
                        Text(
                            text = "Nando mein koi bhi naya feature add karein — AI se auto-design karwayein ya manual instructions banakar HUD aur Chat Studio mein pin karein.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = ideaInput,
                            onValueChange = { ideaInput = it },
                            label = { Text("New Feature Idea (e.g. 'Interview Mock Coach', 'Daily Study Planner')") },
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NandoColors.ElectricCyan,
                                unfocusedBorderColor = NandoColors.HudBorder,
                                focusedTextColor = NandoColors.TextPrimary,
                                unfocusedTextColor = NandoColors.TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("feature_idea_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.designCustomFeatureWithAi(ideaInput) },
                                enabled = !state.isDesigningWithAi,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NandoColors.ElectricCyan,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("feature_ai_design_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (state.isDesigningWithAi) "Designing..." else "AI Auto-Build")
                            }
                            OutlinedButton(
                                onClick = {
                                    editingFeatureId = null
                                    draft = CustomFeatureDraft()
                                    showEditor = true
                                },
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("feature_manual_add_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Manual Add", color = NandoColors.ElectricCyan)
                            }
                        }
                    }
                }

                if (state.features.isEmpty()) {
                    item {
                        HudPanel(title = "My Custom Nando Features", trailingBadge = "0 ADDED") {
                            Text(
                                text = "Abhi koi custom feature add nahi hai. Upar apna feature idea likhkar 'AI Auto-Build' ya 'Manual Add' dabaiye!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )
                        }
                    }
                } else {
                    items(state.features, key = { it.id }) { feature ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NandoColors.PanelSurface.copy(alpha = 0.9f),
                            border = BorderStroke(
                                1.dp,
                                if (feature.isEnabled) NandoColors.ElectricCyan.copy(alpha = 0.6f) else NandoColors.HudBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = feature.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NandoColors.TextPrimary
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            StatusBadge(
                                                label = feature.category.displayName,
                                                color = NandoColors.ElectricCyan
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = feature.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NandoColors.TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = feature.isEnabled,
                                        onCheckedChange = { enabled -> viewModel.requestToggleCustomFeature(feature, enabled) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NandoColors.DeepSpace,
                                            checkedTrackColor = NandoColors.ElectricCyan
                                        )
                                    )
                                }

                                if (feature.quickPrompts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        feature.quickPrompts.forEach { qp ->
                                            StatusBadge(label = qp, color = NandoColors.NeonAzure)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onOpenInChat(feature) },
                                        enabled = feature.isEnabled,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NandoColors.ElectricCyan,
                                            contentColor = NandoColors.DeepSpace
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Use in Chat")
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenInVoiceHud(feature) },
                                        enabled = feature.isEnabled,
                                        border = BorderStroke(1.dp, NandoColors.StatusOnline),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = null, tint = NandoColors.StatusOnline)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Use Voice", color = NandoColors.StatusOnline)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { viewModel.requestPinCustomFeatureToHud(feature) }) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "Pin to HUD",
                                            tint = if (feature.pinToHud) NandoColors.ElectricCyan else NandoColors.TextMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingFeatureId = feature.id
                                            draft = CustomFeatureDraft(
                                                name = feature.name,
                                                category = feature.category,
                                                description = feature.description,
                                                systemPrompt = feature.systemPrompt,
                                                quickPromptsRaw = feature.quickPrompts.joinToString(" | "),
                                                preferredProvider = feature.preferredProvider,
                                                speakRepliesAloud = feature.speakRepliesAloud,
                                                pinToHud = feature.pinToHud
                                            )
                                            showEditor = true
                                        }
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit feature", tint = NandoColors.ElectricCyan)
                                    }
                                    IconButton(onClick = { viewModel.requestDeleteCustomFeature(feature) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete feature", tint = NandoColors.StatusAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CustomFeatureEditorDialog(
            isEditing = editingFeatureId != null,
            initialDraft = draft,
            onDismiss = { showEditor = false },
            onSave = { finalDraft ->
                showEditor = false
                viewModel.requestSaveCustomFeature(editingFeatureId, finalDraft)
            }
        )
    }
}

@Composable
private fun CustomFeatureEditorDialog(
    isEditing: Boolean,
    initialDraft: CustomFeatureDraft,
    onDismiss: () -> Unit,
    onSave: (CustomFeatureDraft) -> Unit
) {
    var name by remember(initialDraft) { mutableStateOf(initialDraft.name) }
    var category by remember(initialDraft) { mutableStateOf(initialDraft.category) }
    var description by remember(initialDraft) { mutableStateOf(initialDraft.description) }
    var systemPrompt by remember(initialDraft) { mutableStateOf(initialDraft.systemPrompt) }
    var quickPromptsRaw by remember(initialDraft) { mutableStateOf(initialDraft.quickPromptsRaw) }
    var preferredProvider by remember(initialDraft) { mutableStateOf(initialDraft.preferredProvider) }
    var pinToHud by remember(initialDraft) { mutableStateOf(initialDraft.pinToHud) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NandoColors.PanelElevated,
        title = {
            Text(
                text = if (isEditing) "Edit Nando Feature" else "Create Nando Feature",
                color = NandoColors.ElectricCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Feature Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomFeatureCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text("AI Behavior Instructions (Prompt)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quickPromptsRaw,
                    onValueChange = { quickPromptsRaw = it },
                    label = { Text("Quick Starter Prompts (separate with |)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiProviderId.entries.forEach { provider ->
                        FilterChip(
                            selected = preferredProvider == provider,
                            onClick = { preferredProvider = provider },
                            label = { Text(provider.brainLabel) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pinToHud = !pinToHud },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = pinToHud,
                        onCheckedChange = { pinToHud = it },
                        colors = CheckboxDefaults.colors(checkedColor = NandoColors.ElectricCyan)
                    )
                    Text("Pin this feature on Home HUD", color = NandoColors.TextPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CustomFeatureDraft(
                            name = name,
                            category = category,
                            description = description,
                            systemPrompt = systemPrompt,
                            quickPromptsRaw = quickPromptsRaw,
                            preferredProvider = preferredProvider,
                            pinToHud = pinToHud
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NandoColors.ElectricCyan,
                    contentColor = NandoColors.DeepSpace
                )
            ) {
                Text("Save (Approval Required)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NandoColors.TextSecondary)
            }
        }
    )
}
