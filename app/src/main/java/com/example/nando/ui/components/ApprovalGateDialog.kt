package com.example.nando.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalRequest
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge

@Composable
fun ApprovalGateDialog(
    request: ApprovalRequest,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    val riskColor = when (request.riskLevel) {
        ActionRiskLevel.LOW -> NandoColors.ElectricCyan
        ActionRiskLevel.MEDIUM -> NandoColors.StatusWarning
        ActionRiskLevel.HIGH -> NandoColors.StatusAlert
    }

    AlertDialog(
        onDismissRequest = onDeny,
        containerColor = NandoColors.PanelElevated,
        shape = RoundedCornerShape(18.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = NandoColors.ElectricCyan
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = NandoColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusBadge(label = request.riskLevel.label, color = riskColor)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ApprovalDetailRow(label = "WHAT", value = request.whatToDo)
                ApprovalDetailRow(label = "WHY", value = request.whyToDo)
                ApprovalDetailRow(label = "PERMISSIONS", value = request.requiredPermissions)
                ApprovalDetailRow(label = "CHANGES", value = request.potentialChanges)

                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NandoColors.ElectricCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = stringResource(R.string.approval_prompt_question),
                        style = MaterialTheme.typography.titleMedium,
                        color = NandoColors.ElectricCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NandoColors.ElectricCyan,
                    contentColor = NandoColors.DeepSpace
                ),
                modifier = Modifier.testTag("approval_approve_button")
            ) {
                Text(stringResource(R.string.approval_approve))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDeny,
                border = BorderStroke(1.dp, NandoColors.StatusAlert.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = NandoColors.StatusAlert
                ),
                modifier = Modifier.testTag("approval_deny_button")
            ) {
                Text(stringResource(R.string.approval_deny))
            }
        }
    )
}

@Composable
private fun ApprovalDetailRow(
    label: String,
    value: String
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NandoColors.ElectricCyan,
            modifier = Modifier.width(86.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = NandoColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
