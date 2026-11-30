package com.example

import com.example.nando.aiengine.AiBrainCatalog
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.chat.ChatConversation
import com.example.nando.chat.ChatMessage
import com.example.nando.chat.ChatRepository
import com.example.nando.chat.MarkdownBlock
import com.example.nando.chat.MarkdownParser
import com.example.nando.codingstudio.CodingLanguage
import com.example.nando.codingstudio.CodingStudioHelpers
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalDecision
import com.example.nando.core.ApprovalRequest
import com.example.nando.core.DefaultAgentCoordinator
import com.example.nando.core.NandoAgentRole
import com.example.nando.core.NandoModuleCatalog
import com.example.nando.filemanager.WorkspaceDocument
import com.example.nando.filemanager.WorkspaceFileHelpers
import com.example.nando.features.CustomFeatureCategory
import com.example.nando.features.CustomFeatureDraft
import com.example.nando.features.CustomFeatureHelpers
import com.example.nando.features.NandoCustomFeature
import com.example.nando.memory.MemoryCategory
import com.example.nando.memory.MemoryGuard
import com.example.nando.memory.MemoryRecord
import com.example.nando.plugins.NandoPluginCatalog
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import com.example.nando.settings.VoicePreset
import com.example.nando.voiceengine.VoiceProfileInfo
import com.example.nando.voiceengine.VoiceProfileScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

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
    fun `phase two multi-brain catalog exposes gemini and multi-brain connected while unconfigured external stay offline`() {
        val registrations = AiBrainCatalog.phaseTwoRegistrations()
        assertEquals(6, registrations.size)
        val gemini = registrations.first { it.provider == AiProviderId.GEMINI }
        val multiBrain = registrations.first { it.provider == AiProviderId.MULTI_BRAIN }
        assertTrue(gemini.status is ProviderConnectionStatus.Connected)
        assertTrue(multiBrain.status is ProviderConnectionStatus.Connected)
        assertEquals(4, registrations.count { it.status is ProviderConnectionStatus.NotConfigured })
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
    fun `all 9 nando modules across phases 1 to 8 are active`() {
        assertEquals(5, MemoryCategory.entries.size)
        assertEquals(9, NandoModuleCatalog.modules.size)
        assertTrue(NandoModuleCatalog.modules.all { it.status.isActive })
    }

    @Test
    fun `memory guard blocks secrets and filters or exports records cleanly`() {
        assertTrue(MemoryGuard.containsSensitiveSecret("my key is sk-abcdef123456"))
        assertTrue(MemoryGuard.containsSensitiveSecret("token: ghp_abc123456789"))
        assertTrue(MemoryGuard.containsSensitiveSecret("password=mySecretValue"))
        assertFalse(MemoryGuard.containsSensitiveSecret("Prefer Hinglish replies at 1.1x speed"))

        val records = listOf(
            MemoryRecord("1", MemoryCategory.LONG_TERM, "Language Preference", "Use Hinglish", 10L, 20L, true),
            MemoryRecord("2", MemoryCategory.PROJECT, "HUD Color", "Neon Blue Cyan", 15L, 30L, true)
        )
        val filtered = MemoryGuard.filterMemories(records, "hinglish", MemoryCategory.LONG_TERM)
        assertEquals(1, filtered.size)
        assertEquals("1", filtered.first().id)

        val json = MemoryGuard.formatMemoriesJson(records)
        assertTrue(json.contains("\"Language Preference\""))
        assertTrue(json.contains("\"PROJECT\""))
    }

    @Test
    fun `coding studio supports 15 languages and extracts fenced code blocks`() {
        assertEquals(15, CodingLanguage.entries.size)
        val reply = """
            Here is the code:
            ```kotlin
            fun add(a: Int, b: Int) = a + b
            ```
        """.trimIndent()
        val code = CodingStudioHelpers.extractPrimaryCodeBlock(reply)
        assertEquals("fun add(a: Int, b: Int) = a + b", code)
    }

    @Test
    fun `file manager builds valid zip archive bytes with sanitized names`() {
        val docs = listOf(
            WorkspaceDocument(displayName = "../notes.md", mimeType = "text/markdown", sizeBytes = 5, textContent = "hello", isImportedFromSaf = false),
            WorkspaceDocument(displayName = "notes.md", mimeType = "text/markdown", sizeBytes = 5, textContent = "world", isImportedFromSaf = false)
        )
        val zipBytes = WorkspaceFileHelpers.buildZipArchiveBytes(docs)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.bufferedReader(Charsets.UTF_8).readText()
                entry = zis.nextEntry
            }
        }
        assertEquals(2, entries.size)
        assertTrue(entries.keys.none { it.contains("..") })
        assertTrue(entries.values.contains("hello"))
        assertTrue(entries.values.contains("world"))
    }

    @Test
    fun `plugin catalog exposes 8 plugins and maps every agent to a module`() {
        assertEquals(8, NandoPluginCatalog.plugins.size)
        NandoAgentRole.entries.forEach { role ->
            val moduleId = NandoPluginCatalog.targetModuleForAgent(role)
            assertEquals(moduleId, NandoModuleCatalog.findById(moduleId).id)
        }
    }

    @Test
    fun `markdown parser extracts headings bullets and fenced code blocks`() {
        val sample = """
            # Nando Sample
            - First point
            ```kotlin
            fun greet() = println("Hi")
            ```
            Done.
        """.trimIndent()

        val blocks = MarkdownParser.parse(sample)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertTrue(blocks[1] is MarkdownBlock.BulletItem)
        val code = blocks[2] as MarkdownBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertTrue(code.code.contains("println"))
        assertTrue(blocks[3] is MarkdownBlock.Paragraph)
    }

    @Test
    fun `chat repository exports conversation to clean markdown`() {
        val conv = ChatConversation(
            title = "Kotlin Architecture",
            providerId = AiProviderId.GEMINI,
            modelId = "gemini-3.5-flash-lite",
            messages = listOf(
                ChatMessage(isUser = true, text = "Hello Nando"),
                ChatMessage(isUser = false, text = "Namaste! Kaise madad karoon?", modelId = "gemini-3.5-flash-lite")
            )
        )
        val md = ChatRepository.exportConversationToMarkdown(conv)
        assertTrue(md.contains("# Kotlin Architecture"))
        assertTrue(md.contains("### You"))
        assertTrue(md.contains("Hello Nando"))
        assertTrue(md.contains("### NANDO (gemini-3.5-flash-lite)"))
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

    @Test
    fun `custom feature forge parses AI blueprints quick prompts json and blocks secrets`() {
        val prompts = CustomFeatureHelpers.parseQuickPrompts(" - Plan Sprint | * Debug Crash \n Write Tests | Extra")
        assertEquals(3, prompts.size)
        assertEquals("Plan Sprint", prompts[0])
        assertEquals("Debug Crash", prompts[1])
        assertEquals("Write Tests", prompts[2])

        val rawBlueprint = """
            NAME: Fitness Coach Pro
            CATEGORY: VOICE_COACH
            DESCRIPTION: Tracks workouts and builds daily routines.
            INSTRUCTIONS: Act as an energetic fitness coach. Always ask 'May I proceed?' before external actions.
            PROMPTS: Build 20-min workout|High protein meal plan|Track today's run
        """.trimIndent()
        val draft = CustomFeatureHelpers.parseAiFeatureBlueprint(rawBlueprint, "fitness coach")
        assertEquals("Fitness Coach Pro", draft.name)
        assertEquals(CustomFeatureCategory.VOICE_COACH, draft.category)
        assertTrue(draft.systemPrompt.contains("fitness coach"))
        assertEquals(3, CustomFeatureHelpers.parseQuickPrompts(draft.quickPromptsRaw).size)

        assertTrue(
            CustomFeatureHelpers.containsBlockedSecret(
                CustomFeatureDraft(
                    name = "Bad Feature",
                    systemPrompt = "Use token ghp_secret1234567890"
                )
            )
        )
        assertFalse(CustomFeatureHelpers.containsBlockedSecret(draft))

        val feature = NandoCustomFeature(
            id = "feat-1",
            name = draft.name,
            category = draft.category,
            description = draft.description,
            systemPrompt = draft.systemPrompt,
            quickPrompts = CustomFeatureHelpers.parseQuickPrompts(draft.quickPromptsRaw)
        )
        val json = CustomFeatureHelpers.formatFeaturesJson(listOf(feature))
        assertTrue(json.contains("\"Fitness Coach Pro\""))
        assertTrue(json.contains("\"VOICE_COACH\""))
    }

    @Test
    fun `phase three voice presets and module metadata stay valid`() {
        assertEquals(4, VoicePreset.entries.size)
        VoicePreset.entries.forEach { preset ->
            assertTrue(preset.speed in 0.6f..1.6f)
            assertTrue(preset.pitch in 0.7f..1.4f)
        }
        val voiceModule = NandoModuleCatalog.findById("voice_engine")
        assertTrue(voiceModule.status.isActive)
        assertEquals("Phase 5 Active", voiceModule.phase)

        val profile = VoiceProfileInfo(
            name = "en-in-x-ene-local",
            displayLabel = "English • ene-local",
            languageTag = "en-IN",
            isFemaleLikely = true
        )
        assertTrue(profile.isFemaleLikely)
        assertEquals("en-IN", profile.languageTag)

        assertFalse(VoiceProfileScorer.isFemaleVoiceName("en-in-x-end-local"))
        assertFalse(VoiceProfileScorer.isFemaleVoiceName("en-in-x-ene-local"))
        assertTrue(VoiceProfileScorer.isFemaleVoiceName("en-in-x-ena-local"))
        assertTrue(VoiceProfileScorer.isFemaleVoiceName("hi-in-x-hia-local"))
        assertTrue(VoiceProfileScorer.isFemaleVoiceName("en-us-x-sfg-local"))

        val femaleScore = VoiceProfileScorer.scoreVoice("hi-in-x-hia-local", "hi", "IN", "hi", 400)
        val maleScore = VoiceProfileScorer.scoreVoice("hi-in-x-hid-local", "hi", "IN", "hi", 400)
        assertTrue(femaleScore > maleScore)
    }
}
