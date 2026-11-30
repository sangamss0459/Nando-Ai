package com.example.nando.features

import com.example.nando.aiengine.AiProviderId
import com.example.nando.memory.MemoryGuard
import java.util.UUID

enum class CustomFeatureCategory(val displayName: String) {
    PRODUCTIVITY("Productivity"),
    CODING_TECH("Coding & Tech"),
    VOICE_COACH("Coach & Tutor"),
    STUDY_RESEARCH("Study & Research"),
    AUTOMATION_WORKFLOW("Workflow"),
    CREATIVE("Creative")
}

data class NandoCustomFeature(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: CustomFeatureCategory = CustomFeatureCategory.PRODUCTIVITY,
    val description: String,
    val systemPrompt: String,
    val quickPrompts: List<String> = emptyList(),
    val preferredProvider: AiProviderId = AiProviderId.GEMINI,
    val speakRepliesAloud: Boolean = false,
    val pinToHud: Boolean = true,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CustomFeatureDraft(
    val name: String = "",
    val category: CustomFeatureCategory = CustomFeatureCategory.PRODUCTIVITY,
    val description: String = "",
    val systemPrompt: String = "",
    val quickPromptsRaw: String = "",
    val preferredProvider: AiProviderId = AiProviderId.GEMINI,
    val speakRepliesAloud: Boolean = false,
    val pinToHud: Boolean = true
)

object CustomFeatureHelpers {

    fun parseQuickPrompts(raw: String): List<String> {
        return raw.split("|", "\n")
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .filter { it.isNotEmpty() }
            .take(3)
    }

    fun parseAiFeatureBlueprint(rawText: String, fallbackIdea: String): CustomFeatureDraft {
        val lines = rawText.lines()
        fun extractField(prefix: String): String {
            return lines.firstOrNull { it.trim().startsWith(prefix, ignoreCase = true) }
                ?.substringAfter(":")
                ?.trim()
                .orEmpty()
        }

        val name = extractField("NAME").ifBlank {
            fallbackIdea.trim().take(28).ifBlank { "Custom Nando Feature" }
        }
        val catRaw = extractField("CATEGORY").uppercase()
        val category = CustomFeatureCategory.entries.firstOrNull {
            catRaw.contains(it.name) || catRaw.contains(it.displayName.uppercase())
        } ?: CustomFeatureCategory.PRODUCTIVITY

        val description = extractField("DESCRIPTION").ifBlank {
            "Custom Nando capability created for: ${fallbackIdea.trim().take(90)}"
        }
        val systemPrompt = extractField("INSTRUCTIONS").ifBlank {
            extractField("SYSTEM_PROMPT").ifBlank {
                "Act as a specialized $name assistant. Help the user with: $fallbackIdea. Be practical, accurate, and always ask 'May I proceed?' before any external action."
            }
        }
        val prompts = extractField("PROMPTS").ifBlank {
            "Start $name|Give me a step-by-step plan|Show an example"
        }

        return CustomFeatureDraft(
            name = name.take(40),
            category = category,
            description = description.take(180),
            systemPrompt = systemPrompt.take(1200),
            quickPromptsRaw = prompts.take(240),
            preferredProvider = AiProviderId.GEMINI,
            pinToHud = true
        )
    }

    fun formatFeaturesJson(features: List<NandoCustomFeature>): String {
        val sb = StringBuilder()
        sb.append("[\n")
        features.forEachIndexed { idx, f ->
            sb.append("  {\n")
            sb.append("    \"id\": \"${esc(f.id)}\",\n")
            sb.append("    \"name\": \"${esc(f.name)}\",\n")
            sb.append("    \"category\": \"${esc(f.category.name)}\",\n")
            sb.append("    \"description\": \"${esc(f.description)}\",\n")
            sb.append("    \"systemPrompt\": \"${esc(f.systemPrompt)}\",\n")
            sb.append("    \"quickPrompts\": [${f.quickPrompts.joinToString(",") { "\"${esc(it)}\"" }}],\n")
            sb.append("    \"preferredProvider\": \"${esc(f.preferredProvider.id)}\",\n")
            sb.append("    \"speakRepliesAloud\": ${f.speakRepliesAloud},\n")
            sb.append("    \"pinToHud\": ${f.pinToHud},\n")
            sb.append("    \"isEnabled\": ${f.isEnabled},\n")
            sb.append("    \"createdAtMillis\": ${f.createdAtMillis}\n")
            sb.append("  }")
            if (idx < features.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("]")
        return sb.toString()
    }

    fun containsBlockedSecret(draft: CustomFeatureDraft): Boolean {
        return MemoryGuard.containsSensitiveSecret(draft.name) ||
            MemoryGuard.containsSensitiveSecret(draft.description) ||
            MemoryGuard.containsSensitiveSecret(draft.systemPrompt) ||
            MemoryGuard.containsSensitiveSecret(draft.quickPromptsRaw)
    }

    private fun esc(value: String): String = buildString(value.length + 8) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }
}
