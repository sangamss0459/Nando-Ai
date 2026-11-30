package com.example.nando.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.plugins.NandoPluginCatalog
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.MarkdownMessageBody
import com.example.nando.ui.components.NandoScreenHeader

@Composable
fun PluginCenterScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit,
    onOpenModule: (String) -> Unit
) {
    val state by viewModel.pluginState.collectAsStateWithLifecycle()

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                NandoScreenHeader(
                    title = "Plugin & Multi-Agent Center",
                    subtitle = "${state.agents.size} Specialist Agents • ${state.plugins.count { it.isEnabled }}/${state.plugins.size} Plugins On",
                    badgeLabel = "PHASE 11 ACTIVE",
                    backTestTag = "plugins_back_button",
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudPanel(
                        title = "Smart Multi-Agent Task Router",
                        trailingBadge = if (state.isRunningAgent) "RUNNING..." else "10 AGENTS"
                    ) {
                        OutlinedTextField(
                            value = state.taskPrompt,
                            onValueChange = viewModel::updatePluginTaskPrompt,
                            label = { Text("Describe any task (e.g. 'Audit OWASP', 'Write Kotlin API', 'Package ZIP')") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plugin_router_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.previewRoutedAgent() },
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Hub, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Route Agent", color = NandoColors.ElectricCyan)
                            }
                            Button(
                                onClick = { viewModel.requestRunRoutedAgent() },
                                enabled = !state.isRunningAgent,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NandoColors.ElectricCyan,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run Agent")
                            }
                        }

                        state.routedAgent?.let { agent ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NandoColors.PanelElevated,
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Matched: ${agent.displayName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NandoColors.ElectricCyan
                                        )
                                        Text(
                                            text = agent.specialty,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NandoColors.TextSecondary
                                        )
                                    }
                                    state.routedModuleId?.takeIf { it != "plugins" }?.let { modId ->
                                        OutlinedButton(onClick = { onOpenModule(modId) }) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = NandoColors.ElectricCyan)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Open", color = NandoColors.ElectricCyan)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.agentResultMarkdown.isNotBlank()) {
                    item {
                        HudPanel(title = "Specialist Agent Output", trailingBadge = "ACTIVE") {
                            MarkdownMessageBody(text = state.agentResultMarkdown, isError = false)
                        }
                    }
                }

                item {
                    Text(
                        text = "CAPABILITY PLUGINS (APPROVAL-GATED)",
                        style = MaterialTheme.typography.labelLarge,
                        color = NandoColors.ElectricCyan
                    )
                }

                items(state.plugins, key = { it.descriptor.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NandoColors.PanelSurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, NandoColors.HudBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.descriptor.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NandoColors.TextPrimary
                                    )
                                    Text(
                                        text = "${item.descriptor.category} • ${item.descriptor.permissionsUsed}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NandoColors.ElectricCyan
                                    )
                                }
                                Switch(
                                    checked = item.isEnabled,
                                    onCheckedChange = { enable -> viewModel.requestTogglePlugin(item, enable) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NandoColors.DeepSpace,
                                        checkedTrackColor = NandoColors.ElectricCyan
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.descriptor.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onOpenModule(item.descriptor.targetModuleId) },
                                border = BorderStroke(1.dp, NandoColors.HudBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Open ${item.descriptor.phaseTag} Workspace", color = NandoColors.ElectricCyan)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "10 SPECIALIZED AGENTS REGISTRY",
                        style = MaterialTheme.typography.labelLarge,
                        color = NandoColors.ElectricCyan
                    )
                }

                items(state.agents, key = { it.id }) { agent ->
                    val targetMod = NandoPluginCatalog.targetModuleForAgent(agent)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NandoColors.DeepSpace.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, NandoColors.HudBorder.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = agent.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NandoColors.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusBadge(label = "ACTIVE", color = NandoColors.StatusOnline)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = agent.specialty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NandoColors.TextSecondary
                                )
                            }
                            if (targetMod != "plugins") {
                                OutlinedButton(onClick = { onOpenModule(targetMod) }) {
                                    Text("Launch", color = NandoColors.ElectricCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
