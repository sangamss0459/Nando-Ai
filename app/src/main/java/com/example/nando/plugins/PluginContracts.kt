package com.example.nando.plugins

import com.example.nando.core.NandoAgentRole

data class NandoPluginDescriptor(
    val id: String,
    val name: String,
    val category: String,
    val phaseTag: String,
    val targetModuleId: String,
    val permissionsUsed: String,
    val description: String,
    val enabledByDefault: Boolean = true
)

object NandoPluginCatalog {
    val plugins: List<NandoPluginDescriptor> = listOf(
        NandoPluginDescriptor(
            id = "plugin_chat",
            name = "Text Chat & Multimodal Studio",
            category = "Conversation",
            phaseTag = "Phase 2",
            targetModuleId = "chat",
            permissionsUsed = "Photo Picker / SAF (zero storage perms)",
            description = "Markdown chat threads, code blocks, image/PDF understanding, and Markdown export."
        ),
        NandoPluginDescriptor(
            id = "plugin_multi_brain",
            name = "Multi-Brain AI Orchestrator",
            category = "AI Engine",
            phaseTag = "Phase 3",
            targetModuleId = "ai_engine",
            permissionsUsed = "INTERNET",
            description = "Coordinates Gemini, OpenAI, Claude, DeepSeek & Grok in Proposer → Reviewer → Verifier flow."
        ),
        NandoPluginDescriptor(
            id = "plugin_voice",
            name = "Female Voice-to-Voice Engine",
            category = "Audio & Speech",
            phaseTag = "Phase 5",
            targetModuleId = "voice_engine",
            permissionsUsed = "RECORD_AUDIO (on tap only)",
            description = "English, Hindi & Hinglish speech capture + natural female TTS voice playback."
        ),
        NandoPluginDescriptor(
            id = "plugin_memory",
            name = "5-Tier Consent Memory",
            category = "Memory",
            phaseTag = "Phase 6",
            targetModuleId = "memory",
            permissionsUsed = "App-private filesDir (secret-guarded)",
            description = "Consent-gated Session, Short-Term, Long-Term, Project & Reference memories."
        ),
        NandoPluginDescriptor(
            id = "plugin_coding",
            name = "15-Language Coding Studio",
            category = "Developer Tools",
            phaseTag = "Phase 7",
            targetModuleId = "coding_studio",
            permissionsUsed = "SAF CreateDocument / OpenDocument",
            description = "Architecture plans, code generation, code review, and static dry-run trace."
        ),
        NandoPluginDescriptor(
            id = "plugin_security",
            name = "Authorized Defensive Security Lab",
            category = "Cybersecurity",
            phaseTag = "Phase 8",
            targetModuleId = "cybersecurity",
            permissionsUsed = "Explicit ownership attestation + Approval Gate",
            description = "OWASP source audit, Manifest hardening, and defensive log triage."
        ),
        NandoPluginDescriptor(
            id = "plugin_device_comms",
            name = "Device Launcher & Comms Drafts",
            category = "Android System",
            phaseTag = "Phase 9",
            targetModuleId = "device_control",
            permissionsUsed = "Official Android Intents (never auto-sends)",
            description = "Approval-gated WhatsApp/Email/SMS draft composers, web search, and app launch."
        ),
        NandoPluginDescriptor(
            id = "plugin_file_zip",
            name = "SAF File & ZIP Packager",
            category = "Files",
            phaseTag = "Phase 10",
            targetModuleId = "file_manager",
            permissionsUsed = "Zero-permission Android SAF",
            description = "Permitted document browsing, AI summarization, note creation, and real ZIP export."
        )
    )

    fun targetModuleForAgent(role: NandoAgentRole): String = when (role) {
        NandoAgentRole.GENERAL_ASSISTANT, NandoAgentRole.RESEARCH -> "chat"
        NandoAgentRole.CODING, NandoAgentRole.SOFTWARE_ARCHITECT -> "coding_studio"
        NandoAgentRole.CYBERSECURITY -> "cybersecurity"
        NandoAgentRole.VOICE -> "voice_engine"
        NandoAgentRole.MEMORY -> "memory"
        NandoAgentRole.FILE -> "file_manager"
        NandoAgentRole.DEVICE_CONTROL -> "device_control"
        NandoAgentRole.PROJECT_MANAGER -> "plugins"
    }
}
