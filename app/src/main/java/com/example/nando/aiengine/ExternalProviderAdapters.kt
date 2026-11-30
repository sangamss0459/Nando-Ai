package com.example.nando.aiengine

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class RateLimitException(message: String) : IllegalStateException(message)

class AiProviderKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("nando_provider_keys", Context.MODE_PRIVATE)

    fun getKey(provider: AiProviderId): String =
        prefs.getString("key_${provider.id}", "").orEmpty().trim()

    fun setKey(provider: AiProviderId, key: String) {
        val clean = key.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) remove("key_${provider.id}")
            else putString("key_${provider.id}", clean)
        }.apply()
    }

    fun hasKey(provider: AiProviderId): Boolean = getKey(provider).isNotBlank()

    fun getSelectedModel(provider: AiProviderId): String? =
        prefs.getString("model_${provider.id}", null)

    fun setSelectedModel(provider: AiProviderId, modelId: String) {
        prefs.edit().putString("model_${provider.id}", modelId).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}

class OpenAiCompatibleAdapter(
    override val providerId: AiProviderId,
    private val baseUrl: String,
    private val keyProvider: () -> String,
    private val defaultModelId: String
) : AiBrainAdapter {

    override suspend fun discoverModels(): Result<List<AiModelDescriptor>> = withContext(Dispatchers.IO) {
        val key = keyProvider()
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No API key configured for ${providerId.displayName}."))
        }
        try {
            val conn = (URL("$baseUrl/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $key")
            }
            val code = conn.responseCode
            val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code == 429) return@withContext Result.failure(RateLimitException("HTTP 429 rate limit reached."))
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(extractHttpError(code, body)))
            }
            val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
            val discovered = mutableListOf<AiModelDescriptor>()
            for (i in 0 until arr.length()) {
                val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                if (id.isNotBlank() && !id.contains("embedding") && !id.contains("whisper") && !id.contains("tts")) {
                    discovered.add(
                        AiModelDescriptor(
                            modelId = id,
                            displayName = id,
                            contextWindowTokens = 128_000,
                            supportsStreaming = true,
                            supportsVision = id.contains("4o") || id.contains("vision")
                        )
                    )
                }
            }
            val finalModels = if (discovered.isNotEmpty()) discovered.take(12) else AiBrainCatalog.defaultModelsFor(providerId)
            Result.success(finalModels)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun testConnection(): ProviderConnectionStatus = withContext(Dispatchers.IO) {
        val key = keyProvider()
        if (key.isBlank()) {
            return@withContext ProviderConnectionStatus.NotConfigured("No API key configured.")
        }
        val start = System.currentTimeMillis()
        discoverModels().fold(
            onSuccess = { models ->
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                ProviderConnectionStatus.Connected(
                    latencyMs = latency,
                    activeModel = models.firstOrNull()?.modelId ?: defaultModelId
                )
            },
            onFailure = { err ->
                ProviderConnectionStatus.Error(err.localizedMessage ?: "Connection failed.")
            }
        )
    }

    override suspend fun generateResponse(prompt: AiBrainPrompt): Result<AiBrainResponse> = withContext(Dispatchers.IO) {
        val key = keyProvider()
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No API key configured for ${providerId.displayName}."))
        }
        try {
            val model = prompt.selectedModelId.ifBlank { defaultModelId }
            val payload = buildChatPayload(prompt, model, stream = false)
            val conn = (URL("$baseUrl/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code == 429) return@withContext Result.failure(RateLimitException("${providerId.displayName} rate limit (HTTP 429). Wait and retry."))
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(extractHttpError(code, body)))
            }

            val json = JSONObject(body)
            val text = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()
            val usageJson = json.optJSONObject("usage")
            val usage = TokenUsageSummary(
                promptTokens = usageJson?.optInt("prompt_tokens", 0) ?: 0,
                completionTokens = usageJson?.optInt("completion_tokens", 0) ?: 0,
                totalTokens = usageJson?.optInt("total_tokens", 0) ?: 0
            )
            Result.success(AiBrainResponse(providerId, model, text, usage))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun streamResponse(prompt: AiBrainPrompt): Flow<String> = flow {
        val result = generateResponse(prompt).getOrThrow()
        if (result.content.isNotBlank()) emit(result.content)
    }.flowOn(Dispatchers.IO)

    private fun buildChatPayload(prompt: AiBrainPrompt, model: String, stream: Boolean): JSONObject {
        val messages = JSONArray()
        if (prompt.systemInstruction.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", prompt.systemInstruction))
        }
        prompt.history.takeLast(12).forEach { turn ->
            messages.put(
                JSONObject()
                    .put("role", if (turn.isUser) "user" else "assistant")
                    .put("content", turn.text)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt.promptText))
        return JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("stream", stream)
    }
}

class AnthropicClaudeAdapter(
    private val keyProvider: () -> String,
    private val defaultModelId: String = "claude-3-5-haiku-latest"
) : AiBrainAdapter {

    override val providerId: AiProviderId = AiProviderId.ANTHROPIC_CLAUDE

    override suspend fun discoverModels(): Result<List<AiModelDescriptor>> = withContext(Dispatchers.IO) {
        val key = keyProvider()
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No API key configured for Anthropic Claude."))
        }
        try {
            val conn = (URL("https://api.anthropic.com/v1/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 20_000
                setRequestProperty("x-api-key", key)
                setRequestProperty("anthropic-version", "2023-06-01")
            }
            val code = conn.responseCode
            val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code == 429) return@withContext Result.failure(RateLimitException("Anthropic HTTP 429 rate limit reached."))
            if (code !in 200..299) return@withContext Result.failure(IllegalStateException(extractHttpError(code, body)))
            val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
            val models = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optString("id")
                if (id.isBlank()) null else AiModelDescriptor(
                    modelId = id,
                    displayName = obj.optString("display_name", id),
                    contextWindowTokens = 200_000,
                    supportsStreaming = true,
                    supportsVision = true
                )
            }
            Result.success(if (models.isNotEmpty()) models.take(10) else AiBrainCatalog.defaultModelsFor(providerId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun testConnection(): ProviderConnectionStatus = withContext(Dispatchers.IO) {
        val key = keyProvider()
        if (key.isBlank()) return@withContext ProviderConnectionStatus.NotConfigured("No API key configured.")
        val start = System.currentTimeMillis()
        discoverModels().fold(
            onSuccess = { models ->
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                ProviderConnectionStatus.Connected(latency, models.firstOrNull()?.modelId ?: defaultModelId)
            },
            onFailure = { err ->
                ProviderConnectionStatus.Error(err.localizedMessage ?: "Connection failed.")
            }
        )
    }

    override suspend fun generateResponse(prompt: AiBrainPrompt): Result<AiBrainResponse> = withContext(Dispatchers.IO) {
        val key = keyProvider()
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No API key configured for Anthropic Claude."))
        }
        try {
            val model = prompt.selectedModelId.ifBlank { defaultModelId }
            val messages = JSONArray()
            prompt.history.takeLast(12).forEach { turn ->
                messages.put(JSONObject().put("role", if (turn.isUser) "user" else "assistant").put("content", turn.text))
            }
            messages.put(JSONObject().put("role", "user").put("content", prompt.promptText))

            val payload = JSONObject()
                .put("model", model)
                .put("max_tokens", 1024)
                .put("messages", messages)
            if (prompt.systemInstruction.isNotBlank()) {
                payload.put("system", prompt.systemInstruction)
            }

            val conn = (URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("x-api-key", key)
                setRequestProperty("anthropic-version", "2023-06-01")
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code == 429) return@withContext Result.failure(RateLimitException("Anthropic HTTP 429 rate limit reached."))
            if (code !in 200..299) return@withContext Result.failure(IllegalStateException(extractHttpError(code, body)))

            val json = JSONObject(body)
            val contentArr = json.optJSONArray("content")
            val text = (0 until (contentArr?.length() ?: 0))
                .mapNotNull { contentArr?.optJSONObject(it)?.optString("text") }
                .joinToString("\n")
                .trim()
            val usageObj = json.optJSONObject("usage")
            val inTokens = usageObj?.optInt("input_tokens", 0) ?: 0
            val outTokens = usageObj?.optInt("output_tokens", 0) ?: 0
            Result.success(
                AiBrainResponse(
                    provider = providerId,
                    modelId = model,
                    content = text,
                    usage = TokenUsageSummary(inTokens, outTokens, inTokens + outTokens)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun streamResponse(prompt: AiBrainPrompt): Flow<String> = flow {
        val result = generateResponse(prompt).getOrThrow()
        if (result.content.isNotBlank()) emit(result.content)
    }.flowOn(Dispatchers.IO)
}

private fun readStream(stream: java.io.InputStream?): String {
    if (stream == null) return ""
    return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
}

private fun extractHttpError(code: Int, body: String): String {
    val parsedMsg = try {
        val json = JSONObject(body)
        json.optJSONObject("error")?.optString("message")
            ?: json.optString("message").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
    return parsedMsg?.take(160) ?: "HTTP $code error from provider."
}
