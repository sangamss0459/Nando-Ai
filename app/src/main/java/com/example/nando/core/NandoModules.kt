package com.example.nando.core

enum class ModulePhaseStatus(val label: String) {
    ACTIVE_PHASE_1("Active"),
    ACTIVE_PHASE_2("Active"),
    ACTIVE("Active"),
    ARCHITECTURE_READY("Architecture Ready"),
    PLANNED("Planned");

    val isActive: Boolean
        get() = this == ACTIVE_PHASE_1 || this == ACTIVE_PHASE_2 || this == ACTIVE
}

data class NandoModuleInfo(
    val id: String,
    val title: String,
    val packageName: String,
    val phase: String,
    val status: ModulePhaseStatus,
    val summary: String,
    val capabilities: List<String>,
    val safetyRule: String
)

object NandoModuleCatalog {
    val modules: List<NandoModuleInfo> = listOf(
        NandoModuleInfo(
            id = "chat",
            title = "Text Chat Studio",
            packageName = "com.example.nando.chat",
            phase = "Phase 2 Active",
            status = ModulePhaseStatus.ACTIVE_PHASE_2,
            summary = "Dedicated text-to-text workspace with markdown, code blocks, search, export, attachments, custom Feature Forge skills, and per-conversation model switching.",
            capabilities = listOf(
                "In-app Custom Feature Forge & AI Auto-Builder",
                "Conversation history & rename/delete/search",
                "Markdown & syntax-styled code blocks with copy",
                "Image & document understanding with user consent",
                "Per-conversation AI Brain & model selection"
            ),
            safetyRule = "User prompts and attachments are never sent to external AI providers without provider configuration and explicit consent."
        ),
        NandoModuleInfo(
            id = "ai_engine",
            title = "Multi-Brain AI Engine",
            packageName = "com.example.nando.aiengine",
            phase = "Phase 3 Active",
            status = ModulePhaseStatus.ACTIVE_PHASE_2,
            summary = "Independent adapters for Gemini, OpenAI GPT, Anthropic Claude, DeepSeek, xAI Grok, and Multi-Brain propose/review/verify orchestration.",
            capabilities = listOf(
                "Independent AiBrainAdapter per provider",
                "Automatic model discovery & live connection testing",
                "Token usage & HTTP 429 rate-limit tracking",
                "Multi-Brain propose / review / verify coordinator"
            ),
            safetyRule = "Zero fabricated API responses. Disconnected providers remain clearly marked as not configured."
        ),
        NandoModuleInfo(
            id = "voice_engine",
            title = "Female Voice Studio",
            packageName = "com.example.nando.voiceengine",
            phase = "Phase 5 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "Dedicated Phase 5 voice-to-voice studio with English, Hindi & Hinglish female voices, presets, installed TTS voice picker, and instant interruption.",
            capabilities = listOf(
                "Direct Gemini Mic & Android SpeechRecognizer STT",
                "On-device installed female TTS voice profile picker",
                "1-tap Voice Presets (Warm, Crisp JARVIS, Fast, Gentle)",
                "English, Hindi, and Hinglish speech calibration",
                "Hands-free continuous loop & instant Stop Speaking"
            ),
            safetyRule = "Never activates the microphone secretly or records continuously without explicit user consent."
        ),
        NandoModuleInfo(
            id = "memory",
            title = "5-Tier Memory Center",
            packageName = "com.example.nando.memory",
            phase = "Phase 6 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "Consent-based persistent memory across Session, Short-Term, Long-Term, Project, and Reference categories.",
            capabilities = listOf(
                "View, search, add, edit, delete, and export memories",
                "Pause memory & secret-guard protection",
                "AI memory suggestion with mandatory approval",
                "Strict exclusion of API keys and passwords"
            ),
            safetyRule = "Nando asks 'May I proceed?' before saving, editing, or deleting permanent memories. Memory never grants action permission."
        ),
        NandoModuleInfo(
            id = "coding_studio",
            title = "Coding & Software Studio",
            packageName = "com.example.nando.codingstudio",
            phase = "Phase 7 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "15-language programming workspace with multi-file editor tabs, architecture planning, AI code review, and SAF export.",
            capabilities = listOf(
                "Kotlin, Python, TypeScript, Rust, Go, C/C++, SQL, and more",
                "Architecture planning before code generation",
                "AI code review, refactoring & static dry-run trace",
                "SAF file import/export & clipboard copy"
            ),
            safetyRule = "Generating code is not permission to execute or overwrite files. Applying or exporting changes requires explicit confirmation."
        ),
        NandoModuleInfo(
            id = "cybersecurity",
            title = "Ethical Hacking & Security Lab",
            packageName = "com.example.nando.cybersecurity",
            phase = "Phase 8 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "Authorized defensive security studio for OWASP auditing, manifest/config review, and security log analysis.",
            capabilities = listOf(
                "OWASP & secure coding vulnerability verification",
                "Mandatory target ownership & authorization attestation",
                "Security log inspection & remediation Markdown reports",
                "Defensive hardening checklists"
            ),
            safetyRule = "Only performs defensive audits on user-owned or explicitly authorized targets after ownership confirmation and approval."
        ),
        NandoModuleInfo(
            id = "device_control",
            title = "Device Control & Comms",
            packageName = "com.example.nando.devicecontrol",
            phase = "Phase 9 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "Approval-gated Android Intent launcher for apps, web search, display settings, and WhatsApp/Email/SMS draft composers.",
            capabilities = listOf(
                "Approval-gated app, music & web launching",
                "Zero-permission Android Photo Picker",
                "WhatsApp, Email & SMS draft intents (never auto-sends)",
                "Live least-privilege permissions audit"
            ),
            safetyRule = "Every external app launch or message draft requires explicit 'May I proceed?' confirmation and user tap to send."
        ),
        NandoModuleInfo(
            id = "file_manager",
            title = "File & ZIP Manager",
            packageName = "com.example.nando.filemanager",
            phase = "Phase 10 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "Zero-permission SAF document workspace with file inspection, AI summarization, note creation, and real ZIP archive export.",
            capabilities = listOf(
                "SAF permitted document import & preview",
                "AI document summarization with consent",
                "Create & export code/markdown/text notes",
                "Real ZIP project archive packaging via ZipOutputStream"
            ),
            safetyRule = "Never deletes, overwrites, or exports files without explicit user approval via Android SAF."
        ),
        NandoModuleInfo(
            id = "plugins",
            title = "Plugin & Multi-Agent Center",
            packageName = "com.example.nando.plugins",
            phase = "Phase 11 Active",
            status = ModulePhaseStatus.ACTIVE,
            summary = "Interactive plugin registry and 10-agent coordinator with smart task routing, capability inspection, and live toggles.",
            capabilities = listOf(
                "All 10 specialized NandoAgentRole coordinators",
                "Live plugin enable/disable with approval gate",
                "Smart task routing to modules or AI specialists",
                "Permission & safety boundary inspection"
            ),
            safetyRule = "Plugins and agents cannot execute consequential actions independently without 'May I proceed?' approval."
        )
    )

    fun findById(id: String): NandoModuleInfo =
        modules.firstOrNull { it.id == id } ?: modules.first()
}
