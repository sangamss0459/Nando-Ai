package com.example.nando.plugins

import android.content.Context
import com.example.nando.aiengine.AiBrainPrompt
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.MultiBrainRegistryManager
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalRequest
import com.example.nando.core.DefaultAgentCoordinator
import com.example.nando.core.NandoAgentRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PluginUiItem(
    val descriptor: NandoPluginDescriptor,
    val isEnabled: Boolean
)

data class PluginCenterUiState(
    val plugins: List<PluginUiItem> = emptyList(),
    val agents: List<NandoAgentRole> = NandoAgentRole.entries,
    val taskPrompt: String = "",
    val routedAgent: NandoAgentRole? = null,
    val routedModuleId: String? = null,
    val agentResultMarkdown: String = "",
    val isRunningAgent: Boolean = false
)

class PluginCenterController(
    context: Context,
    private val scope: CoroutineScope,
    private val multiBrain: MultiBrainRegistryManager,
    private val approvalCoordinator: ActionApprovalCoordinator,
    private val onStatusNotice: (String) -> Unit
) {
    private val prefs = context.getSharedPreferences("nando_plugins_prefs", Context.MODE_PRIVATE)
    private val coordinator = DefaultAgentCoordinator()

    private val _state = MutableStateFlow(
        PluginCenterUiState(
            plugins = loadPluginStates(),
            agents = coordinator.registeredAgents()
        )
    )
    val state: StateFlow<PluginCenterUiState> = _state.asStateFlow()

    private var agentJob: Job? = null

    private fun loadPluginStates(): List<PluginUiItem> {
        return NandoPluginCatalog.plugins.map { desc ->
            PluginUiItem(
                descriptor = desc,
                isEnabled = prefs.getBoolean("enabled_${desc.id}", desc.enabledByDefault)
            )
        }
    }

    fun updateTaskPrompt(text: String) {
        _state.update { it.copy(taskPrompt = text) }
    }

    fun routeTaskPreview() {
        val task = _state.value.taskPrompt.trim()
        if (task.isEmpty()) {
            onStatusNotice("Describe a task to route to Nando's 10-agent coordinator.")
            return
        }
        val selected = coordinator.selectAgentForTask(task)
        val moduleId = NandoPluginCatalog.targetModuleForAgent(selected)
        _state.update {
            it.copy(
                routedAgent = selected,
                routedModuleId = moduleId
            )
        }
    }

    fun requestRunRoutedAgent(preferredProvider: AiProviderId) {
        val task = _state.value.taskPrompt.trim()
        if (task.isEmpty()) {
            onStatusNotice("Enter a task description first.")
            return
        }
        val selected = coordinator.selectAgentForTask(task)
        val moduleId = NandoPluginCatalog.targetModuleForAgent(selected)
        _state.update { it.copy(routedAgent = selected, routedModuleId = moduleId) }

        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Execute ${selected.displayName}",
                whatToDo = "Route your task to ${selected.displayName} (${selected.specialty}) and generate a plan/response.",
                whyToDo = "You tapped Run Specialist Agent in Plugin & Multi-Agent Center.",
                requiredPermissions = "Selected AI Brain network request only (no autonomous device actions).",
                potentialChanges = "Displays specialist agent guidance inside NANDO.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { executeAgentPrompt(selected, task, preferredProvider) }
            )
        )
    }

    fun requestTogglePlugin(item: PluginUiItem, enable: Boolean) {
        val actionWord = if (enable) "Enable" else "Disable"
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "$actionWord ${item.descriptor.name}",
                whatToDo = "$actionWord plugin \"${item.descriptor.name}\" (${item.descriptor.category}).",
                whyToDo = "You toggled this plugin in Plugin & Multi-Agent Center.",
                requiredPermissions = item.descriptor.permissionsUsed,
                potentialChanges = "Updates plugin active state in local preferences.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = {
                    prefs.edit().putBoolean("enabled_${item.descriptor.id}", enable).apply()
                    _state.update { current ->
                        current.copy(
                            plugins = current.plugins.map { p ->
                                if (p.descriptor.id == item.descriptor.id) p.copy(isEnabled = enable) else p
                            }
                        )
                    }
                    onStatusNotice("${item.descriptor.name} ${if (enable) "enabled" else "disabled"}.")
                }
            )
        )
    }

    private fun executeAgentPrompt(
        agent: NandoAgentRole,
        task: String,
        preferredProvider: AiProviderId
    ) {
        val provider = if (multiBrain.isProviderReady(preferredProvider)) preferredProvider else AiProviderId.GEMINI
        val modelId = multiBrain.selectedModelFor(provider)

        agentJob?.cancel()
        _state.update { it.copy(isRunningAgent = true) }
        agentJob = scope.launch {
            try {
                val res = multiBrain.generateWithProvider(
                    provider = provider,
                    prompt = AiBrainPrompt(
                        conversationId = "agent_${agent.id}",
                        promptText = "Role: ${agent.displayName}\nSpecialty: ${agent.specialty}\nUser Task: $task\n\nProvide an actionable, structured response respecting strict user confirmation rules.",
                        systemInstruction = "You are NANDO ${agent.displayName}. Be practical, concise, and never perform autonomous external actions.",
                        selectedModelId = modelId
                    )
                )
                res.onSuccess { resp ->
                    _state.update {
                        it.copy(
                            isRunningAgent = false,
                            agentResultMarkdown = "### ${agent.displayName}\n\n" + resp.content
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isRunningAgent = false,
                            agentResultMarkdown = "**Error:** ${err.localizedMessage ?: "Agent run failed."}"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isRunningAgent = false,
                        agentResultMarkdown = "**Error:** ${e.localizedMessage ?: "Failed"}"
                    )
                }
            }
        }
    }
}
