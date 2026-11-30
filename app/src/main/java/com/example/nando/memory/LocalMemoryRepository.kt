package com.example.nando.memory

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object MemoryGuard {
    private val secretPrefixes = listOf(
        "sk-",
        "ghp_",
        "gho_",
        "aiza",
        "akia",
        "xoxb-",
        "xoxp-",
        "begin private key",
        "begin rsa private key",
        "bearer "
    )

    private val secretAssignRegex = Regex(
        pattern = """(?i)\b(api[_-]?key|password|passwd|secret|access[_-]?token|private[_-]?key)\s*[:=]\s*\S{4,}"""
    )

    fun containsSensitiveSecret(text: String): Boolean {
        val lower = text.lowercase()
        if (secretPrefixes.any { lower.contains(it) }) return true
        return secretAssignRegex.containsMatchIn(text)
    }

    fun filterMemories(
        records: List<MemoryRecord>,
        query: String,
        category: MemoryCategory?
    ): List<MemoryRecord> {
        val trimmed = query.trim().lowercase()
        return records
            .filter { record -> category == null || record.category == category }
            .filter { record ->
                trimmed.isEmpty() ||
                    record.title.lowercase().contains(trimmed) ||
                    record.summary.lowercase().contains(trimmed) ||
                    record.category.displayName.lowercase().contains(trimmed)
            }
            .sortedByDescending { it.updatedAtMillis }
    }

    fun formatMemoriesJson(records: List<MemoryRecord>): String {
        val sb = StringBuilder()
        sb.append("[\n")
        records.forEachIndexed { index, r ->
            sb.append("  {\n")
            sb.append("    \"id\": \"${escapeJson(r.id)}\",\n")
            sb.append("    \"category\": \"${escapeJson(r.category.name)}\",\n")
            sb.append("    \"title\": \"${escapeJson(r.title)}\",\n")
            sb.append("    \"summary\": \"${escapeJson(r.summary)}\",\n")
            sb.append("    \"createdAtMillis\": ${r.createdAtMillis},\n")
            sb.append("    \"updatedAtMillis\": ${r.updatedAtMillis},\n")
            sb.append("    \"approvedByUser\": ${r.approvedByUser}\n")
            sb.append("  }")
            if (index < records.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("]")
        return sb.toString()
    }

    private fun escapeJson(value: String): String {
        return buildString(value.length + 8) {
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
}

class LocalMemoryRepository(context: Context) : MemoryRepository {

    private val file = File(context.filesDir, "nando_memories_v1.json")
    private val mutex = Mutex()

    private val _records = MutableStateFlow<List<MemoryRecord>>(emptyList())
    val records: StateFlow<List<MemoryRecord>> = _records.asStateFlow()

    suspend fun loadInitial() {
        val loaded = withContext(Dispatchers.IO) {
            mutex.withLock { readFromDisk() }
        }
        _records.value = loaded
    }

    override suspend fun requestSaveWithConsent(record: MemoryRecord): Result<Unit> {
        if (!record.approvedByUser) {
            return Result.failure(IllegalStateException("Memory record must be explicitly approved by the user."))
        }
        if (record.title.isBlank() || record.summary.isBlank()) {
            return Result.failure(IllegalArgumentException("Memory title and summary cannot be blank."))
        }
        if (MemoryGuard.containsSensitiveSecret(record.title) ||
            MemoryGuard.containsSensitiveSecret(record.summary)
        ) {
            return Result.failure(
                SecurityException("Blocked: API keys, tokens, and passwords cannot be stored in Nando Memory.")
            )
        }
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readFromDisk().toMutableList()
                current.removeAll { it.id == record.id }
                current.add(0, record)
                writeToDisk(current)
                _records.value = current.sortedByDescending { it.updatedAtMillis }
                Result.success(Unit)
            }
        }
    }

    override suspend fun searchMemories(query: String, category: MemoryCategory?): List<MemoryRecord> {
        val current = _records.value.ifEmpty {
            withContext(Dispatchers.IO) { mutex.withLock { readFromDisk() } }.also {
                _records.value = it
            }
        }
        return MemoryGuard.filterMemories(current, query, category)
    }

    override suspend fun updateMemory(record: MemoryRecord): Result<Unit> {
        if (MemoryGuard.containsSensitiveSecret(record.title) ||
            MemoryGuard.containsSensitiveSecret(record.summary)
        ) {
            return Result.failure(
                SecurityException("Blocked: API keys, tokens, and passwords cannot be stored in Nando Memory.")
            )
        }
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readFromDisk().toMutableList()
                val idx = current.indexOfFirst { it.id == record.id }
                if (idx < 0) {
                    return@withLock Result.failure(NoSuchElementException("Memory record not found."))
                }
                current[idx] = record.copy(updatedAtMillis = System.currentTimeMillis())
                writeToDisk(current)
                _records.value = current.sortedByDescending { it.updatedAtMillis }
                Result.success(Unit)
            }
        }
    }

    override suspend fun deleteMemory(recordId: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readFromDisk().toMutableList()
                val removed = current.removeAll { it.id == recordId }
                if (!removed) {
                    return@withLock Result.failure(NoSuchElementException("Memory record not found."))
                }
                writeToDisk(current)
                _records.value = current.sortedByDescending { it.updatedAtMillis }
                Result.success(Unit)
            }
        }
    }

    suspend fun clearCategory(category: MemoryCategory?): Int {
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = readFromDisk()
                val remaining = if (category == null) {
                    emptyList()
                } else {
                    current.filter { it.category != category }
                }
                val removedCount = current.size - remaining.size
                writeToDisk(remaining)
                _records.value = remaining
                removedCount
            }
        }
    }

    override suspend fun exportMemoriesJson(): String {
        val current = searchMemories(query = "", category = null)
        return MemoryGuard.formatMemoriesJson(current)
    }

    private fun readFromDisk(): List<MemoryRecord> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val catName = obj.optString("category", MemoryCategory.LONG_TERM.name)
                    val category = MemoryCategory.entries.firstOrNull { it.name == catName }
                        ?: MemoryCategory.LONG_TERM
                    add(
                        MemoryRecord(
                            id = obj.optString("id"),
                            category = category,
                            title = obj.optString("title"),
                            summary = obj.optString("summary"),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                            approvedByUser = obj.optBoolean("approvedByUser", true)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun writeToDisk(records: List<MemoryRecord>) {
        val array = JSONArray()
        records.forEach { r ->
            array.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("category", r.category.name)
                    put("title", r.title)
                    put("summary", r.summary)
                    put("createdAtMillis", r.createdAtMillis)
                    put("updatedAtMillis", r.updatedAtMillis)
                    put("approvedByUser", r.approvedByUser)
                }
            )
        }
        file.writeText(array.toString(2), Charsets.UTF_8)
    }
}
