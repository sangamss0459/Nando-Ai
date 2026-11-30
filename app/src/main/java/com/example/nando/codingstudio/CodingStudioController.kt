package com.example.nando.codingstudio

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

data class CodingStudioUiState(
    val files: List<WorkspaceCodeFile>,
    val activeFileId: String,
    val promptInput: String = "",
    val outputMarkdown: String = "",
    val lastAction: CodingActionType? = null,
    val isWorking: Boolean = false
) {
    val activeFile: WorkspaceCodeFile
        get() = files.firstOrNull { it.id == activeFileId } ?: files.first()
}

class CodingStudioController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val initialFile = WorkspaceCodeFile(
        name = "Main.kt",
        language = CodingLanguage.KOTLIN,
        content = CodingLanguage.KOTLIN.starterTemplate
    )

    private val _state = MutableStateFlow(
        CodingStudioUiState(
            files = listOf(initialFile),
            activeFileId = initialFile.id
        )
    )
    val state: StateFlow<CodingStudioUiState> = _state.asStateFlow()

    private var activeJob: Job? = null

    fun selectFile(fileId: String) {
        _state.update { it.copy(activeFileId = fileId) }
    }

    fun updatePromptInput(text: String) {
        _state.update { it.copy(promptInput = text) }
    }

    fun updateActiveFileContent(newContent: String) {
        _state.update { current ->
            current.copy(
                files = current.files.map { file ->
                    if (file.id == current.activeFileId) {
                        file.copy(content = newContent, updatedAtMillis = System.currentTimeMillis())
                    } else {
                        file
                    }
                }
            )
        }
    }

    fun changeActiveLanguage(language: CodingLanguage) {
        _state.update { current ->
            val currentFile = current.activeFile
            val baseName = currentFile.name.substringBeforeLast('.', currentFile.name)
            val updatedName = "$baseName.${language.extension}"
            val shouldSwapTemplate = currentFile.content.trim() == currentFile.language.starterTemplate.trim()
            current.copy(
                files = current.files.map { file ->
                    if (file.id == current.activeFileId) {
                        file.copy(
                            name = updatedName,
                            language = language,
                            content = if (shouldSwapTemplate) language.starterTemplate else file.content,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } else {
                        file
                    }
                }
            )
        }
    }

    fun createNewFile(language: CodingLanguage) {
        val nextIndex = _state.value.files.size + 1
        val newFile = WorkspaceCodeFile(
            name = CodingStudioHelpers.defaultFileName(language, nextIndex),
            language = language,
            content = language.starterTemplate
        )
        _state.update { current ->
            current.copy(
                files = current.files + newFile,
                activeFileId = newFile.id
            )
        }
        onStatusNotice("Created workspace tab ${newFile.name}.")
    }

    fun closeActiveFile() {
        val current = _state.value
        if (current.files.size <= 1) {
            onStatusNotice("Keep at least one active workspace buffer.")
            return
        }
        val remaining = current.files.filterNot { it.id == current.activeFileId }
        _state.update {
            it.copy(files = remaining, activeFileId = remaining.first().id)
        }
    }

    fun importFileFromUri(uri: Uri) {
        scope.launch {
            val meta = ChatAttachmentLoader.inspectUri(context, uri, forceImage = false)
            if (meta == null || meta.textExtract.isNullOrBlank()) {
                onStatusNotice("Selected file is empty or binary. Please choose a readable source file.")
                return@launch
            }
            val ext = meta.displayName.substringAfterLast('.', "").lowercase()
            val detectedLang = CodingLanguage.entries.firstOrNull { it.extension == ext }
                ?: _state.value.activeFile.language
            val imported = WorkspaceCodeFile(
                name = meta.displayName,
                language = detectedLang,
                content = meta.textExtract
            )
            _state.update { current ->
                current.copy(
                    files = current.files + imported,
                    activeFileId = imported.id
                )
            }
            onStatusNotice("Imported ${meta.displayName} into Coding Studio.")
        }
    }

    fun requestExportActiveFile(onLaunchCreateDoc: (suggestedName: String, content: String) -> Unit) {
        val active = _state.value.activeFile
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Export ${active.name}",
                whatToDo = "Open Android Storage Access Framework chooser to save \"${active.name}\".",
                whyToDo = "You tapped Export File in Coding Studio.",
                requiredPermissions = "Zero storage permissions required (Android CreateDocument SAF).",
                potentialChanges = "Writes ${active.content.length} characters to the destination file you choose.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { onLaunchCreateDoc(active.name, active.content) }
            )
        )
    }

    fun writeContentToUri(uri: Uri, content: String) {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(content)
                    } ?: error("Could not open destination stream.")
                }
            }.onSuccess {
                onStatusNotice("File exported successfully.")
            }.onFailure { err ->
                onStatusNotice("Export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun runAction(action: CodingActionType, preferredProvider: AiProviderId) {
        executeAiCodingAction(action, preferredProvider)
    }

    fun requestApplyGeneratedCodeToEditor() {
        val extracted = CodingStudioHelpers.extractPrimaryCodeBlock(_state.value.outputMarkdown)
        if (extracted.isNullOrBlank()) {
            onStatusNotice("No fenced code block found in the AI output to apply.")
            return
        }
        val active = _state.value.activeFile
        updateActiveFileContent(extracted)
        onStatusNotice("Applied generated code to ${active.name}.")
    }

    fun stopWorking() {
        activeJob?.cancel()
        _state.update { it.copy(isWorking = false) }
    }

    private fun executeAiCodingAction(action: CodingActionType, preferredProvider: AiProviderId) {
        val current = _state.value
        val active = current.activeFile
        val userNote = current.promptInput.trim()

        if ((action == CodingActionType.ARCHITECTURE_PLAN || action == CodingActionType.GENERATE_CODE) &&
            userNote.isEmpty() && active.content.isBlank()
        ) {
            onStatusNotice("Describe what you want to build or add code in the editor first.")
            return
        }

        val provider = if (multiBrain.isProviderReady(preferredProvider)) preferredProvider else AiProviderId.GEMINI
        val modelId = multiBrain.selectedModelFor(provider)

        val promptBody = when (action) {
            CodingActionType.ARCHITECTURE_PLAN -> """
                Create a clean, modular software architecture plan for the following ${active.language.displayName} task before writing files.
                Include: Module breakdown, Data models, State/Flow, Edge cases, and Safety checks.
                Request: ${userNote.ifEmpty { "Review and design architecture for ${active.name}" }}
                Current Code (${active.name}):
                ```${active.language.extension}
                ${active.content}
                ```
            """.trimIndent()

            CodingActionType.GENERATE_CODE -> """
                Generate clean, production-grade ${active.language.displayName} code for ${active.name}.
                Include one complete primary fenced code block (```${active.language.extension} ... ```) so the user can inspect and apply it.
                Task: ${userNote.ifEmpty { "Complete and improve the current code." }}
                Existing buffer:
                ```${active.language.extension}
                ${active.content}
                ```
            """.trimIndent()

            CodingActionType.REVIEW_REFACTOR -> """
                Perform a senior code review and refactored version of ${active.name} (${active.language.displayName}).
                List bugs, performance issues, security risks, and provide a refactored code block.
                Extra focus: ${userNote.ifEmpty { "Correctness, readability, edge cases." }}
                Code:
                ```${active.language.extension}
                ${active.content}
                ```
            """.trimIndent()

            CodingActionType.DRY_RUN_TRACE -> """
                Perform a step-by-step STATIC DRY-RUN TRACE (do NOT claim OS shell execution) of ${active.name} (${active.language.displayName}).
                Show:
                1. Compile / syntax check findings
                2. Step-by-step execution trace & predicted output
                3. Edge-case inputs that could fail
                Notes: ${userNote.ifEmpty { "Trace main flow." }}
                Code:
                ```${active.language.extension}
                ${active.content}
                ```
            """.trimIndent()
        }

        activeJob?.cancel()
        _state.update { it.copy(isWorking = true, lastAction = action) }

        activeJob = scope.launch {
            try {
                val res = multiBrain.generateWithProvider(
                    provider = provider,
                    prompt = AiBrainPrompt(
                        conversationId = "coding_${active.id}",
                        promptText = promptBody,
                        systemInstruction = "You are NANDO Coding Studio, a helpful senior software engineer. Fulfill the user's coding request directly and completely with clean, working code and brief explanations in English or Hinglish. Never refuse normal programming, UI, script, automation, or debugging requests.",
                        selectedModelId = modelId
                    )
                )
                res.onSuccess { resp ->
                    _state.update {
                        it.copy(
                            isWorking = false,
                            outputMarkdown = resp.content
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isWorking = false,
                            outputMarkdown = "**Error (${provider.brainLabel}):** ${err.localizedMessage ?: "Generation failed."}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isWorking = false,
                        outputMarkdown = "**Error:** ${e.localizedMessage ?: "Unexpected error."}"
                    )
                }
            }
        }
    }
}
