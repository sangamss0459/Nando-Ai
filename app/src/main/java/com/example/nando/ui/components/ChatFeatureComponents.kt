package com.example.nando.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.features.NandoCustomFeature

@Composable
fun FeaturePickerDialog(
    activeFeatureId: String?,
    features: List<NandoCustomFeature>,
    onSelectFeature: (NandoCustomFeature?) -> Unit,
    onCreateNewFeature: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NandoColors.PanelSurface,
        title = {
            Text(
                text = "Select Nando Feature (Phase 4)",
                style = MaterialTheme.typography.titleLarge,
                color = NandoColors.ElectricCyan
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val isStandard = activeFeatureId == null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isStandard) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.PanelElevated,
                        border = BorderStroke(1.dp, if (isStandard) NandoColors.ElectricCyan else NandoColors.HudBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFeature(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Standard NANDO",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NandoColors.TextPrimary
                                )
                                Text(
                                    text = "General helpful assistant without custom specialization.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NandoColors.TextSecondary
                                )
                            }
                            if (isStandard) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = NandoColors.ElectricCyan)
                            }
                        }
                    }
                }

                if (features.isEmpty()) {
                    item {
                        Text(
                            text = "No custom features created yet. Tap '+ Create Feature' below to build your own!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextMuted,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                } else {
                    items(features, key = { it.id }) { feature ->
                        val selected = feature.id == activeFeatureId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.PanelElevated,
                            border = BorderStroke(1.dp, if (selected) NandoColors.ElectricCyan else NandoColors.HudBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectFeature(feature) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (selected) NandoColors.ElectricCyan else NandoColors.NeonAzure,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = feature.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NandoColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusBadge(label = feature.category.displayName, color = NandoColors.NeonAzure)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = feature.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NandoColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = NandoColors.ElectricCyan)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreateNewFeature) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Create Feature", color = NandoColors.ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NandoColors.TextSecondary)
            }
        }
    )
}
