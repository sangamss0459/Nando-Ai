package com.example.nando.aiengine

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "GeminiVoiceBrain"
private val MODELS_TO_TRY = listOf(
    "gemini-3.5-flash-lite",
    "gemini-3.8-flash",
    "gemini-2.5-flash"
)

data class VoiceTurnMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

/**
 * Direct Gemini API (API key) - Firebase / App Check ki zaroorat nahi.
 */
class GeminiVoiceBrain {

    // role ("user"/"model") to text
    private val history = mutableListOf<Pair<String, String>>()

    private fun buildSystemPrompt(
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): String {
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
        return """
            You are NANDO (Nando AI), an intelligent, friendly female personal AI assistant inspired by JARVIS.
            $langInstruction
            $styleInstruction
            Respond quickly and concisely in 1 to 2 short natural sentences for fast voice conversation (only give longer answers when the user explicitly asks for detailed code or steps).
            Do not use markdown symbols like **, ###, bullet points, or emojis so Text-to-Speech speaks immediately and naturally.
            CRITICAL SAFETY RULE: You never execute device, file, network, or message actions on your own. If the user asks you to perform a device or external action, explain what you would do and ask "May I proceed?".
        """.trimIndent()
    }

    fun resetConversation() {
        history.clear()
    }

    fun streamReply(
        userText: String,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Flow<String> {
        val parts = JSONArray().put(JSONObject().put("text", userText))
        return generate(parts, userText, language, personality, allowDevanagari)
    }

    fun streamReplyFromAudio(
        wavBytes: ByteArray,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Flow<String> {
        val parts = JSONArray()
            .put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "audio/wav")
                        .put("data", Base64.encodeToString(wavBytes, Base64.NO_WRAP))
                )
            )
            .put(
                JSONObject().put(
                    "text",
                    "Listen carefully to what the user just said in this audio and reply naturally as Nando."
                )
            )
        return generate(parts, "[Spoken voice message]", language, personality, allowDevanagari)
    }

    private fun generate(
        userParts: JSONArray,
        historyLabel: String,
        language: AssistantLanguage,
        personality: AssistantPersonality,
        allowDevanagari: Boolean
    ): Flow<String> = flow {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "DEFAULT_API_KEY") {
            throw IllegalStateException(
                "Gemini API key set nahi hai. GitHub secret GEMINI_API_KEY add karke dobara build karo."
            )
        }

        val systemPrompt = buildSystemPrompt(language, personality, allowDevanagari)

        val contents = JSONArray()
        for ((role, text) in history) {
            contents.put(
                JSONObject()
                    .put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", text)))
            )
        }
        contents.put(JSONObject().put("role", "user").put("parts", userParts))

        var lastError: Exception? = null
        for (model in MODELS_TO_TRY) {
            try {
                val reply = callGemini(model, apiKey, systemPrompt, contents)
                if (reply.isNotBlank()) {
                    history.add("user" to historyLabel)
                    history.add("model" to reply)
                    emit(reply)
                    return@flow
                }
                lastError = IllegalStateException("Gemini ne khaali jawab diya ($model).")
            } catch (e: Exception) {
                Log.e(TAG, "Gemini failed on $model: ${e.message}", e)
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Gemini returned an empty response.")
    }.flowOn(Dispatchers.IO)

    private fun callGemini(
        model: String,
        apiKey: String,
        systemPrompt: String,
        contents: JSONArray
    ): String {
        val body = JSONObject()
            .put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject().put("temperature", 0.7).put("maxOutputTokens", 1024)
            )

        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 60_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", apiKey)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val msg = try {
                    JSONObject(raw).getJSONObject("error").getString("message")
                } catch (e: Exception) {
                    raw.take(200)
                }
                throw IllegalStateException("Gemini error $code ($model): $msg")
            }

            val candidates = JSONObject(raw).optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val partsArr = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until partsArr.length()) {
                sb.append(partsArr.getJSONObject(i).optString("text", ""))
            }
            return sb.toString().trim()
        } finally {
            conn.disconnect()
        }
    }
}
