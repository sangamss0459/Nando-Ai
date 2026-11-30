package com.example.nando.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.ui.NandoHudViewModel

@Composable
fun BrainControlScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit,
    onOpenFeatureForge: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val brainCatalog by viewModel.brainCatalog.collectAsStateWithLifecycle()
    val featureState by viewModel.customFeatureState.collectAsStateWithLifecycle()
    val agents = viewModel.registeredAgents
    var keyConfigTarget by remember { mutableStateOf<AiProviderId?>(null) }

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
                                text = "Phase 3 Multi-Brain Engine & Live Adapters",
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
                        trailingBadge = "PHASE 3 ACTIVE",
                        accentColor = NandoColors.StatusOnline
                    ) {
                        Text(
                            text = "Gemini runs live via keyless Firebase AI Logic. Multi-Brain Mode orchestrates Proposer → Reviewer → Verifier across connected brains with your approval. External providers remain honestly disconnected unless you configure and test their API key.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextSecondary
                        )
                    }
                }

                item {
                    HudPanel(
                        title = "Phase 4 Feature Forge",
                        trailingBadge = "${featureState.enabledFeatures.size} CUSTOM",
                        accentColor = NandoColors.ElectricCyan
                    ) {
                        Text(
                            text = "Create and attach your own custom Nando skills, AI specialists, and quick workflows directly inside the app — manually or via AI Auto-Build.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NandoColors.ElectricCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onOpenFeatureForge)
                                .testTag("brain_open_feature_forge_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add / Manage Custom Nando Features",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NandoColors.ElectricCyan
                                )
                            }
                        }
                    }
                }

                items(brainCatalog, key = { it.provider.id }) { registration ->
                    val isSelected = settings.activeBrain == registration.provider
                    val isExternal = registration.provider != AiProviderId.GEMINI &&
                        registration.provider != AiProviderId.MULTI_BRAIN
                    val hasKey = viewModel.hasProviderApiKey(registration.provider)

                    val statusLabel = when (val st = registration.status) {
                        is ProviderConnectionStatus.NotConfigured -> "NOT CONFIGURED"
                        is ProviderConnectionStatus.Connecting -> "TESTING CONNECTION..."
                        is ProviderConnectionStatus.Connected ->
                            if (st.latencyMs > 0L) "CONNECTED (${st.latencyMs}ms • ${st.activeModel})"
                            else "CONNECTED (${st.activeModel})"
                        is ProviderConnectionStatus.Error -> "ERROR: ${st.message}"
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
                                    label = when {
                                        isSelected -> "ACTIVE"
                                        isConnected -> "CONNECTED"
                                        else -> "OFFLINE"
                                    },
                                    color = when {
                                        isSelected -> NandoColors.ElectricCyan
                                        isConnected -> NandoColors.StatusOnline
                                        else -> NandoColors.StatusWarning
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = registration.provider.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )

                            if (registration.availableModels.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    registration.availableModels.take(6).forEach { model ->
                                        val isModelActive = registration.configuredModel == model.modelId
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isModelActive) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.DeepSpace.copy(alpha = 0.7f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isModelActive) NandoColors.ElectricCyan else NandoColors.HudBorder
                                            ),
                                            modifier = Modifier.clickable {
                                                viewModel.selectProviderModel(registration.provider, model.modelId)
                                            }
                                        ) {
                                            Text(
                                                text = model.modelId,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isModelActive) NandoColors.ElectricCyan else NandoColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NandoColors.PanelElevated,
                                    border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clickable { viewModel.testBrainConnection(registration.provider) }
                                        .testTag("brain_test_${registration.provider.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NetworkCheck,
                                            contentDescription = null,
                                            tint = NandoColors.ElectricCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Test & Discover",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NandoColors.ElectricCyan
                                        )
                                    }
                                }

                                if (isExternal) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = NandoColors.PanelElevated,
                                        border = BorderStroke(1.dp, NandoColors.NeonAzure.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .clickable { keyConfigTarget = registration.provider }
                                            .testTag("brain_key_${registration.provider.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Key,
                                                contentDescription = null,
                                                tint = NandoColors.NeonAzure,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (hasKey) "Update Key" else "Add API Key",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NandoColors.NeonAzure
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "$statusLabel • Tokens: ${registration.tokenUsage.totalTokens}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (registration.status) {
                                    is ProviderConnectionStatus.Connected -> NandoColors.StatusOnline
                                    is ProviderConnectionStatus.Error -> NandoColors.StatusAlert
                                    else -> NandoColors.TextMuted
                                }
                            )
                            registration.lastRateLimitNote?.let { rateNote ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rateNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NandoColors.StatusWarning
                                )
                            }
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

    keyConfigTarget?.let { provider ->
        ExternalApiKeyDialog(
            provider = provider,
            onDismiss = { keyConfigTarget = null },
            onSave = { key ->
                viewModel.configureProviderKey(provider, key)
                keyConfigTarget = null
            }
        )
    }
}

@Composable
private fun ExternalApiKeyDialog(
    provider: AiProviderId,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var apiKey by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NandoColors.PanelSurface,
        title = {
            Text(
                text = "Configure ${provider.displayName}",
                style = MaterialTheme.typography.titleLarge,
                color = NandoColors.ElectricCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your personal ${provider.displayName} API key (stored privately on your device only). Leave blank and save to clear.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NandoColors.TextSecondary
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text("API Key") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NandoColors.ElectricCyan,
                        unfocusedBorderColor = NandoColors.HudBorder,
                        focusedTextColor = NandoColors.TextPrimary,
                        unfocusedTextColor = NandoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(apiKey) }) {
                Text("Save & Test", color = NandoColors.ElectricCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NandoColors.TextSecondary)
            }
        }
    )
}
