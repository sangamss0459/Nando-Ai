package com.example.nando.chat

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.nando.aiengine.AiBrainPrompt
import com.example.nando.aiengine.AiConversationTurn
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.MultiBrainRegistryManager
import com.example.nando.aiengine.VoiceTurnMessage
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalRequest
import com.example.nando.features.NandoCustomFeature
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ChatStudioController"

data class ChatStudioUiState(
    val conversations: List<ChatConversation> = emptyList(),
    val activeConversationId: String = "",
    val searchQuery: String = "",
    val pendingAttachments: List<ChatAttachmentMeta> = emptyList(),
    val isSending: Boolean = false,
    val streamingText: String? = null
) {
    val activeConversation: ChatConversation?
        get() = conversations.firstOrNull { it.id == activeConversationId } ?: conversations.firstOrNull()

    val filteredConversations: List<ChatConversation>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return conversations
            return conversations.filter { conv ->
                conv.title.lowercase().contains(q) ||
                    conv.messages.any { it.text.lowercase().contains(q) }
            }
        }
}

class ChatStudioController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val repository = ChatRepository(context)
    private val _state = MutableStateFlow(ChatStudioUiState())
    val state: StateFlow<ChatStudioUiState> = _state.asStateFlow()

    private var sendJob: Job? = null

    init {
        scope.launch {
            val loaded = repository.loadConversations()
            if (loaded.isEmpty()) {
                val initial = ChatConversation(
                    title = "NANDO Text Workspace",
                    providerId = AiProviderId.GEMINI,
                    modelId = multiBrain.selectedModelFor(AiProviderId.GEMINI)
                )
                _state.value = _state.value.copy(
                    conversations = listOf(initial),
                    activeConversationId = initial.id
                )
                repository.saveConversations(listOf(initial))
            } else {
                _state.value = _state.value.copy(
                    conversations = loaded,
                    activeConversationId = loaded.first().id
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun selectConversation(conversationId: String) {
        sendJob?.cancel()
        _state.value = _state.value.copy(
            activeConversationId = conversationId,
            pendingAttachments = emptyList(),
            isSending = false,
            streamingText = null
        )
    }

    fun createNewConversation(
        defaultProvider: AiProviderId = AiProviderId.GEMINI
    ) {
        val resolvedProvider = if (multiBrain.isProviderReady(defaultProvider)) defaultProvider else AiProviderId.GEMINI
        val conv = ChatConversation(
            title = "Chat ${_state.value.conversations.size + 1}",
            providerId = resolvedProvider,
            modelId = multiBrain.selectedModelFor(resolvedProvider)
        )
        val updated = listOf(conv) + _state.value.conversations
        _state.value = _state.value.copy(
            conversations = updated,
            activeConversationId = conv.id,
            pendingAttachments = emptyList(),
            streamingText = null
        )
        persist(updated)
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        val updated = _state.value.conversations.map { conv ->
            if (conv.id == conversationId) {
                conv.copy(title = clean.take(48), updatedAtMillis = System.currentTimeMillis())
            } else {
                conv
            }
        }
        _state.value = _state.value.copy(conversations = updated)
        persist(updated)
    }

    fun requestDeleteConversation(conversationId: String) {
        val target = _state.value.conversations.firstOrNull { it.id == conversationId } ?: return
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Delete Chat Conversation",
                whatToDo = "Permanently remove '${target.title}' (${target.messages.size} messages) from device chat storage.",
                whyToDo = "You tapped Delete on this conversation.",
                requiredPermissions = "Local application storage write.",
                potentialChanges = "Removes this chat history from your device.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { deleteConversationImmediate(conversationId) }
            )
        )
    }

    private fun deleteConversationImmediate(conversationId: String) {
        val remaining = _state.value.conversations.filterNot { it.id == conversationId }
        val finalList = if (remaining.isEmpty()) {
            listOf(
                ChatConversation(
                    title = "NANDO Text Workspace",
                    providerId = AiProviderId.GEMINI,
                    modelId = multiBrain.selectedModelFor(AiProviderId.GEMINI)
                )
            )
        } else {
            remaining
        }
        val nextActive = if (_state.value.activeConversationId == conversationId) {
            finalList.first().id
        } else {
            _state.value.activeConversationId
        }
        _state.value = _state.value.copy(
            conversations = finalList,
            activeConversationId = nextActive
        )
        persist(finalList)
        onStatusNotice("Conversation deleted.")
    }

    fun setConversationModel(conversationId: String, provider: AiProviderId, modelId: String) {
        val updated = _state.value.conversations.map { conv ->
            if (conv.id == conversationId) {
                conv.copy(
                    providerId = provider,
                    modelId = modelId,
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else {
                conv
            }
        }
        _state.value = _state.value.copy(conversations = updated)
        persist(updated)
    }

    fun setConversationFeature(conversationId: String, feature: NandoCustomFeature?) {
        val updated = _state.value.conversations.map { conv ->
            if (conv.id == conversationId) {
                val resolvedProvider = if (feature != null && multiBrain.isProviderReady(feature.preferredProvider)) {
                    feature.preferredProvider
                } else {
                    conv.providerId
                }
                conv.copy(
                    activeFeatureId = feature?.id,
                    providerId = resolvedProvider,
                    modelId = if (resolvedProvider != conv.providerId) {
                        multiBrain.selectedModelFor(resolvedProvider)
                    } else {
                        conv.modelId
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else {
                conv
            }
        }
        _state.value = _state.value.copy(conversations = updated)
        persist(updated)
        onStatusNotice(
            if (feature != null) "Feature '${feature.name}' active in this chat."
            else "Switched back to standard NANDO mode."
        )
    }

    fun openOrCreateFeatureConversation(feature: NandoCustomFeature) {
        val existing = _state.value.conversations.firstOrNull { it.activeFeatureId == feature.id }
        if (existing != null) {
            selectConversation(existing.id)
            return
        }
        val provider = if (multiBrain.isProviderReady(feature.preferredProvider)) {
            feature.preferredProvider
        } else {
            AiProviderId.GEMINI
        }
        val conv = ChatConversation(
            title = feature.name,
            providerId = provider,
            modelId = multiBrain.selectedModelFor(provider),
            activeFeatureId = feature.id
        )
        val updated = listOf(conv) + _state.value.conversations
        _state.value = _state.value.copy(
            conversations = updated,
            activeConversationId = conv.id,
            pendingAttachments = emptyList(),
            streamingText = null
        )
        persist(updated)
    }

    fun toggleShareVoiceContext(conversationId: String) {
        val target = _state.value.conversations.firstOrNull { it.id == conversationId } ?: return
        val nextValue = !target.shareVoiceContext
        if (nextValue) {
            approvalCoordinator.requestApproval(
                ApprovalRequest(
                    title = "Share Voice Context with Text Chat",
                    whatToDo = "Allow this text conversation to include recent turns from your Voice Assistant session as context.",
                    whyToDo = "Voice Chat and Text Chat stay separate unless you explicitly authorize sharing context.",
                    requiredPermissions = "In-memory session context read.",
                    potentialChanges = "Includes recent voice turns when sending prompts in this text chat.",
                    riskLevel = ActionRiskLevel.LOW,
                    onApproved = { applyShareVoiceContext(conversationId, true) }
                )
            )
        } else {
            applyShareVoiceContext(conversationId, false)
        }
    }

    private fun applyShareVoiceContext(conversationId: String, enabled: Boolean) {
        val updated = _state.value.conversations.map { conv ->
            if (conv.id == conversationId) conv.copy(shareVoiceContext = enabled) else conv
        }
        _state.value = _state.value.copy(conversations = updated)
        persist(updated)
        onStatusNotice(if (enabled) "Authorized Voice context enabled for this chat." else "Voice context isolated.")
    }

    fun attachUri(uri: Uri, forceImage: Boolean) {
        scope.launch {
            val meta = ChatAttachmentLoader.inspectUri(context, uri, forceImage)
            if (meta != null) {
                _state.value = _state.value.copy(
                    pendingAttachments = (_state.value.pendingAttachments + meta).take(4)
                )
                onStatusNotice("Attached ${meta.displayName}")
            } else {
                onStatusNotice("Could not read selected file.")
            }
        }
    }

    fun removePendingAttachment(attachmentId: String) {
        _state.value = _state.value.copy(
            pendingAttachments = _state.value.pendingAttachments.filterNot { it.id == attachmentId }
        )
    }

    fun sendMessage(
        rawText: String,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        voiceContext: List<VoiceTurnMessage>,
        activeFeature: NandoCustomFeature? = null
    ) {
        val conv = _state.value.activeConversation ?: return
        val attachments = _state.value.pendingAttachments
        val cleanText = rawText.trim().ifEmpty {
            if (attachments.isNotEmpty()) "Please analyze the attached file(s) and explain clearly." else ""
        }
        if (cleanText.isEmpty()) return

        val needsExplicitConsent =
            attachments.isNotEmpty() ||
                conv.providerId == AiProviderId.MULTI_BRAIN ||
                (conv.providerId != AiProviderId.GEMINI)

        if (needsExplicitConsent) {
            val reasonParts = buildList {
                if (attachments.isNotEmpty()) add("${attachments.size} attachment(s)")
                if (conv.providerId == AiProviderId.MULTI_BRAIN) add("Multi-Brain Propose/Review/Verify orchestration")
                if (conv.providerId != AiProviderId.GEMINI && conv.providerId != AiProviderId.MULTI_BRAIN) {
                    add("external provider ${conv.providerId.displayName}")
                }
            }.joinToString(", ")

            approvalCoordinator.requestApproval(
                ApprovalRequest(
                    title = "Send Prompt via ${conv.providerId.brainLabel}",
                    whatToDo = "Dispatch your message with $reasonParts using model '${conv.modelId}'.",
                    whyToDo = "Nando discloses external provider usage, Multi-Brain synthesis, and attached files before sending.",
                    requiredPermissions = "Network request to ${conv.providerId.displayName}.",
                    potentialChanges = "Sends the prompt and selected attachment payload to ${conv.providerId.displayName}.",
                    riskLevel = ActionRiskLevel.MEDIUM,
                    onApproved = {
                        executeSend(conv, cleanText, attachments, language, personality, voiceContext, activeFeature)
                    }
                )
            )
        } else {
            executeSend(conv, cleanText, attachments, language, personality, voiceContext, activeFeature)
        }
    }

    private fun executeSend(
        conv: ChatConversation,
        text: String,
        attachments: List<ChatAttachmentMeta>,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        voiceContext: List<VoiceTurnMessage>,
        activeFeature: NandoCustomFeature?
    ) {
        sendJob?.cancel()

        val userMsg = ChatMessage(
            isUser = true,
            text = text,
            providerId = conv.providerId,
            modelId = conv.modelId,
            attachments = attachments
        )
        val autoTitle = if (conv.messages.isEmpty() && conv.title.startsWith("Chat")) {
            text.take(32).trim()
        } else {
            conv.title
        }

        val withUserMsg = _state.value.conversations.map {
            if (it.id == conv.id) {
                it.copy(
                    title = autoTitle,
                    updatedAtMillis = System.currentTimeMillis(),
                    messages = it.messages + userMsg
                )
            } else it
        }
        _state.value = _state.value.copy(
            conversations = withUserMsg,
            pendingAttachments = emptyList(),
            isSending = true,
            streamingText = ""
        )
        persist(withUserMsg)

        sendJob = scope.launch {
            try {
                val historyTurns = buildList {
                    if (conv.shareVoiceContext && voiceContext.isNotEmpty()) {
                        voiceContext.takeLast(6).forEach { vt ->
                            add(AiConversationTurn(vt.isUser, "[Voice context] ${vt.text}"))
                        }
                    }
                    conv.messages.takeLast(14).forEach { msg ->
                        if (!msg.isError) add(AiConversationTurn(msg.isUser, msg.text))
                    }
                }

                val systemPrompt = buildChatSystemInstruction(language, personality, activeFeature)
                val prompt = AiBrainPrompt(
                    conversationId = conv.id,
                    promptText = text,
                    systemInstruction = systemPrompt,
                    selectedModelId = conv.modelId,
                    history = historyTurns
                )

                val multimodalAttachments = attachments.mapNotNull {
                    ChatAttachmentLoader.loadMultimodalPayload(context, it)
                }

                if (conv.providerId == AiProviderId.GEMINI) {
                    val streamBuilder = StringBuilder()
                    multiBrain.geminiAdapter
                        .streamMultimodalResponse(prompt, multimodalAttachments)
                        .collect { chunk ->
                            streamBuilder.append(chunk)
                            _state.value = _state.value.copy(streamingText = streamBuilder.toString())
                        }
                    val finalReply = streamBuilder.toString().trim()
                    appendAssistantMessage(
                        conversationId = conv.id,
                        providerId = conv.providerId,
                        modelId = conv.modelId,
                        text = finalReply,
                        tokenCount = 0,
                        isError = false
                    )
                } else {
                    val res = multiBrain.generateWithProvider(
                        provider = conv.providerId,
                        prompt = prompt,
                        attachments = multimodalAttachments
                    )
                    res.fold(
                        onSuccess = { aiResp ->
                            appendAssistantMessage(
                                conversationId = conv.id,
                                providerId = aiResp.provider,
                                modelId = aiResp.modelId,
                                text = aiResp.content,
                                tokenCount = aiResp.usage.totalTokens,
                                isError = false
                            )
                        },
                        onFailure = { err ->
                            appendAssistantMessage(
                                conversationId = conv.id,
                                providerId = conv.providerId,
                                modelId = conv.modelId,
                                text = "Error: ${err.localizedMessage ?: "Request failed."}",
                                tokenCount = 0,
                                isError = true
                            )
                        }
                    )
                }
            } catch (e: CancellationException) {
                _state.value = _state.value.copy(isSending = false, streamingText = null)
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat Studio generation failed", e)
                appendAssistantMessage(
                    conversationId = conv.id,
                    providerId = conv.providerId,
                    modelId = conv.modelId,
                    text = "Error: ${e.localizedMessage ?: "Failed to generate reply."}",
                    tokenCount = 0,
                    isError = true
                )
            }
        }
    }

    fun stopGenerating() {
        sendJob?.cancel()
        _state.value = _state.value.copy(isSending = false, streamingText = null)
    }

    fun exportActiveMarkdown(): String? {
        val conv = _state.value.activeConversation ?: return null
        return ChatRepository.exportConversationToMarkdown(conv)
    }

    private fun appendAssistantMessage(
        conversationId: String,
        providerId: AiProviderId,
        modelId: String,
        text: String,
        tokenCount: Int,
        isError: Boolean
    ) {
        val replyMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = text,
            providerId = providerId,
            modelId = modelId,
            tokenCount = tokenCount,
            isError = isError
        )
        val updated = _state.value.conversations.map { conv ->
            if (conv.id == conversationId) {
                conv.copy(
                    updatedAtMillis = System.currentTimeMillis(),
                    messages = conv.messages + replyMsg
                )
            } else conv
        }.sortedByDescending { it.updatedAtMillis }

        _state.value = _state.value.copy(
            conversations = updated,
            isSending = false,
            streamingText = null
        )
        persist(updated)
    }

    private fun persist(list: List<ChatConversation>) {
        scope.launch { repository.saveConversations(list) }
    }

    private fun buildChatSystemInstruction(
        language: AssistantLanguage,
        personality: AssistantPersonality,
        activeFeature: NandoCustomFeature?
    ): String {
        val langRule = when (language) {
            AssistantLanguage.ENGLISH -> "Respond in clear, natural English."
            AssistantLanguage.HINDI -> "Respond in natural Hindi."
            AssistantLanguage.HINGLISH -> "Respond in natural, intelligent Hinglish or English matching the user's message."
        }
        val toneRule = when (personality) {
            AssistantPersonality.CALM_PROFESSIONAL -> "Tone: calm, intelligent, friendly female personal AI assistant."
            AssistantPersonality.EXPRESSIVE_FRIENDLY -> "Tone: warm, friendly, helpful female AI assistant."
            AssistantPersonality.CONCISE_TACTICAL -> "Tone: crisp, structured, technical JARVIS-style assistant."
        }
        val featureRule = if (activeFeature != null) {
            """
            
            ACTIVE USER-CREATED NANDO FEATURE: "${activeFeature.name}" (${activeFeature.category.displayName})
            Feature Purpose: ${activeFeature.description}
            Feature Instructions:
            ${activeFeature.systemPrompt}
            """.trimIndent()
        } else {
            ""
        }
        return """
            You are NANDO (Nando AI) in Text Chat Studio mode.
            $langRule
            $toneRule
            $featureRule
            Answer questions, coding requests, and tasks immediately and directly without asking unnecessary permission.
            Use clean Markdown headings, bullet lists, and fenced code blocks (```language ... ```) when explaining code or technical solutions.
            Only ask ONCE in natural language if the user explicitly requests opening an external app, sending a message, or modifying/deleting a device file — never repeat "May I proceed?" on normal chat or after confirmation.
        """.trimIndent()
    }
}
