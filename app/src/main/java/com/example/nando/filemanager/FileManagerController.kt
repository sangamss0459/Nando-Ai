package com.example.nando.filemanager

import android.content.Context
import android.net.Uri
import com.example.nando.aiengine.AiBrainPrompt
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.MultiBrainRegistryManager
import com.example.nando.chat.ChatAttachmentLoader
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FileManagerUiState(
    val documents: List<WorkspaceDocument> = listOf(
        WorkspaceDocument(
            displayName = "nando_readme.md",
            mimeType = "text/markdown",
            sizeBytes = 212L,
            textContent = "# NANDO Workspace\n\nImport permitted files via Android SAF, summarize documents with AI, create notes, or bundle selected files into a ZIP archive.",
            isImportedFromSaf = false
        )
    ),
    val selectedDocId: String? = null,
    val summaryMarkdown: String = "",
    val isSummarizing: Boolean = false
) {
    val activeDocument: WorkspaceDocument?
        get() = documents.firstOrNull { it.id == selectedDocId } ?: documents.firstOrNull()
}

class FileManagerController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val _state = MutableStateFlow(FileManagerUiState())
    val state: StateFlow<FileManagerUiState> = _state.asStateFlow()

    private var summaryJob: Job? = null

    fun selectDocument(docId: String) {
        _state.update { it.copy(selectedDocId = docId) }
    }

    fun toggleZipSelection(docId: String) {
        _state.update { current ->
            current.copy(
                documents = current.documents.map { doc ->
                    if (doc.id == docId) doc.copy(isSelectedForZip = !doc.isSelectedForZip) else doc
                }
            )
        }
    }

    fun importSafDocument(uri: Uri) {
        scope.launch {
            val meta = ChatAttachmentLoader.inspectUri(context, uri, forceImage = false)
            if (meta == null) {
                onStatusNotice("Unable to read selected file.")
                return@launch
            }
            val text = meta.textExtract
                ?: "[Binary/Media metadata] Name: ${meta.displayName}, Type: ${meta.mimeType}, Size: ${meta.sizeBytes} bytes"
            val doc = WorkspaceDocument(
                displayName = meta.displayName,
                mimeType = meta.mimeType,
                sizeBytes = meta.sizeBytes.coerceAtLeast(text.length.toLong()),
                textContent = text,
                isImportedFromSaf = true
            )
            _state.update { current ->
                current.copy(
                    documents = listOf(doc) + current.documents,
                    selectedDocId = doc.id
                )
            }
            onStatusNotice("Imported ${doc.displayName} into workspace.")
        }
    }

    fun requestCreateNote(fileName: String, content: String) {
        val cleanName = fileName.trim().ifBlank { "note_${System.currentTimeMillis()}.md" }
        val cleanContent = content.trim()
        if (cleanContent.isEmpty()) {
            onStatusNotice("Enter file content before saving.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Create Workspace File",
                whatToDo = "Create \"$cleanName\" in Nando's File Manager workspace.",
                whyToDo = "You tapped Create Note / Code File.",
                requiredPermissions = "In-memory workspace (zero external storage permissions).",
                potentialChanges = "Adds \"$cleanName\" (${cleanContent.length} chars) to workspace list.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    val doc = WorkspaceDocument(
                        displayName = cleanName,
                        mimeType = if (cleanName.endsWith(".md")) "text/markdown" else "text/plain",
                        sizeBytes = cleanContent.toByteArray(Charsets.UTF_8).size.toLong(),
                        textContent = cleanContent,
                        isImportedFromSaf = false
                    )
                    _state.update { current ->
                        current.copy(
                            documents = listOf(doc) + current.documents,
                            selectedDocId = doc.id
                        )
                    }
                    onStatusNotice("Created $cleanName.")
                }
            )
        )
    }

    fun requestDeleteDocument(doc: WorkspaceDocument) {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Remove ${doc.displayName}",
                whatToDo = "Remove \"${doc.displayName}\" from Nando's workspace list.",
                whyToDo = "You tapped Remove on this workspace document (original device file is untouched).",
                requiredPermissions = "Workspace state modification only.",
                potentialChanges = "Removes entry from Nando File Manager list.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = {
                    _state.update { current ->
                        val next = current.documents.filterNot { it.id == doc.id }
                        current.copy(
                            documents = next,
                            selectedDocId = if (current.selectedDocId == doc.id) next.firstOrNull()?.id else current.selectedDocId
                        )
                    }
                    onStatusNotice("Removed ${doc.displayName} from workspace.")
                }
            )
        )
    }

    fun requestSummarizeDocument(doc: WorkspaceDocument, preferredProvider: AiProviderId) {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Summarize ${doc.displayName}",
                whatToDo = "Send \"${doc.displayName}\" text to AI to generate a structured summary and action points.",
                whyToDo = "You tapped Summarize Document in File Manager.",
                requiredPermissions = "Network access to selected AI Brain.",
                potentialChanges = "Read-only analysis; file is not modified.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { runSummarize(doc, preferredProvider) }
            )
        )
    }

    fun requestExportActiveDocument(onLaunchCreateDoc: (suggestedName: String, content: String) -> Unit) {
        val doc = _state.value.activeDocument ?: run {
            onStatusNotice("Select a document first.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Export ${doc.displayName}",
                whatToDo = "Save \"${doc.displayName}\" using Android's Storage Access Framework.",
                whyToDo = "You tapped Export File in File Manager.",
                requiredPermissions = "Zero storage permissions (Android CreateDocument SAF).",
                potentialChanges = "Writes ${doc.displayName} to your chosen folder.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { onLaunchCreateDoc(doc.displayName, doc.textContent) }
            )
        )
    }

    fun requestPackageZip(onLaunchCreateZip: (suggestedZipName: String, zipBytes: ByteArray) -> Unit) {
        val selected = _state.value.documents.filter { it.isSelectedForZip }
        if (selected.isEmpty()) {
            onStatusNotice("Select at least one document for the ZIP archive.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Package ${selected.size} File(s) into ZIP",
                whatToDo = "Bundle ${selected.size} selected workspace file(s) into a standard .zip archive and choose where to save it.",
                whyToDo = "You tapped Create ZIP Archive in File Manager.",
                requiredPermissions = "Zero storage permissions (Android CreateDocument SAF).",
                potentialChanges = "Creates a new ZIP file containing: ${selected.joinToString { it.displayName }}.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = {
                    val zipBytes = WorkspaceFileHelpers.buildZipArchiveBytes(selected)
                    onLaunchCreateZip("nando_workspace_${System.currentTimeMillis() / 1000}.zip", zipBytes)
                }
            )
        )
    }

    fun writeBytesToUri(uri: Uri, bytes: ByteArray, successMsg: String) {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: error("Cannot open output destination.")
                }
            }.onSuccess {
                onStatusNotice(successMsg)
            }.onFailure { err ->
                onStatusNotice("Write failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    private fun runSummarize(doc: WorkspaceDocument, preferredProvider: AiProviderId) {
        val provider = if (multiBrain.isProviderReady(preferredProvider)) preferredProvider else AiProviderId.GEMINI
        val modelId = multiBrain.selectedModelFor(provider)

        summaryJob?.cancel()
        _state.update { it.copy(isSummarizing = true) }
        summaryJob = scope.launch {
            try {
                val res = multiBrain.generateWithProvider(
                    provider = provider,
                    prompt = AiBrainPrompt(
                        conversationId = "file_${doc.id}",
                        promptText = "Summarize this document (${doc.displayName}) cleanly with Key Takeaways, Action Items, and Technical Details:\n\n${doc.textContent.take(20_000)}",
                        systemInstruction = "You are NANDO File Analyst. Provide crisp structured Markdown summaries strictly grounded in the file text.",
                        selectedModelId = modelId
                    )
                )
                res.onSuccess { resp ->
                    _state.update {
                        it.copy(
                            isSummarizing = false,
                            summaryMarkdown = "# Summary: ${doc.displayName}\n\n" + resp.content
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isSummarizing = false,
                            summaryMarkdown = "**Summary error:** ${err.localizedMessage ?: "Failed"}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isSummarizing = false,
                        summaryMarkdown = "**Error:** ${e.localizedMessage ?: "Failed"}"
                    )
                }
            }
        }
    }
}
