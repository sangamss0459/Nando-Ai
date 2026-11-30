package com.example.nando.aiengine

import kotlinx.coroutines.flow.Flow

enum class AiProviderId(
    val id: String,
    val displayName: String,
    val brainLabel: String,
    val description: String
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        brainLabel = "Gemini Brain",
        description = "Multimodal reasoning, long-context coding, and Firebase AI Logic ready."
    ),
    OPENAI_GPT(
        id = "openai_gpt",
        displayName = "OpenAI GPT",
        brainLabel = "GPT Brain",
        description = "General reasoning, structured analysis, and tool-use adapter slot."
    ),
    ANTHROPIC_CLAUDE(
        id = "anthropic_claude",
        displayName = "Anthropic Claude",
        brainLabel = "Claude Brain",
        description = "Deep code review, architecture synthesis, and safety-aligned analysis."
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        brainLabel = "DeepSeek Brain",
        description = "Algorithmic coding, mathematical verification, and fast reasoning."
    ),
    XAI_GROK(
        id = "xai_grok",
        displayName = "xAI Grok",
        brainLabel = "Grok Brain",
        description = "Real-time analytical critique and independent cross-verification."
    ),
    MULTI_BRAIN(
        id = "multi_brain",
        displayName = "Multi-Brain Mode",
        brainLabel = "Multi-Brain",
        description = "Coordinator dispatches propose, review, and error-check roles across approved providers."
    );

    companion object {
        fun fromId(id: String): AiProviderId =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

sealed interface ProviderConnectionStatus {
    data class NotConfigured(val reason: String) : ProviderConnectionStatus
    data object Connecting : ProviderConnectionStatus
    data class Connected(val latencyMs: Long, val activeModel: String) : ProviderConnectionStatus
    data class Error(val message: String) : ProviderConnectionStatus
}

data class AiModelDescriptor(
    val modelId: String,
    val displayName: String,
    val contextWindowTokens: Int,
    val supportsStreaming: Boolean,
    val supportsVision: Boolean
)

data class AiConversationTurn(
    val isUser: Boolean,
    val text: String
)

data class TokenUsageSummary(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

data class AiBrainRegistration(
    val provider: AiProviderId,
    val status: ProviderConnectionStatus,
    val configuredModel: String?,
    val availableModels: List<AiModelDescriptor> = emptyList(),
    val tokenUsage: TokenUsageSummary = TokenUsageSummary(),
    val lastRateLimitNote: String? = null,
    val requiresUserConsentBeforeDispatch: Boolean = true
)

data class AiBrainPrompt(
    val conversationId: String,
    val promptText: String,
    val systemInstruction: String,
    val selectedModelId: String,
    val history: List<AiConversationTurn> = emptyList()
)

data class AiBrainResponse(
    val provider: AiProviderId,
    val modelId: String,
    val content: String,
    val usage: TokenUsageSummary
)

interface AiBrainAdapter {
    val providerId: AiProviderId
    suspend fun discoverModels(): Result<List<AiModelDescriptor>>
    suspend fun testConnection(): ProviderConnectionStatus
    suspend fun generateResponse(prompt: AiBrainPrompt): Result<AiBrainResponse>
    fun streamResponse(prompt: AiBrainPrompt): Flow<String>
}

interface MultiBrainCoordinator {
    suspend fun orchestrateWithApproval(
        prompt: AiBrainPrompt,
        proposer: AiProviderId,
        reviewer: AiProviderId,
        verifier: AiProviderId
    ): Result<AiBrainResponse>
}

object AiBrainCatalog {

    val defaultGeminiModels: List<AiModelDescriptor> = listOf(
        AiModelDescriptor(
            modelId = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite (Fastest)",
            contextWindowTokens = 1_000_000,
            supportsStreaming = true,
            supportsVision = true
        ),
        AiModelDescriptor(
            modelId = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash (Balanced)",
            contextWindowTokens = 1_000_000,
            supportsStreaming = true,
            supportsVision = true
        )
    )

    fun defaultModelsFor(provider: AiProviderId): List<AiModelDescriptor> = when (provider) {
        AiProviderId.GEMINI -> defaultGeminiModels
        AiProviderId.OPENAI_GPT -> listOf(
            AiModelDescriptor("gpt-4o-mini", "GPT-4o Mini", 128_000, true, true),
            AiModelDescriptor("gpt-4o", "GPT-4o", 128_000, true, true)
        )
        AiProviderId.ANTHROPIC_CLAUDE -> listOf(
            AiModelDescriptor("claude-3-5-haiku-latest", "Claude 3.5 Haiku", 200_000, true, true),
            AiModelDescriptor("claude-3-7-sonnet-latest", "Claude 3.7 Sonnet", 200_000, true, true)
        )
        AiProviderId.DEEPSEEK -> listOf(
            AiModelDescriptor("deepseek-chat", "DeepSeek Chat", 64_000, true, false),
            AiModelDescriptor("deepseek-reasoner", "DeepSeek Reasoner", 64_000, true, false)
        )
        AiProviderId.XAI_GROK -> listOf(
            AiModelDescriptor("grok-2-latest", "Grok 2", 131_072, true, false)
        )
        AiProviderId.MULTI_BRAIN -> listOf(
            AiModelDescriptor(
                modelId = "multi-brain-orchestrator",
                displayName = "Multi-Brain Propose → Review → Verify",
                contextWindowTokens = 1_000_000,
                supportsStreaming = true,
                supportsVision = true
            )
        )
    }

    fun phaseOneRegistrations(): List<AiBrainRegistration> = AiProviderId.entries.map { provider ->
        val status = when (provider) {
            AiProviderId.GEMINI -> ProviderConnectionStatus.Connected(
                latencyMs = 0L,
                activeModel = "gemini-3.5-flash-lite (Firebase AI Logic)"
            )
            else -> ProviderConnectionStatus.NotConfigured(
                "Phase 2 Pending — Adapter interface ready; no API keys configured."
            )
        }
        AiBrainRegistration(
            provider = provider,
            status = status,
            configuredModel = if (provider == AiProviderId.GEMINI) "gemini-3.5-flash-lite" else null,
            availableModels = defaultModelsFor(provider)
        )
    }

    fun phaseTwoRegistrations(): List<AiBrainRegistration> = AiProviderId.entries.map { provider ->
        val defaultModels = defaultModelsFor(provider)
        val status = when (provider) {
            AiProviderId.GEMINI -> ProviderConnectionStatus.Connected(
                latencyMs = 0L,
                activeModel = "gemini-3.5-flash-lite (Firebase AI Logic)"
            )
            AiProviderId.MULTI_BRAIN -> ProviderConnectionStatus.Connected(
                latencyMs = 0L,
                activeModel = "Multi-Stage Coordinator (Active Brains)"
            )
            else -> ProviderConnectionStatus.NotConfigured(
                "No API key configured — add your key in Brain Control to connect."
            )
        }
        AiBrainRegistration(
            provider = provider,
            status = status,
            configuredModel = defaultModels.firstOrNull()?.modelId,
            availableModels = defaultModels
        )
    }
}
