package com.example.nando.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.memory.MemoryCategory
import com.example.nando.memory.MemoryRecord
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.NandoScreenHeader
import kotlinx.coroutines.launch

@Composable
fun MemoryCenterScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val memoryState by viewModel.memoryState.collectAsStateWithLifecycle()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<MemoryRecord?>(null) }
    var draftCategory by remember { mutableStateOf(MemoryCategory.LONG_TERM) }
    var draftTitle by remember { mutableStateOf("") }
    var draftSummary by remember { mutableStateOf("") }

    LaunchedEffect(memoryState.suggestedDraft) {
        val suggested = memoryState.suggestedDraft ?: return@LaunchedEffect
        editingRecord = null
        draftCategory = suggested.category
        draftTitle = suggested.title
        draftSummary = suggested.summary
        showEditorDialog = true
        viewModel.clearSuggestedMemoryDraft()
    }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                NandoScreenHeader(
                    title = "5-Tier Memory Center",
                    subtitle = "${memoryState.allRecords.size} stored • Secret-guarded",
                    badgeLabel = "PHASE 6 ACTIVE",
                    backTestTag = "memory_back_button",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val json = viewModel.exportMemoriesJson()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "NANDO Memory Export")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export Nando Memories JSON"))
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("memory_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.IosShare,
                                contentDescription = "Export memories JSON",
                                tint = NandoColors.ElectricCyan
                            )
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
                        title = "Consent & Privacy Controls",
                        trailingBadge = if (settings.memoryPaused) "PAUSED" else "ACTIVE",
                        accentColor = if (settings.memoryPaused) NandoColors.StatusWarning else NandoColors.StatusOnline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pause Memory Saving",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NandoColors.TextPrimary
                                )
                                Text(
                                    text = "API keys, passwords, and tokens are always blocked automatically. Every save/edit/delete requires 'May I proceed?'.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NandoColors.TextSecondary
                                )
                            }
                            Switch(
                                checked = settings.memoryPaused,
                                onCheckedChange = viewModel::setMemoryPaused,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NandoColors.DeepSpace,
                                    checkedTrackColor = NandoColors.StatusWarning
                                ),
                                modifier = Modifier.testTag("memory_pause_switch")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingRecord = null
                                    draftCategory = memoryState.selectedCategory ?: MemoryCategory.LONG_TERM
                                    draftTitle = ""
                                    draftSummary = ""
                                    showEditorDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NandoColors.ElectricCyan,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("memory_add_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Memory")
                            }
                            OutlinedButton(
                                onClick = { viewModel.suggestMemoryFromVoiceContext() },
                                enabled = !memoryState.isSuggesting,
                                border = BorderStroke(1.dp, NandoColors.NeonAzure),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("memory_suggest_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NandoColors.NeonAzure)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (memoryState.isSuggesting) "Extracting..." else "AI Suggest",
                                    color = NandoColors.NeonAzure
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = memoryState.searchQuery,
                        onValueChange = viewModel::updateMemorySearch,
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = NandoColors.ElectricCyan)
                        },
                        placeholder = {
                            Text("Search memories across all 5 tiers...", color = NandoColors.TextMuted)
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NandoColors.ElectricCyan,
                            unfocusedBorderColor = NandoColors.HudBorder,
                            focusedTextColor = NandoColors.TextPrimary,
                            unfocusedTextColor = NandoColors.TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = memoryState.selectedCategory == null,
                            onClick = { viewModel.selectMemoryCategory(null) },
                            label = { Text("All (${memoryState.allRecords.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NandoColors.ElectricCyan.copy(alpha = 0.22f),
                                selectedLabelColor = NandoColors.ElectricCyan
                            )
                        )
                        MemoryCategory.entries.forEach { cat ->
                            val count = memoryState.allRecords.count { it.category == cat }
                            FilterChip(
                                selected = memoryState.selectedCategory == cat,
                                onClick = { viewModel.selectMemoryCategory(cat) },
                                label = { Text("${cat.displayName.removeSuffix(" Memory")} ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NandoColors.ElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NandoColors.ElectricCyan
                                )
                            )
                        }
                    }
                }

                if (memoryState.filteredRecords.isEmpty()) {
                    item {
                        HudPanel(title = "No Memories Found", trailingBadge = "EMPTY") {
                            Text(
                                text = "Tap 'Add Memory' to store preferences, project rules, or reference notes with your explicit approval.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )
                        }
                    }
                } else {
                    items(memoryState.filteredRecords, key = { it.id }) { record ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NandoColors.PanelSurface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, NandoColors.HudBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = record.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NandoColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusBadge(
                                        label = record.category.displayName.removeSuffix(" Memory"),
                                        color = NandoColors.ElectricCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = record.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NandoColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            editingRecord = record
                                            draftCategory = record.category
                                            draftTitle = record.title
                                            draftSummary = record.summary
                                            showEditorDialog = true
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit memory", tint = NandoColors.ElectricCyan)
                                    }
                                    IconButton(
                                        onClick = { viewModel.requestDeleteMemory(record) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = NandoColors.StatusAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            containerColor = NandoColors.PanelElevated,
            title = {
                Text(
                    text = if (editingRecord == null) "Propose Memory Save" else "Edit Memory",
                    color = NandoColors.ElectricCyan
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MemoryCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = draftCategory == cat,
                                onClick = { draftCategory = cat },
                                label = { Text(cat.displayName.removeSuffix(" Memory")) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Memory Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftSummary,
                        onValueChange = { draftSummary = it },
                        label = { Text("Memory Details (No secrets/keys)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditorDialog = false
                        val existing = editingRecord
                        if (existing == null) {
                            viewModel.requestSaveNewMemory(draftCategory, draftTitle, draftSummary)
                        } else {
                            viewModel.requestUpdateMemory(existing, draftCategory, draftTitle, draftSummary)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NandoColors.ElectricCyan,
                        contentColor = NandoColors.DeepSpace
                    )
                ) {
                    Text("Review & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) {
                    Text("Cancel", color = NandoColors.TextSecondary)
                }
            }
        )
    }
}
