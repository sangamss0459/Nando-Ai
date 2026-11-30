package com.example.nando.memory

enum class MemoryCategory(
    val displayName: String,
    val description: String
) {
    SESSION("Session Memory", "Active conversation context cleared when session closes."),
    SHORT_TERM("Short-Term Memory", "Recent task continuity within approved active workflows."),
    LONG_TERM("Long-Term Memory", "User-approved preferences, language, and standing instructions."),
    PROJECT("Project Memory", "Architecture decisions, completed phases, and pending tasks."),
    REFERENCE("Reference Memory", "Approved design references and technical specifications.")
}

data class MemoryRecord(
    val id: String,
    val category: MemoryCategory,
    val title: String,
    val summary: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val approvedByUser: Boolean
)

data class MemorySyncState(
    val isPaused: Boolean,
    val isCloudSyncEnabled: Boolean,
    val totalRecords: Int,
    val phaseStatus: String = "Phase 6 Active (Approval-Gated Local Memory)"
)

interface MemoryRepository {
    suspend fun requestSaveWithConsent(record: MemoryRecord): Result<Unit>
    suspend fun searchMemories(query: String, category: MemoryCategory? = null): List<MemoryRecord>
    suspend fun updateMemory(record: MemoryRecord): Result<Unit>
    suspend fun deleteMemory(recordId: String): Result<Unit>
    suspend fun exportMemoriesJson(): String
}
