package com.example.nando.features

import android.content.Context
import com.example.nando.aiengine.AiProviderId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class CustomFeatureRepository(context: Context) {

    private val file = File(context.filesDir, "nando_custom_features_v1.json")
    private val mutex = Mutex()

    suspend fun loadFeatures(): List<NandoCustomFeature> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!file.exists()) return@withLock emptyList()
            parseJsonArray(runCatching { file.readText(Charsets.UTF_8) }.getOrDefault(""))
        }
    }

    suspend fun saveFeatures(features: List<NandoCustomFeature>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val array = JSONArray()
            features.forEach { f ->
                array.put(
                    JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("category", f.category.name)
                        put("description", f.description)
                        put("systemPrompt", f.systemPrompt)
                        put("quickPrompts", JSONArray(f.quickPrompts))
                        put("preferredProvider", f.preferredProvider.id)
                        put("speakRepliesAloud", f.speakRepliesAloud)
                        put("pinToHud", f.pinToHud)
                        put("isEnabled", f.isEnabled)
                        put("createdAtMillis", f.createdAtMillis)
                    }
                )
            }
            file.writeText(array.toString(2), Charsets.UTF_8)
        }
    }

    fun parseImportJson(rawJson: String): Result<List<NandoCustomFeature>> = runCatching {
        val parsed = parseJsonArray(rawJson)
        if (parsed.isEmpty()) error("No valid Nando features found in JSON.")
        parsed
    }

    private fun parseJsonArray(raw: String): List<NandoCustomFeature> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw.trim())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val prompt = obj.optString("systemPrompt").trim()
                    if (name.isEmpty() || prompt.isEmpty()) continue
                    val catName = obj.optString("category", CustomFeatureCategory.PRODUCTIVITY.name)
                    val category = CustomFeatureCategory.entries.firstOrNull { it.name == catName }
                        ?: CustomFeatureCategory.PRODUCTIVITY
                    val qpArray = obj.optJSONArray("quickPrompts")
                    val quickPrompts = buildList {
                        if (qpArray != null) {
                            for (j in 0 until qpArray.length()) {
                                val item = qpArray.optString(j).trim()
                                if (item.isNotEmpty()) add(item)
                            }
                        }
                    }.take(3)

                    add(
                        NandoCustomFeature(
                            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            name = name,
                            category = category,
                            description = obj.optString("description", name),
                            systemPrompt = prompt,
                            quickPrompts = quickPrompts,
                            preferredProvider = AiProviderId.fromId(obj.optString("preferredProvider", "gemini")),
                            speakRepliesAloud = obj.optBoolean("speakRepliesAloud", false),
                            pinToHud = obj.optBoolean("pinToHud", true),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
