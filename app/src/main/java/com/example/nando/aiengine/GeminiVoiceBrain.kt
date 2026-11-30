package com.example.nando.aiengine

import android.util.Log
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiVoiceBrain"
private const val PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL = "gemini-3.8-flash"

data class VoiceTurnMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

class GeminiVoiceBrain {

    private var activeModelName: String = PRIMARY_MODEL
    private var activeLanguage: AssistantLanguage = AssistantLanguage.HINGLISH
    private var activePersonality: AssistantPersonality = AssistantPersonality.CALM_PROFESSIONAL
    private var activeHindiDevanagari: Boolean = false
    private var activeFeatureInstruction: String = ""
    private var generativeModel: GenerativeModel? = null
    private var chatSession: Chat? = null
    private val historyBuffer = mutableListOf<Content>()

    fun setActiveFeatureInstruction(instruction: String?) {
        val normalized = instruction?.trim().orEmpty()
        if (normalized != activeFeatureInstruction) {
            activeFeatureInstruction = normalized
            generativeModel = null
            chatSession = null
        }
    }

    private fun buildSystemInstruction(
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Content {
        val langInstruction = when (language) {
            AssistantLanguage.ENGLISH ->
                "Reply in crystal-clear, natural conversational English."
            AssistantLanguage.HINDI -> if (allowDevanagari) {
                "Reply in warm, crystal-clear conversational Hindi (simple Devanagari script; keep common tech/app words in English) so the voice engine pronounces every word clearly."
            } else {
                "Reply in warm, easy Hindi using simple, short phonetic words so the voice engine pronounces everything clearly."
            }
            AssistantLanguage.HINGLISH -> if (allowDevanagari) {
                "Reply in natural, friendly Hinglish just like ChatGPT Voice: write Hindi words in simple Devanagari (e.g., 'नमस्ते', 'मैं', 'आपकी') and English words in English (e.g., 'help', 'app', 'code') so the Indian voice engine speaks every word clearly without mispronouncing Roman Hindi."
            } else {
                "Reply in friendly, crystal-clear English mixed with very simple everyday Hinglish words so the voice engine sounds natural and easy to understand."
            }
        }
        val styleInstruction = when (personality) {
            AssistantPersonality.CALM_PROFESSIONAL ->
                "Tone: warm, clear, intelligent female assistant like Gemini Live and ChatGPT Voice."
            AssistantPersonality.EXPRESSIVE_FRIENDLY ->
                "Tone: cheerful, bright, natural female assistant — lively and easy to understand."
            AssistantPersonality.CONCISE_TACTICAL ->
                "Tone: crisp, quick, smart HUD assistant."
        }
        val featureSuffix = if (activeFeatureInstruction.isNotBlank()) {
            "\nACTIVE CUSTOM NANDO FEATURE MODE:\n$activeFeatureInstruction"
        } else {
            ""
        }
        val prompt = """
            You are NANDO, a fast, intelligent, friendly female personal AI assistant.
            $langInstruction
            $styleInstruction$featureSuffix
            RESPONSE SPEED & CLARITY:
            - Answer EVERY question, topic, advice, explanation, or chat message IMMEDIATELY and DIRECTLY in 1 to 3 clear, natural spoken sentences (only give longer steps when asked).
            - Never use markdown symbols like **, ###, backticks, or bullet lists so Voice speaks smoothly and naturally.
            PERMISSION BEHAVIOR (IMPORTANT):
            - NEVER ask "May I proceed?" or ask for permission on normal questions, conversations, explanations, ideas, or writing requests — just answer right away!
            - ONLY ask ONCE (briefly in the user's language, e.g. "Kya main yeh open kar doon?" or "Should I do that?") and ONLY if the user specifically asks you to open an app, send a message/email, or modify/delete a device file. Once they confirm, never ask again.
        """.trimIndent()

        return content { text(prompt) }
    }

    private fun getOrCreateModel(
        modelName: String,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Pair<GenerativeModel, Chat> {
        if (generativeModel == null ||
            chatSession == null ||
            activeModelName != modelName ||
            activeLanguage != language ||
            activePersonality != personality ||
            activeHindiDevanagari != allowDevanagari
        ) {
            activeModelName = modelName
            activeLanguage = language
            activePersonality = personality
            activeHindiDevanagari = allowDevanagari
            val fastConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 320
            }
            val model = Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = fastConfig,
                systemInstruction = buildSystemInstruction(language, personality, allowDevanagari)
            )
            generativeModel = model
            chatSession = model.startChat(history = historyBuffer.toList())
        }
        return checkNotNull(generativeModel) to checkNotNull(chatSession)
    }

    fun resetConversation() {
        historyBuffer.clear()
        chatSession = null
        generativeModel = null
    }

    fun streamReply(
        userText: String,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Flow<String> = streamContent(
        userContent = content("user") { text(userText) },
        historyUserLabel = userText,
        language = language,
        personality = personality,
        allowDevanagari = allowDevanagari
    )

    fun streamReplyFromAudio(
        wavBytes: ByteArray,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Flow<String> = streamContent(
        userContent = content("user") {
            inlineData(wavBytes, "audio/wav")
            text("Listen carefully to what the user just said in this audio and reply naturally as Nando.")
        },
        historyUserLabel = "[Spoken voice message]",
        language = language,
        personality = personality,
        allowDevanagari = allowDevanagari
    )

    private fun streamContent(
        userContent: Content,
        historyUserLabel: String,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Flow<String> = flow {
        val modelsToTry = listOf(PRIMARY_MODEL, FALLBACK_MODEL)
        var lastError: Exception? = null
        var emittedAnything = false
        val fullReply = StringBuilder()

        for (modelName in modelsToTry) {
            try {
                val (model, chat) = getOrCreateModel(
                    modelName = modelName,
                    language = language,
                    personality = personality,
                    allowDevanagari = allowDevanagari
                )

                withTimeout(60_000L) {
                    chat.sendMessageStream(userContent).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            emittedAnything = true
                            fullReply.append(piece)
                            emit(piece)
                        }
                    }

                    // Fallback to unary generateContent if stream closed with no text
                    if (!emittedAnything) {
                        Log.w(TAG, "Stream returned empty for $modelName, trying unary generateContent")
                        val unary = model.generateContent(userContent)
                        val text = unary.text.orEmpty()
                        if (text.isNotBlank()) {
                            emittedAnything = true
                            fullReply.append(text)
                            emit(text)
                        }
                    }
                }

                if (emittedAnything) {
                    val finalString = fullReply.toString().trim()
                    historyBuffer.add(content("user") { text(historyUserLabel) })
                    historyBuffer.add(content("model") { text(finalString) })
                    return@flow
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini timed out on $modelName", e)
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini failed on $modelName: ${e.message}", e)
                lastError = e
                // Reset cached model before trying fallback model
                chatSession = null
                generativeModel = null
            }
        }

        throw lastError ?: IllegalStateException("Gemini returned an empty response.")
    }
}
