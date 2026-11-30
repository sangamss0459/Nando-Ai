package com.example.nando.memory

import android.content.Context
import com.example.nando.aiengine.AiBrainPrompt
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.MultiBrainRegistryManager
import com.example.nando.aiengine.VoiceTurnMessage
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class SuggestedMemoryDraft(
    val category: MemoryCategory,
    val title: String,
    val summary: String
)

data class MemoryCenterUiState(
    val allRecords: List<MemoryRecord> = emptyList(),
    val filteredRecords: List<MemoryRecord> = emptyList(),
    val selectedCategory: MemoryCategory? = null,
    val searchQuery: String = "",
    val isSuggesting: Boolean = false,
    val suggestedDraft: SuggestedMemoryDraft? = null
)

class MemoryCenterController(
    context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val repository = LocalMemoryRepository(context)

    private val _state = MutableStateFlow(MemoryCenterUiState())
    val state: StateFlow<MemoryCenterUiState> = _state.asStateFlow()

    init {
        scope.launch {
            repository.loadInitial()
            repository.records.collectLatest { list ->
                _state.update { current ->
                    current.copy(
                        allRecords = list,
                        filteredRecords = MemoryGuard.filterMemories(
                            records = list,
                            query = current.searchQuery,
                            category = current.selectedCategory
                        )
                    )
                }
            }
        }
    }

    fun selectCategory(category: MemoryCategory?) {
        _state.update { current ->
            current.copy(
                selectedCategory = category,
                filteredRecords = MemoryGuard.filterMemories(
                    records = current.allRecords,
                    query = current.searchQuery,
                    category = category
                )
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _state.update { current ->
            current.copy(
                searchQuery = query,
                filteredRecords = MemoryGuard.filterMemories(
                    records = current.allRecords,
                    query = query,
                    category = current.selectedCategory
                )
            )
        }
    }

    fun clearSuggestedDraft() {
        _state.update { it.copy(suggestedDraft = null) }
    }

    fun requestSaveNewMemory(
        category: MemoryCategory,
        title: String,
        summary: String,
        isMemoryPaused: Boolean
    ) {
        val cleanTitle = title.trim()
        val cleanSummary = summary.trim()
        if (cleanTitle.isEmpty() || cleanSummary.isEmpty()) {
            onStatusNotice("Please enter both a memory title and details.")
            return
        }
        if (isMemoryPaused) {
            onStatusNotice("Memory is currently paused in Settings. Unpause Memory to save new items.")
            return
        }
        if (MemoryGuard.containsSensitiveSecret(cleanTitle) ||
            MemoryGuard.containsSensitiveSecret(cleanSummary)
        ) {
            onStatusNotice("Blocked: API keys, passwords, and tokens cannot be stored in Memory.")
            return
        }

        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Save ${category.displayName}",
                whatToDo = "Save \"$cleanTitle\" into Nando's local ${category.displayName}.",
                whyToDo = "You requested to remember this item across Nando sessions.",
                requiredPermissions = "App-private internal storage only (never stores secrets).",
                potentialChanges = "Adds 1 user-approved record to local memory JSON.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    scope.launch {
                        val now = System.currentTimeMillis()
                        val record = MemoryRecord(
                            id = UUID.randomUUID().toString(),
                            category = category,
                            title = cleanTitle,
                            summary = cleanSummary,
                            createdAtMillis = now,
                            updatedAtMillis = now,
                            approvedByUser = true
                        )
                        repository.requestSaveWithConsent(record)
                            .onSuccess { onStatusNotice("Saved to ${category.displayName}.") }
                            .onFailure { onStatusNotice(it.localizedMessage ?: "Failed to save memory.") }
                    }
                }
            )
        )
    }

    fun requestUpdateMemory(existing: MemoryRecord, newCategory: MemoryCategory, newTitle: String, newSummary: String) {
        val cleanTitle = newTitle.trim()
        val cleanSummary = newSummary.trim()
        if (cleanTitle.isEmpty() || cleanSummary.isEmpty()) {
            onStatusNotice("Title and summary cannot be empty.")
            return
        }
        if (MemoryGuard.containsSensitiveSecret(cleanTitle) ||
            MemoryGuard.containsSensitiveSecret(cleanSummary)
        ) {
            onStatusNotice("Blocked: API keys, passwords, and tokens cannot be stored in Memory.")
            return
        }

        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Update Memory Record",
                whatToDo = "Update \"${existing.title}\" in ${newCategory.displayName}.",
                whyToDo = "You edited this saved memory item.",
                requiredPermissions = "App-private internal storage write.",
                potentialChanges = "Modifies existing memory record in local store.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    scope.launch {
                        repository.updateMemory(
                            existing.copy(
                                category = newCategory,
                                title = cleanTitle,
                                summary = cleanSummary,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                            .onSuccess { onStatusNotice("Memory updated.") }
                            .onFailure { onStatusNotice(it.localizedMessage ?: "Failed to update memory.") }
                    }
                }
            )
        )
    }

    fun requestDeleteMemory(record: MemoryRecord) {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Delete Memory Record",
                whatToDo = "Permanently delete \"${record.title}\" from ${record.category.displayName}.",
                whyToDo = "You tapped Delete on this memory entry.",
                requiredPermissions = "App-private internal storage write.",
                potentialChanges = "Removes this memory permanently from local storage.",
                riskLevel = ActionRiskLevel.HIGH,
                onApproved = {
                    scope.launch {
                        repository.deleteMemory(record.id)
                            .onSuccess { onStatusNotice("Memory deleted.") }
                            .onFailure { onStatusNotice(it.localizedMessage ?: "Delete failed.") }
                    }
                }
            )
        )
    }

    fun requestClearCategory(category: MemoryCategory?) {
        val label = category?.displayName ?: "All 5 Memory Tiers"
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Clear $label",
                whatToDo = "Delete all saved memories in $label.",
                whyToDo = "You requested to clear saved memory records.",
                requiredPermissions = "App-private internal storage write.",
                potentialChanges = "Permanently removes saved memories in $label.",
                riskLevel = ActionRiskLevel.HIGH,
                onApproved = {
                    scope.launch {
                        val count = repository.clearCategory(category)
                        onStatusNotice("Cleared $count memory record(s) from $label.")
                    }
                }
            )
        )
    }

    fun suggestMemoryFromVoiceTurns(
        provider: AiProviderId,
        voiceConversation: List<VoiceTurnMessage>
    ) {
        if (voiceConversation.isEmpty()) {
            onStatusNotice("Speak or chat with Nando first so she can summarize a memory suggestion.")
            return
        }
        val transcript = voiceConversation.takeLast(8).joinToString("\n") {
            val role = if (it.isUser) "User" else "Nando"
            "$role: ${it.text}"
        }
        _state.update { it.copy(isSuggesting = true) }
        scope.launch {
            try {
                val targetProvider = if (multiBrain.isProviderReady(provider)) provider else AiProviderId.GEMINI
                val result = multiBrain.generateWithProvider(
                    provider = targetProvider,
                    prompt = AiBrainPrompt(
                        conversationId = "memory_suggest",
                        promptText = "Summarize the key preference or project fact from this conversation in EXACTLY two lines:\n" +
                            "TITLE: <short 3-6 word title>\n" +
                            "SUMMARY: <concise 1-2 sentence fact without any secrets or passwords>\n\n" +
                            transcript,
                        systemInstruction = "Extract only helpful user preferences or project facts. Never include API keys or passwords.",
                        selectedModelId = multiBrain.selectedModelFor(targetProvider)
                    )
                )
                result.onSuccess { resp ->
                    val lines = resp.content.lines()
                    val title = lines.firstOrNull { it.startsWith("TITLE:", ignoreCase = true) }
                        ?.substringAfter(":")?.trim().orEmpty().ifBlank { "Conversation Note" }
                    val summary = lines.firstOrNull { it.startsWith("SUMMARY:", ignoreCase = true) }
                        ?.substringAfter(":")?.trim().orEmpty().ifBlank { resp.content.trim() }
                    _state.update {
                        it.copy(
                            isSuggesting = false,
                            suggestedDraft = SuggestedMemoryDraft(
                                category = MemoryCategory.LONG_TERM,
                                title = title.take(60),
                                summary = summary.take(400)
                            )
                        )
                    }
                }.onFailure { err ->
                    _state.update { it.copy(isSuggesting = false) }
                    onStatusNotice(err.localizedMessage ?: "Failed to generate memory suggestion.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSuggesting = false) }
                onStatusNotice(e.localizedMessage ?: "Memory suggestion error.")
            }
        }
    }

    suspend fun exportJson(): String = repository.exportMemoriesJson()
}
