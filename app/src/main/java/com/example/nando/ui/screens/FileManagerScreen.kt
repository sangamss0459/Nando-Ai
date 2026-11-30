package com.example.nando.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.filemanager.WorkspaceFileHelpers
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.MarkdownMessageBody
import com.example.nando.ui.components.NandoScreenHeader

@Composable
fun FileManagerScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.fileManagerState.collectAsStateWithLifecycle()
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var noteName by remember { mutableStateOf("nando_note.md") }
    var noteContent by remember { mutableStateOf("") }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingZipBytes by remember { mutableStateOf<ByteArray?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importFileManagerDocument(it) }
    }

    val createTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val bytes = pendingExportBytes
        pendingExportBytes = null
        if (uri != null && bytes != null) {
            viewModel.writeFileManagerBytes(uri, bytes, "Document exported via Android SAF.")
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val bytes = pendingZipBytes
        pendingZipBytes = null
        if (uri != null && bytes != null) {
            viewModel.writeFileManagerBytes(uri, bytes, "ZIP archive created and saved successfully.")
        }
    }

    val activeDoc = state.activeDocument

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                NandoScreenHeader(
                    title = "File & ZIP Manager",
                    subtitle = "${state.documents.size} workspace file(s) • SAF Zero-Permission",
                    badgeLabel = "PHASE 10 ACTIVE",
                    backTestTag = "file_manager_back_button",
                    onBack = onBack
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
                    HudPanel(title = "SAF Workspace Actions", trailingBadge = "APPROVAL GATE") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NandoColors.ElectricCyan,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("files_import_button")
                            ) {
                                Icon(Icons.Filled.FileOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Import")
                            }
                            OutlinedButton(
                                onClick = {
                                    noteName = "note_${state.documents.size + 1}.md"
                                    noteContent = ""
                                    showCreateNoteDialog = true
                                },
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("files_new_note_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Note", color = NandoColors.ElectricCyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                viewModel.requestPackageZipArchive { suggestedName, bytes ->
                                    pendingZipBytes = bytes
                                    createZipLauncher.launch(suggestedName)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NandoColors.NeonAzure,
                                contentColor = NandoColors.DeepSpace
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("files_create_zip_button")
                        ) {
                            Icon(Icons.Filled.Archive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            val checkedCount = state.documents.count { it.isSelectedForZip }
                            Text("Export $checkedCount Checked File(s) as ZIP")
                        }
                    }
                }

                items(state.documents, key = { it.id }) { doc ->
                    val isSelected = activeDoc?.id == doc.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) NandoColors.PanelElevated else NandoColors.PanelSurface.copy(alpha = 0.85f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) NandoColors.ElectricCyan else NandoColors.HudBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectFileManagerDocument(doc.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = doc.isSelectedForZip,
                                onCheckedChange = { viewModel.toggleFileZipSelection(doc.id) },
                                colors = CheckboxDefaults.colors(checkedColor = NandoColors.ElectricCyan)
                            )
                            Icon(Icons.Filled.Description, contentDescription = null, tint = NandoColors.ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NandoColors.TextPrimary
                                )
                                Text(
                                    text = "${WorkspaceFileHelpers.formatFileSize(doc.sizeBytes)} • ${doc.mimeType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NandoColors.TextSecondary
                                )
                            }
                            if (doc.isImportedFromSaf) {
                                StatusBadge(label = "SAF", color = NandoColors.StatusOnline)
                            }
                            IconButton(
                                onClick = { viewModel.requestDeleteFileManagerDocument(doc) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove from workspace", tint = NandoColors.StatusAlert)
                            }
                        }
                    }
                }

                if (activeDoc != null) {
                    item {
                        HudPanel(title = "Preview — ${activeDoc.displayName}", trailingBadge = "INSPECT") {
                            Text(
                                text = activeDoc.textContent.take(1500),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                ),
                                color = NandoColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.requestSummarizeFileManagerDocument(activeDoc) },
                                    enabled = !state.isSummarizing,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NandoColors.ElectricCyan,
                                        contentColor = NandoColors.DeepSpace
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (state.isSummarizing) "Summarizing..." else "AI Summary")
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.requestExportFileManagerDocument { name, content ->
                                            pendingExportBytes = content.toByteArray(Charsets.UTF_8)
                                            createTextLauncher.launch(name)
                                        }
                                    },
                                    border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, tint = NandoColors.ElectricCyan)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Export", color = NandoColors.ElectricCyan)
                                }
                            }
                        }
                    }
                }

                if (state.summaryMarkdown.isNotBlank()) {
                    item {
                        HudPanel(title = "AI Document Summary", trailingBadge = "GEMINI") {
                            MarkdownMessageBody(text = state.summaryMarkdown, isError = false)
                        }
                    }
                }
            }
        }
    }

    if (showCreateNoteDialog) {
        AlertDialog(
            onDismissRequest = { showCreateNoteDialog = false },
            containerColor = NandoColors.PanelElevated,
            title = { Text("Create Workspace File", color = NandoColors.ElectricCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteName,
                        onValueChange = { noteName = it },
                        label = { Text("Filename (e.g., notes.md, script.py)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteContent,
                        onValueChange = { noteContent = it },
                        label = { Text("Content") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateNoteDialog = false
                        viewModel.requestCreateFileManagerNote(noteName, noteContent)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NandoColors.ElectricCyan,
                        contentColor = NandoColors.DeepSpace
                    )
                ) {
                    Text("Review & Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateNoteDialog = false }) {
                    Text("Cancel", color = NandoColors.TextSecondary)
                }
            }
        )
    }
}
