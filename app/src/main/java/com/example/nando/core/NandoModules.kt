package com.example.nando.core

enum class ModulePhaseStatus(val label: String) {
    ACTIVE_PHASE_1("Phase 1 Active"),
    ARCHITECTURE_READY("Architecture Ready"),
    PLANNED("Planned")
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
            phase = "Phase 2",
            status = ModulePhaseStatus.PLANNED,
            summary = "Dedicated text-to-text workspace with markdown, code blocks, search, export, and per-conversation model switching.",
            capabilities = listOf(
                "Conversation history & rename/delete/search",
                "Markdown & syntax-highlighted code rendering",
                "Image & document understanding with user consent",
                "Per-conversation AI Brain selection"
            ),
            safetyRule = "User prompts are never sent to external AI providers without provider configuration and explicit consent."
        ),
        NandoModuleInfo(
            id = "ai_engine",
            title = "Multi-Brain AI Engine",
            packageName = "com.example.nando.aiengine",
            phase = "Phase 2",
            status = ModulePhaseStatus.ARCHITECTURE_READY,
            summary = "Independent adapter contracts for Gemini, OpenAI GPT, Anthropic Claude, DeepSeek, xAI Grok, and Multi-Brain orchestration.",
            capabilities = listOf(
                "Independent AiBrainAdapter per provider",
                "Automatic model discovery & connection testing",
                "Token usage & rate-limit tracking",
                "Multi-Brain propose / review / verify coordinator"
            ),
            safetyRule = "Zero fabricated API responses. Disconnected providers remain clearly marked as offline."
        ),
        NandoModuleInfo(
            id = "voice_engine",
            title = "Female Voice Engine",
            packageName = "com.example.nando.voiceengine",
            phase = "Active (Voice-to-Voice)",
            status = ModulePhaseStatus.ACTIVE_PHASE_1,
            summary = "Natural female voice-to-voice interaction supporting English, Hindi, and Hinglish with speed and pitch controls.",
            capabilities = listOf(
                "Speech-to-Text & natural Text-to-Speech",
                "English, Hindi, and Hinglish voice profiles",
                "Instant audio interruption & Stop Speaking button",
                "Visible microphone status indicator"
            ),
            safetyRule = "Never activates the microphone secretly or records continuously without explicit user consent."
        ),
        NandoModuleInfo(
            id = "memory",
            title = "5-Tier Memory Center",
            packageName = "com.example.nando.memory",
            phase = "Phase 4",
            status = ModulePhaseStatus.ARCHITECTURE_READY,
            summary = "Consent-based persistent memory across Session, Short-Term, Long-Term, Project, and Reference categories.",
            capabilities = listOf(
                "View, search, edit, delete, and export memories",
                "Pause memory & toggle encrypted synchronization",
                "Project continuity & architectural recall",
                "Strict exclusion of API keys and passwords"
            ),
            safetyRule = "Nando asks before saving permanent memories unless explicitly instructed 'Remember this'. Memory never grants action permission."
        ),
        NandoModuleInfo(
            id = "coding_studio",
            title = "Coding & Software Studio",
            packageName = "com.example.nando.codingstudio",
            phase = "Phase 5",
            status = ModulePhaseStatus.PLANNED,
            summary = "15-language programming workspace with file explorer, syntax highlighting, build logs, and sandboxed execution.",
            capabilities = listOf(
                "Kotlin, Python, TypeScript, Rust, Go, C/C++, SQL, and more",
                "Architecture planning before file creation",
                "Sandboxed test execution with real logs",
                "Git integration & project export"
            ),
            safetyRule = "Generating code is not permission to execute it. Sandboxed execution always requires explicit confirmation."
        ),
        NandoModuleInfo(
            id = "cybersecurity",
            title = "Ethical Hacking & Security Lab",
            packageName = "com.example.nando.cybersecurity",
            phase = "Phase 6",
            status = ModulePhaseStatus.PLANNED,
            summary = "Authorized defensive security, OWASP auditing, log analysis, and isolated vulnerability assessment.",
            capabilities = listOf(
                "OWASP & secure coding verification",
                "Authorized target & ownership confirmation",
                "Security log inspection & remediation reports",
                "Cybersecurity fundamentals & Linux guidance"
            ),
            safetyRule = "Only operates on user-owned or explicitly authorized targets after target confirmation and permission."
        ),
        NandoModuleInfo(
            id = "device_control",
            title = "Device Control & Comms",
            packageName = "com.example.nando.devicecontrol",
            phase = "Phase 1 / Phase 7",
            status = ModulePhaseStatus.ACTIVE_PHASE_1,
            summary = "Official Android Intent launcher for apps, web browser, display settings, and future communication drafts.",
            capabilities = listOf(
                "Approval-gated app & web launching (Active)",
                "Zero-permission Android Photo Picker (Active)",
                "WhatsApp & email drafting with confirmation (Phase 7)",
                "Optional user-enabled Accessibility workflows (Phase 7)"
            ),
            safetyRule = "Every external app launch or message draft requires explicit 'May I proceed?' confirmation."
        ),
        NandoModuleInfo(
            id = "file_manager",
            title = "File Manager",
            packageName = "com.example.nando.filemanager",
            phase = "Phase 7",
            status = ModulePhaseStatus.PLANNED,
            summary = "Permitted document browsing, summarization, code file creation, and ZIP archive export.",
            capabilities = listOf(
                "SAF & scoped permitted file browsing",
                "Document summarization & export",
                "ZIP project packaging"
            ),
            safetyRule = "Never deletes, overwrites, moves, or uploads files without explicit user permission."
        ),
        NandoModuleInfo(
            id = "plugins",
            title = "Plugin & Multi-Agent Center",
            packageName = "com.example.nando.plugins",
            phase = "Phase 8",
            status = ModulePhaseStatus.ARCHITECTURE_READY,
            summary = "Extensible plugin registry and 10-agent coordinator with capability declarations and permission gates.",
            capabilities = listOf(
                "10 specialized agents registered in Phase 1",
                "Plugin permission & capability manifest inspection",
                "Enable/disable plugins with audit trail"
            ),
            safetyRule = "Plugins and agents cannot execute consequential actions independently."
        )
    )

    fun findById(id: String): NandoModuleInfo =
        modules.firstOrNull { it.id == id } ?: modules.first()
}
