package com.example.nando.features

import android.content.Context
import com.example.nando.aiengine.AiBrainPrompt
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.MultiBrainRegistryManager
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CustomFeatureUiState(
    val features: List<NandoCustomFeature> = emptyList(),
    val activeVoiceFeatureId: String? = null,
    val isDesigningWithAi: Boolean = false,
    val aiSuggestedDraft: CustomFeatureDraft? = null
) {
    val enabledFeatures: List<NandoCustomFeature>
        get() = features.filter { it.isEnabled }

    val hudPinnedFeatures: List<NandoCustomFeature>
        get() = features.filter { it.isEnabled && it.pinToHud }

    val activeVoiceFeature: NandoCustomFeature?
        get() = features.firstOrNull { it.id == activeVoiceFeatureId && it.isEnabled }
}

class CustomFeatureController(
    context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val repository = CustomFeatureRepository(context)
    private val _state = MutableStateFlow(CustomFeatureUiState())
    val state: StateFlow<CustomFeatureUiState> = _state.asStateFlow()

    init {
        scope.launch {
            val loaded = repository.loadFeatures()
            _state.update { it.copy(features = loaded) }
        }
    }

    fun clearAiDraft() {
        _state.update { it.copy(aiSuggestedDraft = null) }
    }

    fun setActiveVoiceFeature(featureId: String?) {
        _state.update { it.copy(activeVoiceFeatureId = featureId) }
        val selected = _state.value.features.firstOrNull { it.id == featureId }
        onStatusNotice(
            if (selected != null) "Voice mode switched to feature: ${selected.name}"
            else "Voice mode returned to standard NANDO."
        )
    }

    fun designFeatureWithAi(idea: String, preferredProvider: AiProviderId) {
        val cleanIdea = idea.trim()
        if (cleanIdea.isEmpty()) {
            onStatusNotice("Describe the new Nando feature you want to build.")
            return
        }
        val provider = if (multiBrain.isProviderReady(preferredProvider)) preferredProvider else AiProviderId.GEMINI
        val modelId = multiBrain.selectedModelFor(provider)

        _state.update { it.copy(isDesigningWithAi = true) }
        scope.launch {
            try {
                val res = multiBrain.generateWithProvider(
                    provider = provider,
                    prompt = AiBrainPrompt(
                        conversationId = "feature_forge_design",
                        promptText = """
                            Design a custom NANDO AI Feature based on this user request: "$cleanIdea"
                            Reply strictly in these 5 lines (plain text, no markdown):
                            NAME: <short 2-4 word feature title>
                            CATEGORY: <PRODUCTIVITY | CODING_TECH | VOICE_COACH | STUDY_RESEARCH | AUTOMATION_WORKFLOW | CREATIVE>
                            DESCRIPTION: <1 clear sentence explaining what this feature does>
                            INSTRUCTIONS: <detailed system prompt instructions telling Nando how to behave as this feature and answer quickly and directly>
                            PROMPTS: <3 short starter prompts separated by |>
                        """.trimIndent(),
                        systemInstruction = "You design clean, safe, helpful custom AI skill blueprints for NANDO AI.",
                        selectedModelId = modelId
                    )
                )
                res.onSuccess { resp ->
                    val parsed = CustomFeatureHelpers.parseAiFeatureBlueprint(resp.content, cleanIdea)
                    _state.update {
                        it.copy(
                            isDesigningWithAi = false,
                            aiSuggestedDraft = parsed.copy(preferredProvider = provider)
                        )
                    }
                    onStatusNotice("AI designed '${parsed.name}'! Review and save to activate.")
                }.onFailure { err ->
                    _state.update { it.copy(isDesigningWithAi = false) }
                    onStatusNotice(err.localizedMessage ?: "Failed to generate feature blueprint.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isDesigningWithAi = false) }
                onStatusNotice(e.localizedMessage ?: "Feature design failed.")
            }
        }
    }

    fun requestSaveFeature(existingId: String?, draft: CustomFeatureDraft) {
        val cleanName = draft.name.trim()
        val cleanPrompt = draft.systemPrompt.trim()
        if (cleanName.isEmpty() || cleanPrompt.isEmpty()) {
            onStatusNotice("Feature Name and AI Behavior Instructions are required.")
            return
        }
        if (CustomFeatureHelpers.containsBlockedSecret(draft)) {
            onStatusNotice("Blocked: Never put API keys, tokens, or passwords inside custom features.")
            return
        }

        val actionWord = if (existingId == null) "Add New Feature" else "Update Feature"
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "$actionWord: $cleanName",
                whatToDo = "Save custom Nando feature \"$cleanName\" (${draft.category.displayName}) into Phase 2 & HUD.",
                whyToDo = "You designed this custom capability to make Nando more advanced.",
                requiredPermissions = "App-private JSON feature registry only.",
                potentialChanges = if (draft.pinToHud) {
                    "Adds/updates \"$cleanName\" in Phase 2 Chat Studio and pins it to your Home HUD."
                } else {
                    "Adds/updates \"$cleanName\" in Phase 2 Chat Studio."
                },
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    val feature = NandoCustomFeature(
                        id = existingId ?: UUID.randomUUID().toString(),
                        name = cleanName.take(40),
                        category = draft.category,
                        description = draft.description.trim().ifBlank { cleanName },
                        systemPrompt = cleanPrompt,
                        quickPrompts = CustomFeatureHelpers.parseQuickPrompts(draft.quickPromptsRaw),
                        preferredProvider = draft.preferredProvider,
                        speakRepliesAloud = draft.speakRepliesAloud,
                        pinToHud = draft.pinToHud,
                        isEnabled = true
                    )
                    val updated = if (existingId == null) {
                        listOf(feature) + _state.value.features
                    } else {
                        _state.value.features.map { if (it.id == existingId) feature else it }
                    }
                    _state.update { it.copy(features = updated) }
                    scope.launch { repository.saveFeatures(updated) }
                    onStatusNotice("Feature '${feature.name}' is now active in Nando!")
                }
            )
        )
    }

    fun requestToggleFeature(feature: NandoCustomFeature, enabled: Boolean) {
        val verb = if (enabled) "Enable" else "Disable"
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "$verb ${feature.name}",
                whatToDo = "$verb custom Nando feature \"${feature.name}\".",
                whyToDo = "You toggled this custom feature.",
                requiredPermissions = "Local feature registry update.",
                potentialChanges = "Updates availability in Chat Studio and HUD.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    val updated = _state.value.features.map {
                        if (it.id == feature.id) it.copy(isEnabled = enabled) else it
                    }
                    val nextVoiceId = if (!enabled && _state.value.activeVoiceFeatureId == feature.id) {
                        null
                    } else {
                        _state.value.activeVoiceFeatureId
                    }
                    _state.update { it.copy(features = updated, activeVoiceFeatureId = nextVoiceId) }
                    scope.launch { repository.saveFeatures(updated) }
                }
            )
        )
    }

    fun requestTogglePinHud(feature: NandoCustomFeature) {
        val nextPin = !feature.pinToHud
        val verb = if (nextPin) "Pin to HUD" else "Unpin from HUD"
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "$verb: ${feature.name}",
                whatToDo = "$verb custom feature \"${feature.name}\".",
                whyToDo = "You tapped HUD Pin toggle in Feature Builder.",
                requiredPermissions = "Local feature registry update.",
                potentialChanges = if (nextPin) "Shows shortcut on Home HUD." else "Removes shortcut from Home HUD.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    val updated = _state.value.features.map {
                        if (it.id == feature.id) it.copy(pinToHud = nextPin) else it
                    }
                    _state.update { it.copy(features = updated) }
                    scope.launch { repository.saveFeatures(updated) }
                }
            )
        )
    }

    fun requestDeleteFeature(feature: NandoCustomFeature) {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Delete ${feature.name}",
                whatToDo = "Permanently remove custom feature \"${feature.name}\".",
                whyToDo = "You tapped Delete on this feature.",
                requiredPermissions = "Local feature registry write.",
                potentialChanges = "Deletes this custom feature configuration.",
                riskLevel = ActionRiskLevel.HIGH,
                onApproved = {
                    val updated = _state.value.features.filterNot { it.id == feature.id }
                    val nextVoiceId = if (_state.value.activeVoiceFeatureId == feature.id) null else _state.value.activeVoiceFeatureId
                    _state.update { it.copy(features = updated, activeVoiceFeatureId = nextVoiceId) }
                    scope.launch { repository.saveFeatures(updated) }
                    onStatusNotice("Deleted feature '${feature.name}'.")
                }
            )
        )
    }

    fun requestImportFeatureJson(rawJson: String) {
        val parsed = repository.parseImportJson(rawJson).getOrElse {
            onStatusNotice(it.localizedMessage ?: "Invalid Feature JSON.")
            return
        }
        val hasSecret = parsed.any {
            CustomFeatureHelpers.containsBlockedSecret(
                CustomFeatureDraft(
                    name = it.name,
                    description = it.description,
                    systemPrompt = it.systemPrompt,
                    quickPromptsRaw = it.quickPrompts.joinToString("|")
                )
            )
        }
        if (hasSecret) {
            onStatusNotice("Import blocked: JSON contains sensitive API keys or passwords.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Import ${parsed.size} Custom Feature(s)",
                whatToDo = "Add ${parsed.size} imported feature(s) to Nando's Phase 2 Feature Forge.",
                whyToDo = "You pasted/selected a Nando Feature JSON pack to import.",
                requiredPermissions = "Local feature registry write.",
                potentialChanges = "Adds: ${parsed.joinToString { it.name }}",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = {
                    val merged = (parsed + _state.value.features).distinctBy { it.id }
                    _state.update { it.copy(features = merged) }
                    scope.launch { repository.saveFeatures(merged) }
                    onStatusNotice("Imported ${parsed.size} Nando feature(s).")
                }
            )
        )
    }

    fun exportAllJson(): String = CustomFeatureHelpers.formatFeaturesJson(_state.value.features)
}
