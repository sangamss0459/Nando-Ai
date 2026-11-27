package com.example.nando.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.ui.NandoHudViewModel

@Composable
fun BrainControlScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val brainCatalog by viewModel.brainCatalog.collectAsStateWithLifecycle()
    val agents = viewModel.registeredAgents

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = NandoColors.PanelSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NandoColors.HudBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("brain_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_button),
                                tint = NandoColors.ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "AI BRAIN CONTROL CENTER",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NandoColors.ElectricCyan
                            )
                            Text(
                                text = "Phase 1 Multi-Brain Architecture & Provider Registry",
                                style = MaterialTheme.typography.labelSmall,
                                color = NandoColors.TextSecondary
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudPanel(
                        title = "Multi-Brain Policy",
                        trailingBadge = "PHASE 2 PENDING"
                    ) {
                        Text(
                            text = "Select your preferred AI Brain below. Live API adapters, model discovery, and streaming launch in Phase 2. Nando never pretends an unconfigured provider is connected or invents API responses.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextSecondary
                        )
                    }
                }

                items(brainCatalog, key = { it.provider.id }) { registration ->
                    val isSelected = settings.activeBrain == registration.provider
                    val statusLabel = when (val st = registration.status) {
                        is ProviderConnectionStatus.NotConfigured -> "DISCONNECTED • PHASE 2"
                        is ProviderConnectionStatus.Connecting -> "CONNECTING"
                        is ProviderConnectionStatus.Connected -> "CONNECTED (${st.activeModel})"
                        is ProviderConnectionStatus.Error -> "ERROR"
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) NandoColors.PanelElevated else NandoColors.PanelSurface.copy(alpha = 0.8f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) NandoColors.ElectricCyan else NandoColors.HudBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { viewModel.selectActiveBrain(registration.provider) }
                            .testTag("brain_option_${registration.provider.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = if (isSelected) NandoColors.ElectricCyan else NandoColors.TextSecondary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = registration.provider.brainLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NandoColors.TextPrimary
                                        )
                                        Text(
                                            text = registration.provider.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NandoColors.TextSecondary
                                        )
                                    }
                                }
                                val isConnected = registration.status is ProviderConnectionStatus.Connected
                                StatusBadge(
                                    label = if (isSelected) "ACTIVE" else if (isConnected) "CONNECTED" else "PHASE 2",
                                    color = if (isSelected || isConnected) NandoColors.ElectricCyan else NandoColors.StatusWarning
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = registration.provider.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Adapter status: $statusLabel • Token counter: ${registration.tokenUsage.totalTokens}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (registration.status is ProviderConnectionStatus.Connected) {
                                    NandoColors.StatusOnline
                                } else {
                                    NandoColors.TextMuted
                                }
                            )
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Registered Multi-Agent Roster (${agents.size})",
                        trailingBadge = "APPROVAL GATED"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            agents.forEach { agent ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = agent.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NandoColors.TextPrimary
                                        )
                                        Text(
                                            text = agent.specialty,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NandoColors.TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(label = agent.targetPhase, color = NandoColors.NeonAzure)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
