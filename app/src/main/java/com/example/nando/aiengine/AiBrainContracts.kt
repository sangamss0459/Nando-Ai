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

data class TokenUsageSummary(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

data class AiBrainRegistration(
    val provider: AiProviderId,
    val status: ProviderConnectionStatus,
    val configuredModel: String?,
    val tokenUsage: TokenUsageSummary = TokenUsageSummary(),
    val requiresUserConsentBeforeDispatch: Boolean = true
)

data class AiBrainPrompt(
    val conversationId: String,
    val promptText: String,
    val systemInstruction: String,
    val selectedModelId: String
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
    fun phaseOneRegistrations(): List<AiBrainRegistration> = AiProviderId.entries.map { provider ->
        val status = when (provider) {
            AiProviderId.GEMINI -> ProviderConnectionStatus.Connected(
                latencyMs = 0L,
                activeModel = "gemini-3.8-flash (Firebase AI Logic)"
            )
            else -> ProviderConnectionStatus.NotConfigured(
                "Phase 2 Pending — Adapter interface ready; no API keys configured."
            )
        }
        AiBrainRegistration(
            provider = provider,
            status = status,
            configuredModel = if (provider == AiProviderId.GEMINI) "gemini-3.8-flash" else null
        )
    }
}
