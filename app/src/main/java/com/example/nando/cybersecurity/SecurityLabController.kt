package com.example.nando.cybersecurity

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SecurityLabUiState(
    val selectedMode: SecurityAuditMode = SecurityAuditMode.OWASP_CODE_AUDIT,
    val targetLabel: String = "My Authorized App / Learning Lab",
    val ownershipConfirmed: Boolean = true,
    val artifactInput: String = "",
    val reportMarkdown: String = "",
    val isAuditing: Boolean = false
)

class SecurityLabController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val _state = MutableStateFlow(SecurityLabUiState())
    val state: StateFlow<SecurityLabUiState> = _state.asStateFlow()

    private var auditJob: Job? = null

    fun selectMode(mode: SecurityAuditMode) {
        _state.update { it.copy(selectedMode = mode) }
    }

    fun updateTargetLabel(label: String) {
        _state.update { it.copy(targetLabel = label) }
    }

    fun setOwnershipConfirmed(confirmed: Boolean) {
        _state.update { it.copy(ownershipConfirmed = confirmed) }
    }

    fun updateArtifactInput(input: String) {
        _state.update { it.copy(artifactInput = input) }
    }

    fun importArtifactFromUri(uri: Uri) {
        scope.launch {
            val meta = ChatAttachmentLoader.inspectUri(context, uri, forceImage = false)
            if (meta == null || meta.textExtract.isNullOrBlank()) {
                onStatusNotice("Could not read text from the selected file.")
                return@launch
            }
            _state.update {
                it.copy(
                    targetLabel = meta.displayName,
                    artifactInput = meta.textExtract
                )
            }
            onStatusNotice("Loaded ${meta.displayName} into Security Lab.")
        }
    }

    fun requestRunDefensiveAudit(preferredProvider: AiProviderId) {
        val current = _state.value
        if (!current.ownershipConfirmed) {
            onStatusNotice("Please check the authorization confirmation box above first.")
            return
        }
        val target = current.targetLabel.trim().ifEmpty { "My Authorized Target" }
        val artifact = current.artifactInput.trim().ifEmpty {
            if (target != "My Authorized App / Learning Lab" && target.isNotBlank()) {
                "User request / topic for ${current.selectedMode.title}: $target"
            } else {
                ""
            }
        }
        if (artifact.isEmpty()) {
            onStatusNotice("Type your security question, or paste code/config/logs above.")
            return
        }

        executeAudit(current.selectedMode, target, artifact, preferredProvider)
    }

    fun stopAudit() {
        auditJob?.cancel()
        _state.update { it.copy(isAuditing = false) }
    }

    private fun executeAudit(
        mode: SecurityAuditMode,
        target: String,
        artifact: String,
        preferredProvider: AiProviderId
    ) {
        val provider = if (multiBrain.isProviderReady(preferredProvider)) preferredProvider else AiProviderId.GEMINI
        val modelId = multiBrain.selectedModelFor(provider)

        val promptText = """
            Phase 8 Security & Ethical Hacking Lab Mode: ${mode.title}
            Authorized Context / Target: $target
            
            User Input / Artifact / Question:
            $artifact
            
            Fulfill the user's request directly and helpfully:
            - If the user pasted code, config, AndroidManifest, or logs: identify real vulnerabilities (OWASP/CWE), severity, and exact secure code fixes.
            - If the user asked a cybersecurity or ethical-hacking question, checklist, or defense concept: explain clearly with practical authorized testing & hardening steps in English/Hinglish matching their message.
            - Keep guidance educational and defensive (never produce unauthorized attack payloads or malware).
        """.trimIndent()

        auditJob?.cancel()
        _state.update { it.copy(isAuditing = true) }

        auditJob = scope.launch {
            try {
                val res = multiBrain.generateWithProvider(
                    provider = provider,
                    prompt = AiBrainPrompt(
                        conversationId = "security_${mode.id}",
                        promptText = promptText,
                        systemInstruction = "You are NANDO Ethical Hacking & Defensive Security Expert. Always help the user directly with authorized security audits, OWASP checks, defensive hardening, and cybersecurity education. Do not unnecessarily refuse benign or educational security requests.",
                        selectedModelId = modelId
                    )
                )
                res.onSuccess { resp ->
                    _state.update {
                        it.copy(
                            isAuditing = false,
                            reportMarkdown = "# Defensive Security Report — $target\n\n" + resp.content
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isAuditing = false,
                            reportMarkdown = "**Audit failed (${provider.brainLabel}):** ${err.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isAuditing = false,
                        reportMarkdown = "**Error:** ${e.localizedMessage ?: "Audit failed."}"
                    )
                }
            }
        }
    }
}
