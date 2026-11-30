package com.example.nando.aiengine

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout

private const val TAG = "MultiBrainRegistry"

data class MultimodalInlineAttachment(
    val displayName: String,
    val mimeType: String,
    val bitmap: Bitmap? = null,
    val rawBytes: ByteArray? = null,
    val textExtract: String? = null
)

class GeminiBrainAdapter : AiBrainAdapter {

    override val providerId: AiProviderId = AiProviderId.GEMINI

    override suspend fun discoverModels(): Result<List<AiModelDescriptor>> =
        Result.success(AiBrainCatalog.defaultGeminiModels)

    override suspend fun testConnection(): ProviderConnectionStatus {
        val start = System.currentTimeMillis()
        return try {
            val model = Firebase.ai.generativeModel("gemini-3.5-flash-lite")
            val reply = withTimeout(25_000L) {
                model.generateContent("Reply with OK.")
            }
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (!reply.text.isNullOrBlank()) {
                ProviderConnectionStatus.Connected(
                    latencyMs = latency,
                    activeModel = "gemini-3.5-flash-lite (Firebase AI Logic)"
                )
            } else {
                ProviderConnectionStatus.Error("Gemini returned empty health response.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini connection test failed", e)
            ProviderConnectionStatus.Error(e.localizedMessage ?: "Firebase AI Logic check failed.")
        }
    }

    override suspend fun generateResponse(prompt: AiBrainPrompt): Result<AiBrainResponse> {
        return generateMultimodalResponse(prompt, attachments = emptyList())
    }

    suspend fun generateMultimodalResponse(
        prompt: AiBrainPrompt,
        attachments: List<MultimodalInlineAttachment>
    ): Result<AiBrainResponse> {
        val modelId = prompt.selectedModelId.ifBlank { "gemini-3.5-flash-lite" }
        return try {
            val model = buildModel(modelId, prompt.systemInstruction)
            val historyContent = prompt.history.takeLast(14).map { turn ->
                content(if (turn.isUser) "user" else "model") { text(turn.text) }
            }
            val userContent = buildMultimodalContent(prompt.promptText, attachments)
            val response = withTimeout(60_000L) {
                if (historyContent.isEmpty()) {
                    model.generateContent(userContent)
                } else {
                    model.startChat(history = historyContent).sendMessage(userContent)
                }
            }
            val text = response.text.orEmpty().trim()
            if (text.isEmpty()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }
            val usageMeta = response.usageMetadata
            val usage = TokenUsageSummary(
                promptTokens = usageMeta?.promptTokenCount ?: 0,
                completionTokens = usageMeta?.candidatesTokenCount ?: 0,
                totalTokens = usageMeta?.totalTokenCount ?: 0
            )
            Result.success(AiBrainResponse(AiProviderId.GEMINI, modelId, text, usage))
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Gemini request timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini generate failed", e)
            Result.failure(e)
        }
    }

    override fun streamResponse(prompt: AiBrainPrompt): Flow<String> =
        streamMultimodalResponse(prompt, attachments = emptyList())

    fun streamMultimodalResponse(
        prompt: AiBrainPrompt,
        attachments: List<MultimodalInlineAttachment>
    ): Flow<String> = flow {
        val modelId = prompt.selectedModelId.ifBlank { "gemini-3.5-flash-lite" }
        val model = buildModel(modelId, prompt.systemInstruction)
        val historyContent = prompt.history.takeLast(14).map { turn ->
            content(if (turn.isUser) "user" else "model") { text(turn.text) }
        }
        val userContent = buildMultimodalContent(prompt.promptText, attachments)
        var emitted = false

        withTimeout(60_000L) {
            val flowStream = if (historyContent.isEmpty()) {
                model.generateContentStream(userContent)
            } else {
                model.startChat(history = historyContent).sendMessageStream(userContent)
            }
            flowStream.collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    emitted = true
                    emit(piece)
                }
            }
            if (!emitted) {
                val unary = if (historyContent.isEmpty()) {
                    model.generateContent(userContent)
                } else {
                    model.startChat(history = historyContent).sendMessage(userContent)
                }
                val text = unary.text.orEmpty()
                if (text.isNotBlank()) {
                    emitted = true
                    emit(text)
                }
            }
        }
        if (!emitted) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }.flowOn(Dispatchers.IO)

    private fun buildModel(modelId: String, systemInstruction: String) = Firebase.ai.generativeModel(
        modelName = modelId,
        generationConfig = generationConfig {
            temperature = 0.7f
        },
        systemInstruction = if (systemInstruction.isNotBlank()) {
            content { text(systemInstruction) }
        } else {
            null
        }
    )

    private fun buildMultimodalContent(
        promptText: String,
        attachments: List<MultimodalInlineAttachment>
    ): Content = content("user") {
        attachments.forEach { att ->
            when {
                att.bitmap != null -> image(att.bitmap)
                att.rawBytes != null -> inlineData(att.rawBytes, att.mimeType)
                !att.textExtract.isNullOrBlank() ->
                    text("Attached file (${att.displayName}):\n${att.textExtract}")
            }
        }
        text(promptText)
    }
}

class MultiBrainRegistryManager(context: Context) : MultiBrainCoordinator {

    private val keyStore = AiProviderKeyStore(context)
    val geminiAdapter = GeminiBrainAdapter()

    private val adapters: Map<AiProviderId, AiBrainAdapter> = mapOf(
        AiProviderId.GEMINI to geminiAdapter,
        AiProviderId.OPENAI_GPT to OpenAiCompatibleAdapter(
            providerId = AiProviderId.OPENAI_GPT,
            baseUrl = "https://api.openai.com/v1",
            keyProvider = { keyStore.getKey(AiProviderId.OPENAI_GPT) },
            defaultModelId = "gpt-4o-mini"
        ),
        AiProviderId.ANTHROPIC_CLAUDE to AnthropicClaudeAdapter(
            keyProvider = { keyStore.getKey(AiProviderId.ANTHROPIC_CLAUDE) }
        ),
        AiProviderId.DEEPSEEK to OpenAiCompatibleAdapter(
            providerId = AiProviderId.DEEPSEEK,
            baseUrl = "https://api.deepseek.com/v1",
            keyProvider = { keyStore.getKey(AiProviderId.DEEPSEEK) },
            defaultModelId = "deepseek-chat"
        ),
        AiProviderId.XAI_GROK to OpenAiCompatibleAdapter(
            providerId = AiProviderId.XAI_GROK,
            baseUrl = "https://api.x.ai/v1",
            keyProvider = { keyStore.getKey(AiProviderId.XAI_GROK) },
            defaultModelId = "grok-2-latest"
        )
    )

    private val _registrations = MutableStateFlow(buildInitialRegistrations())
    val registrations: StateFlow<List<AiBrainRegistration>> = _registrations.asStateFlow()

    private fun buildInitialRegistrations(): List<AiBrainRegistration> {
        return AiBrainCatalog.phaseTwoRegistrations().map { base ->
            val savedModel = keyStore.getSelectedModel(base.provider) ?: base.configuredModel
            val status = when {
                base.provider == AiProviderId.GEMINI || base.provider == AiProviderId.MULTI_BRAIN -> base.status
                keyStore.hasKey(base.provider) -> ProviderConnectionStatus.Connected(
                    latencyMs = 0L,
                    activeModel = savedModel ?: "Key Saved (Tap Test)"
                )
                else -> base.status
            }
            base.copy(status = status, configuredModel = savedModel)
        }
    }

    fun hasApiKey(provider: AiProviderId): Boolean =
        provider == AiProviderId.GEMINI || provider == AiProviderId.MULTI_BRAIN || keyStore.hasKey(provider)

    fun isProviderReady(provider: AiProviderId): Boolean {
        val reg = _registrations.value.firstOrNull { it.provider == provider }
        return reg?.status is ProviderConnectionStatus.Connected
    }

    fun saveApiKey(provider: AiProviderId, key: String) {
        if (provider == AiProviderId.GEMINI || provider == AiProviderId.MULTI_BRAIN) return
        keyStore.setKey(provider, key)
        val status = if (key.isBlank()) {
            ProviderConnectionStatus.NotConfigured("No API key configured — add your key to connect.")
        } else {
            ProviderConnectionStatus.Connected(
                latencyMs = 0L,
                activeModel = selectedModelFor(provider)
            )
        }
        updateRegistration(provider) { it.copy(status = status) }
    }

    fun selectModel(provider: AiProviderId, modelId: String) {
        keyStore.setSelectedModel(provider, modelId)
        updateRegistration(provider) { reg ->
            val nextStatus = if (reg.status is ProviderConnectionStatus.Connected) {
                reg.status.copy(activeModel = modelId)
            } else {
                reg.status
            }
            reg.copy(configuredModel = modelId, status = nextStatus)
        }
    }

    fun selectedModelFor(provider: AiProviderId): String {
        val reg = _registrations.value.firstOrNull { it.provider == provider }
        return reg?.configuredModel
            ?: AiBrainCatalog.defaultModelsFor(provider).firstOrNull()?.modelId
            ?: "gemini-3.5-flash-lite"
    }

    suspend fun testConnectionAndDiscover(provider: AiProviderId): ProviderConnectionStatus {
        if (provider == AiProviderId.MULTI_BRAIN) {
            val connectedCount = _registrations.value.count {
                it.provider != AiProviderId.MULTI_BRAIN && it.status is ProviderConnectionStatus.Connected
            }
            val status = ProviderConnectionStatus.Connected(
                latencyMs = 1L,
                activeModel = "$connectedCount active brain(s) ready"
            )
            updateRegistration(provider) { it.copy(status = status) }
            return status
        }

        val adapter = adapters[provider] ?: return ProviderConnectionStatus.NotConfigured("No adapter")
        updateRegistration(provider) { it.copy(status = ProviderConnectionStatus.Connecting, lastRateLimitNote = null) }

        val status = adapter.testConnection()
        val discovered = adapter.discoverModels().getOrNull()
        updateRegistration(provider) { reg ->
            val mergedModels = if (!discovered.isNullOrEmpty()) discovered else reg.availableModels
            val activeModel = if (status is ProviderConnectionStatus.Connected) {
                reg.configuredModel ?: status.activeModel
            } else {
                reg.configuredModel
            }
            reg.copy(
                status = status,
                availableModels = mergedModels,
                configuredModel = activeModel,
                lastRateLimitNote = (status as? ProviderConnectionStatus.Error)?.message?.takeIf { it.contains("429") }
            )
        }
        return status
    }

    suspend fun generateWithProvider(
        provider: AiProviderId,
        prompt: AiBrainPrompt,
        attachments: List<MultimodalInlineAttachment> = emptyList()
    ): Result<AiBrainResponse> {
        val result = when {
            provider == AiProviderId.MULTI_BRAIN -> {
                orchestrateWithApproval(
                    prompt = prompt,
                    proposer = AiProviderId.GEMINI,
                    reviewer = firstConnectedExternalOr(AiProviderId.GEMINI),
                    verifier = AiProviderId.GEMINI
                )
            }
            provider == AiProviderId.GEMINI || attachments.isNotEmpty() -> {
                geminiAdapter.generateMultimodalResponse(prompt, attachments)
            }
            else -> {
                val adapter = adapters[provider] ?: geminiAdapter
                adapter.generateResponse(prompt)
            }
        }

        result.onSuccess { resp ->
            recordTokenUsage(provider, resp.usage)
        }.onFailure { err ->
            if (err is RateLimitException) {
                updateRegistration(provider) { it.copy(lastRateLimitNote = err.message) }
            }
        }
        return result
    }

    override suspend fun orchestrateWithApproval(
        prompt: AiBrainPrompt,
        proposer: AiProviderId,
        reviewer: AiProviderId,
        verifier: AiProviderId
    ): Result<AiBrainResponse> {
        val proposerAdapter = adapters[proposer] ?: geminiAdapter
        val reviewerAdapter = adapters[reviewer] ?: geminiAdapter
        val verifierAdapter = adapters[verifier] ?: geminiAdapter

        val stage1Prompt = prompt.copy(
            selectedModelId = if (proposer == AiProviderId.GEMINI) "gemini-3.8-flash" else selectedModelFor(proposer)
        )
        val draftRes = proposerAdapter.generateResponse(stage1Prompt)
        val draft = draftRes.getOrElse { return Result.failure(it) }

        val reviewPrompt = prompt.copy(
            promptText = "Review this proposed solution for accuracy, edge cases, and clarity. Keep feedback crisp (3-5 lines):\n\nUser Question: ${prompt.promptText}\n\nProposed Solution:\n${draft.content}",
            selectedModelId = if (reviewer == AiProviderId.GEMINI) "gemini-3.5-flash-lite" else selectedModelFor(reviewer),
            history = emptyList()
        )
        val reviewRes = reviewerAdapter.generateResponse(reviewPrompt).getOrNull()

        val verifyPrompt = prompt.copy(
            promptText = "Synthesize the final accurate answer by combining the draft and review, fixing any errors:\n\nUser Question: ${prompt.promptText}\n\nDraft (${proposer.brainLabel}):\n${draft.content}\n\nReview (${reviewer.brainLabel}):\n${reviewRes?.content ?: "No issues noted."}",
            selectedModelId = if (verifier == AiProviderId.GEMINI) "gemini-3.8-flash" else selectedModelFor(verifier),
            history = emptyList()
        )
        val finalRes = verifierAdapter.generateResponse(verifyPrompt).getOrElse { draft }

        val combinedUsage = TokenUsageSummary(
            promptTokens = draft.usage.promptTokens + (reviewRes?.usage?.promptTokens ?: 0) + finalRes.usage.promptTokens,
            completionTokens = draft.usage.completionTokens + (reviewRes?.usage?.completionTokens ?: 0) + finalRes.usage.completionTokens,
            totalTokens = draft.usage.totalTokens + (reviewRes?.usage?.totalTokens ?: 0) + finalRes.usage.totalTokens
        )
        val synthesisHeader = "[Multi-Brain: Proposer=${proposer.brainLabel} → Reviewer=${reviewer.brainLabel} → Verifier=${verifier.brainLabel}]\n\n"
        return Result.success(
            AiBrainResponse(
                provider = AiProviderId.MULTI_BRAIN,
                modelId = "multi-brain-orchestrator",
                content = synthesisHeader + finalRes.content,
                usage = combinedUsage
            )
        )
    }

    private fun firstConnectedExternalOr(fallback: AiProviderId): AiProviderId {
        return _registrations.value.firstOrNull {
            it.provider != AiProviderId.GEMINI &&
                it.provider != AiProviderId.MULTI_BRAIN &&
                it.status is ProviderConnectionStatus.Connected
        }?.provider ?: fallback
    }

    fun recordTokenUsage(provider: AiProviderId, delta: TokenUsageSummary) {
        if (delta.totalTokens <= 0 && delta.promptTokens <= 0 && delta.completionTokens <= 0) return
        updateRegistration(provider) { reg ->
            val old = reg.tokenUsage
            reg.copy(
                tokenUsage = TokenUsageSummary(
                    promptTokens = old.promptTokens + delta.promptTokens,
                    completionTokens = old.completionTokens + delta.completionTokens,
                    totalTokens = old.totalTokens + delta.totalTokens
                )
            )
        }
    }

    private inline fun updateRegistration(
        provider: AiProviderId,
        transform: (AiBrainRegistration) -> AiBrainRegistration
    ) {
        _registrations.value = _registrations.value.map { reg ->
            if (reg.provider == provider) transform(reg) else reg
        }
    }
}
