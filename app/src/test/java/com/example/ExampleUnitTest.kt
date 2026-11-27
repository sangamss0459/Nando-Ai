package com.example

import com.example.nando.aiengine.AiBrainCatalog
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalDecision
import com.example.nando.core.ApprovalRequest
import com.example.nando.core.DefaultAgentCoordinator
import com.example.nando.core.ModulePhaseStatus
import com.example.nando.core.NandoAgentRole
import com.example.nando.core.NandoModuleCatalog
import com.example.nando.memory.MemoryCategory
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `approval coordinator never executes before explicit user confirmation`() {
        val coordinator = ActionApprovalCoordinator()
        var executed = false

        coordinator.requestApproval(
            ApprovalRequest(
                title = "Open External Browser",
                whatToDo = "Open browser",
                whyToDo = "User clicked Browse Web",
                requiredPermissions = "None",
                potentialChanges = "Opens browser",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { executed = true }
            )
        )

        assertFalse("Action must not execute before approval", executed)
        coordinator.denyCurrent()
        assertFalse("Action must not execute after denial", executed)
        assertNull(coordinator.pendingRequest.value)
        assertEquals(ApprovalDecision.DENIED, coordinator.auditLog.value.first().decision)
    }

    @Test
    fun `approval coordinator executes once only after explicit approval`() {
        val coordinator = ActionApprovalCoordinator()
        var executedCount = 0

        coordinator.requestApproval(
            ApprovalRequest(
                title = "Open YouTube",
                whatToDo = "Launch YouTube",
                whyToDo = "User requested YouTube",
                requiredPermissions = "Intent",
                potentialChanges = "Foreground switch",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { executedCount += 1 }
            )
        )

        coordinator.approveCurrent()
        assertEquals(1, executedCount)
        assertNull(coordinator.pendingRequest.value)
        assertEquals(ApprovalDecision.APPROVED, coordinator.auditLog.value.first().decision)
    }

    @Test
    fun `multi-brain catalog exposes gemini connected and other modes not configured`() {
        val registrations = AiBrainCatalog.phaseOneRegistrations()
        assertEquals(6, registrations.size)
        val gemini = registrations.first { it.provider == AiProviderId.GEMINI }
        assertTrue(gemini.status is ProviderConnectionStatus.Connected)
        assertEquals(5, registrations.count { it.status is ProviderConnectionStatus.NotConfigured })
        assertEquals(AiProviderId.GEMINI, AiProviderId.fromId("gemini"))
        assertEquals(AiProviderId.MULTI_BRAIN, AiProviderId.fromId("multi_brain"))
    }

    @Test
    fun `agent coordinator registers all 10 specialized agents and routes tasks`() {
        val coordinator = DefaultAgentCoordinator()
        assertEquals(10, coordinator.registeredAgents().size)
        assertEquals(NandoAgentRole.CODING, coordinator.selectAgentForTask("Write Kotlin code"))
        assertEquals(
            NandoAgentRole.CYBERSECURITY,
            coordinator.selectAgentForTask("Run OWASP security audit")
        )
        assertEquals(NandoAgentRole.MEMORY, coordinator.selectAgentForTask("Remember this layout"))
    }

    @Test
    fun `module catalog and 5 memory categories reflect phase 1 architecture`() {
        assertEquals(5, MemoryCategory.entries.size)
        assertEquals(
            ModulePhaseStatus.ACTIVE_PHASE_1,
            NandoModuleCatalog.findById("device_control").status
        )
        assertEquals(
            ModulePhaseStatus.ARCHITECTURE_READY,
            NandoModuleCatalog.findById("ai_engine").status
        )
        assertEquals(
            ModulePhaseStatus.PLANNED,
            NandoModuleCatalog.findById("coding_studio").status
        )
    }

    @Test
    fun `settings enums resolve language and personality identifiers safely`() {
        assertEquals(AssistantLanguage.HINGLISH, AssistantLanguage.fromId("hinglish"))
        assertEquals(AssistantLanguage.ENGLISH, AssistantLanguage.fromId("unknown"))
        assertEquals(
            AssistantPersonality.CONCISE_TACTICAL,
            AssistantPersonality.fromId("concise_tactical")
        )
        assertEquals(
            com.example.nando.voiceengine.VoiceInputMode.DIRECT_AUDIO,
            com.example.nando.voiceengine.VoiceInputMode.fromId("direct_audio")
        )
        assertEquals(
            com.example.nando.voiceengine.VoiceInputMode.SYSTEM_STT,
            com.example.nando.voiceengine.VoiceInputMode.fromId("system_stt")
        )
    }
}
