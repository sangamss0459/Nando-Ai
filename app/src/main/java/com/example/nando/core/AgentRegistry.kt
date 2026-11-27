package com.example.nando.core

enum class NandoAgentRole(
    val id: String,
    val displayName: String,
    val specialty: String,
    val targetPhase: String,
    val requiresApprovalForExecution: Boolean = true
) {
    GENERAL_ASSISTANT(
        id = "general_assistant",
        displayName = "General Assistant Agent",
        specialty = "Natural language understanding, daily planning, and user coordination",
        targetPhase = "Phase 2"
    ),
    CODING(
        id = "coding",
        displayName = "Coding Agent",
        specialty = "Multi-language code generation, debugging, refactoring, and review",
        targetPhase = "Phase 5"
    ),
    SOFTWARE_ARCHITECT(
        id = "software_architect",
        displayName = "Software Architect Agent",
        specialty = "Modular system blueprints, APIs, and database schema design",
        targetPhase = "Phase 5"
    ),
    CYBERSECURITY(
        id = "cybersecurity",
        displayName = "Cybersecurity Agent",
        specialty = "Authorized auditing, OWASP guidance, and defensive security analysis",
        targetPhase = "Phase 6"
    ),
    RESEARCH(
        id = "research",
        displayName = "Research Agent",
        specialty = "Source-cited web research, documentation lookup, and synthesis",
        targetPhase = "Phase 2"
    ),
    VOICE(
        id = "voice",
        displayName = "Voice Agent",
        specialty = "Natural female voice-to-voice interaction in English, Hindi, and Hinglish",
        targetPhase = "Phase 3"
    ),
    MEMORY(
        id = "memory",
        displayName = "Memory Agent",
        specialty = "Consent-based multi-tier memory indexing and project recall",
        targetPhase = "Phase 4"
    ),
    FILE(
        id = "file",
        displayName = "File Agent",
        specialty = "Permitted document summarization, code file export, and ZIP packaging",
        targetPhase = "Phase 7"
    ),
    DEVICE_CONTROL(
        id = "device_control",
        displayName = "Device Control Agent",
        specialty = "Permission-gated app launching and official Android Intent workflows",
        targetPhase = "Phase 1 / Phase 7"
    ),
    PROJECT_MANAGER(
        id = "project_manager",
        displayName = "Project Manager Agent",
        specialty = "Phase tracking, milestones, and cross-module coordination",
        targetPhase = "Phase 8"
    )
}

interface AgentCoordinator {
    fun registeredAgents(): List<NandoAgentRole>
    fun selectAgentForTask(taskDescription: String): NandoAgentRole
}

class DefaultAgentCoordinator : AgentCoordinator {
    override fun registeredAgents(): List<NandoAgentRole> = NandoAgentRole.entries

    override fun selectAgentForTask(taskDescription: String): NandoAgentRole {
        val lower = taskDescription.lowercase()
        return when {
            lower.contains("code") || lower.contains("debug") -> NandoAgentRole.CODING
            lower.contains("architect") || lower.contains("schema") -> NandoAgentRole.SOFTWARE_ARCHITECT
            lower.contains("security") || lower.contains("owasp") -> NandoAgentRole.CYBERSECURITY
            lower.contains("voice") || lower.contains("speak") -> NandoAgentRole.VOICE
            lower.contains("memory") || lower.contains("remember") -> NandoAgentRole.MEMORY
            lower.contains("file") || lower.contains("zip") -> NandoAgentRole.FILE
            lower.contains("open") || lower.contains("app") -> NandoAgentRole.DEVICE_CONTROL
            lower.contains("search") || lower.contains("research") -> NandoAgentRole.RESEARCH
            lower.contains("project") || lower.contains("phase") -> NandoAgentRole.PROJECT_MANAGER
            else -> NandoAgentRole.GENERAL_ASSISTANT
        }
    }
}
