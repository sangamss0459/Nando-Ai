package com.example.nando.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schema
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.codingstudio.CodingActionType
import com.example.nando.codingstudio.CodingLanguage
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.JetBrainsMonoFontFamily
import com.example.nando.designsystem.NandoColors
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.MarkdownMessageBody
import com.example.nando.ui.components.NandoScreenHeader

@Composable
fun CodingStudioScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val state by viewModel.codingState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingExportContent by remember { mutableStateOf("") }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importCodingFile(it) }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let { viewModel.writeCodingFileToUri(it, pendingExportContent) }
    }

    val activeFile = state.activeFile

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                NandoScreenHeader(
                    title = "Coding Studio",
                    subtitle = "${settings.activeBrain.brainLabel} • ${activeFile.language.displayName}",
                    badgeLabel = "PHASE 7 ACTIVE",
                    backTestTag = "coding_back_button",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { openDocLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = "Import source file", tint = NandoColors.ElectricCyan)
                        }
                        IconButton(
                            onClick = {
                                viewModel.requestExportCodingFile { suggested, content ->
                                    pendingExportContent = content
                                    createDocLauncher.launch(suggested)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = "Export file", tint = NandoColors.ElectricCyan)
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
                        title = "Workspace Files & Language",
                        trailingBadge = "${state.files.size} TAB(S)"
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.files.forEach { file ->
                                FilterChip(
                                    selected = file.id == activeFile.id,
                                    onClick = { viewModel.selectCodingFile(file.id) },
                                    label = { Text(file.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NandoColors.ElectricCyan.copy(alpha = 0.2f),
                                        selectedLabelColor = NandoColors.ElectricCyan
                                    )
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.createCodingFile(activeFile.language) },
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New File", color = NandoColors.ElectricCyan)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "15 Supported Languages",
                            style = MaterialTheme.typography.labelMedium,
                            color = NandoColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CodingLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = activeFile.language == lang,
                                    onClick = { viewModel.changeCodingLanguage(lang) },
                                    label = { Text(lang.displayName) }
                                )
                            }
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Code Buffer — ${activeFile.name}",
                        trailingBadge = activeFile.language.extension.uppercase()
                    ) {
                        OutlinedTextField(
                            value = activeFile.content,
                            onValueChange = viewModel::updateCodingFileContent,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = NandoColors.TextPrimary
                            ),
                            minLines = 7,
                            maxLines = 14,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NandoColors.ElectricCyan,
                                unfocusedBorderColor = NandoColors.HudBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coding_editor_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeFile.content))
                                    Toast.makeText(context, "Copied ${activeFile.name}", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Buffer", color = NandoColors.ElectricCyan)
                            }
                            if (state.files.size > 1) {
                                OutlinedButton(
                                    onClick = { viewModel.closeActiveCodingFile() },
                                    border = BorderStroke(1.dp, NandoColors.StatusWarning)
                                ) {
                                    Text("Close Tab", color = NandoColors.StatusWarning)
                                }
                            }
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "AI Architect & Code Assistant",
                        trailingBadge = if (state.isWorking) "WORKING..." else "READY"
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Build Feature" to "Write clean, complete production code for a useful feature.",
                                "Fix Bugs" to "Find and fix all bugs and edge cases in my current code.",
                                "Add Tests" to "Write comprehensive unit tests for the current code.",
                                "Explain Logic" to "Explain what this code does step-by-step in simple language."
                            ).forEach { (chipLabel, chipPrompt) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.updateCodingPrompt(chipPrompt) },
                                    label = { Text(chipLabel) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.promptInput,
                            onValueChange = viewModel::updateCodingPrompt,
                            placeholder = {
                                Text("Describe feature, bug, or architecture requirement...", color = NandoColors.TextMuted)
                            },
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NandoColors.ElectricCyan,
                                unfocusedBorderColor = NandoColors.HudBorder,
                                focusedTextColor = NandoColors.TextPrimary,
                                unfocusedTextColor = NandoColors.TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coding_prompt_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.runCodingAction(CodingActionType.ARCHITECTURE_PLAN) },
                                enabled = !state.isWorking,
                                colors = ButtonDefaults.buttonColors(containerColor = NandoColors.ElectricCyan, contentColor = NandoColors.DeepSpace),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Schema, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Plan")
                            }
                            Button(
                                onClick = { viewModel.runCodingAction(CodingActionType.GENERATE_CODE) },
                                enabled = !state.isWorking,
                                colors = ButtonDefaults.buttonColors(containerColor = NandoColors.NeonAzure, contentColor = NandoColors.DeepSpace),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Generate")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.runCodingAction(CodingActionType.REVIEW_REFACTOR) },
                                enabled = !state.isWorking,
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Review", color = NandoColors.ElectricCyan)
                            }
                            OutlinedButton(
                                onClick = { viewModel.runCodingAction(CodingActionType.DRY_RUN_TRACE) },
                                enabled = !state.isWorking,
                                border = BorderStroke(1.dp, NandoColors.StatusWarning),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NandoColors.StatusWarning)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Dry-Run", color = NandoColors.StatusWarning)
                            }
                        }
                    }
                }

                if (state.outputMarkdown.isNotBlank()) {
                    item {
                        HudPanel(
                            title = state.lastAction?.label ?: "AI Output",
                            trailingBadge = "RENDERED"
                        ) {
                            MarkdownMessageBody(text = state.outputMarkdown, isError = false)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.requestApplyCodingOutputToEditor() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NandoColors.StatusOnline,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Apply Code Block to ${activeFile.name}")
                            }
                        }
                    }
                }
            }
        }
    }
}
