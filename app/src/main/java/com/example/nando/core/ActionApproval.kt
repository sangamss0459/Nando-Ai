package com.example.nando.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class ActionRiskLevel(val label: String) {
    LOW("Low Impact"),
    MEDIUM("External App / System"),
    HIGH("Consequential Action")
}

enum class ApprovalDecision(val label: String) {
    APPROVED("APPROVED"),
    DENIED("DENIED")
}

data class ApprovalRequest(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val whatToDo: String,
    val whyToDo: String,
    val requiredPermissions: String,
    val potentialChanges: String,
    val riskLevel: ActionRiskLevel,
    val onApproved: () -> Unit
)

data class ApprovalAuditEntry(
    val id: String,
    val title: String,
    val decision: ApprovalDecision,
    val timestampMillis: Long
)

class ActionApprovalCoordinator {
    private val _pendingRequest = MutableStateFlow<ApprovalRequest?>(null)
    val pendingRequest: StateFlow<ApprovalRequest?> = _pendingRequest.asStateFlow()

    private val _auditLog = MutableStateFlow<List<ApprovalAuditEntry>>(emptyList())
    val auditLog: StateFlow<List<ApprovalAuditEntry>> = _auditLog.asStateFlow()

    fun requestApproval(request: ApprovalRequest) {
        _pendingRequest.value = request
    }

    fun approveCurrent() {
        val current = _pendingRequest.value ?: return
        _pendingRequest.value = null
        recordDecision(current, ApprovalDecision.APPROVED)
        current.onApproved()
    }

    fun denyCurrent() {
        val current = _pendingRequest.value ?: return
        _pendingRequest.value = null
        recordDecision(current, ApprovalDecision.DENIED)
    }

    private fun recordDecision(request: ApprovalRequest, decision: ApprovalDecision) {
        val entry = ApprovalAuditEntry(
            id = request.id,
            title = request.title,
            decision = decision,
            timestampMillis = System.currentTimeMillis()
        )
        _auditLog.value = (listOf(entry) + _auditLog.value).take(50)
    }
}
