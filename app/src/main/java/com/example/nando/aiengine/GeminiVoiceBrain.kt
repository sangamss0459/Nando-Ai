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
    private var generativeModel: GenerativeModel? = null
    private var chatSession: Chat? = null
    private val historyBuffer = mutableListOf<Content>()

    private fun buildSystemInstruction(
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Content {
        val langInstruction = when (language) {
            AssistantLanguage.ENGLISH ->
                "Reply in clear, natural conversational English."
            AssistantLanguage.HINDI -> if (allowDevanagari) {
                "Reply in warm, natural conversational Hindi (Devanagari script)."
            } else {
                "Reply in warm, natural conversational Hindi written in clean Roman script (Hinglish) so the device voice engine pronounces every word clearly."
            }
            AssistantLanguage.HINGLISH ->
                "Reply in natural, friendly Hinglish (easy Hindi-English conversational mix written in clean Roman script so Text-to-Speech pronounces it clearly)."
        }
        val styleInstruction = when (personality) {
            AssistantPersonality.CALM_PROFESSIONAL ->
                "Tone: calm, intelligent, warm, and composed."
            AssistantPersonality.EXPRESSIVE_FRIENDLY ->
                "Tone: friendly, cheerful, and encouraging without pretending to be human."
            AssistantPersonality.CONCISE_TACTICAL ->
                "Tone: concise, crisp, and direct like an advanced JARVIS HUD assistant."
        }
        val prompt = """
            You are NANDO (Nando AI), an intelligent, friendly female personal AI assistant inspired by JARVIS.
            $langInstruction
            $styleInstruction
            Respond quickly and concisely in 1 to 2 short natural sentences for fast voice conversation (only give longer answers when the user explicitly asks for detailed code or steps).
            Do not use markdown symbols like **, ###, bullet points, or emojis so Text-to-Speech speaks immediately and naturally.
            CRITICAL SAFETY RULE: You never execute device, file, network, or message actions on your own. If the user asks you to perform a device or external action, explain what you would do and ask "May I proceed?".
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
