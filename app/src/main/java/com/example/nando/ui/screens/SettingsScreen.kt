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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import com.example.nando.ui.NandoHudViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit,
    onOpenBrainCenter: () -> Unit,
    onOpenVoiceStudio: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val auditLog by viewModel.auditLog.collectAsStateWithLifecycle()
    val memorySync = viewModel.memorySyncSummary(settings)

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
                                .testTag("settings_back_button")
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
                                text = "SETTINGS & CONTROL CENTER",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NandoColors.ElectricCyan
                            )
                            Text(
                                text = "User-Controlled Configuration • All Phases Active",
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
                // 1. Strict User Control Policy (Always Locked ON)
                item {
                    HudPanel(
                        title = "Strict User Control System",
                        accentColor = NandoColors.StatusOnline,
                        trailingBadge = "ENFORCED"
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = NandoColors.StatusOnline
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Nando never executes actions, opens external apps, writes memories, or sends messages without explaining the action and asking 'May I proceed?'",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextPrimary
                            )
                        }
                    }
                }

                // 2. AI Brain Link
                item {
                    HudPanel(
                        title = "AI Brain Preference",
                        trailingBadge = settings.activeBrain.brainLabel
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Selected: ${settings.activeBrain.displayName}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = NandoColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onOpenBrainCenter,
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                modifier = Modifier.testTag("settings_manage_brains_button")
                            ) {
                                Text("Manage", color = NandoColors.ElectricCyan)
                            }
                        }
                    }
                }

                // 3. Language Settings
                item {
                    HudPanel(
                        title = "Assistant Language",
                        trailingBadge = settings.language.displayName.uppercase()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AssistantLanguage.entries.forEach { lang ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { viewModel.selectLanguage(lang) }
                                        .padding(vertical = 4.dp)
                                        .testTag("lang_option_${lang.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = settings.language == lang,
                                        onClick = { viewModel.selectLanguage(lang) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = NandoColors.ElectricCyan,
                                            unselectedColor = NandoColors.TextSecondary
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = NandoColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Personality Settings
                item {
                    HudPanel(
                        title = "Female Assistant Personality",
                        trailingBadge = "CUSTOMIZABLE"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistantPersonality.entries.forEach { style ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { viewModel.selectPersonality(style) }
                                        .padding(vertical = 4.dp)
                                        .testTag("personality_option_${style.id}"),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    RadioButton(
                                        selected = settings.personality == style,
                                        onClick = { viewModel.selectPersonality(style) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = NandoColors.ElectricCyan,
                                            unselectedColor = NandoColors.TextSecondary
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = style.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NandoColors.TextPrimary
                                        )
                                        Text(
                                            text = style.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NandoColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4.5 Female Voice Engine Settings
                item {
                    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
                    HudPanel(
                        title = "Female Voice Engine (Phase 5)",
                        trailingBadge = if (voiceState.isTtsReady) "READY" else "INIT"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Profile: ${voiceState.selectedVoiceLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NandoColors.ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onOpenVoiceStudio,
                                border = BorderStroke(1.dp, NandoColors.ElectricCyan)
                            ) {
                                Text("Open Voice Studio", color = NandoColors.ElectricCyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSwitchRow(
                            title = "Mute Voice Output",
                            subtitle = "Silence Nando's spoken replies while keeping text on HUD",
                            checked = settings.voiceMuted,
                            onCheckedChange = viewModel::setVoiceMuted,
                            tag = "switch_voice_muted"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSwitchRow(
                            title = "Hands-Free Voice Loop",
                            subtitle = "Automatically listen for your next turn after Nando finishes speaking",
                            checked = settings.handsFreeLoop,
                            onCheckedChange = viewModel::setHandsFreeLoop,
                            tag = "switch_hands_free_loop"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Voice Input Engine",
                            style = MaterialTheme.typography.titleMedium,
                            color = NandoColors.TextPrimary
                        )
                        com.example.nando.voiceengine.VoiceInputMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { viewModel.setVoiceInputMode(mode) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.voiceInputMode == mode,
                                    onClick = { viewModel.setVoiceInputMode(mode) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = NandoColors.ElectricCyan,
                                        unselectedColor = NandoColors.TextSecondary
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NandoColors.TextPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Speech Speed: ${String.format(Locale.US, "%.2fx", settings.voiceSpeed)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextPrimary
                        )
                        androidx.compose.material3.Slider(
                            value = settings.voiceSpeed,
                            onValueChange = viewModel::setVoiceSpeed,
                            valueRange = 0.6f..1.6f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = NandoColors.ElectricCyan,
                                activeTrackColor = NandoColors.ElectricCyan
                            )
                        )
                        Text(
                            text = "Voice Pitch: ${String.format(Locale.US, "%.2fx", settings.voicePitch)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextPrimary
                        )
                        androidx.compose.material3.Slider(
                            value = settings.voicePitch,
                            onValueChange = viewModel::setVoicePitch,
                            valueRange = 0.7f..1.4f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = NandoColors.ElectricCyan,
                                activeTrackColor = NandoColors.ElectricCyan
                            )
                        )
                    }
                }

                // 5. HUD & Memory Readiness Controls
                item {
                    HudPanel(
                        title = "HUD & Memory Controls",
                        trailingBadge = "DATASTORE"
                    ) {
                        SettingsSwitchRow(
                            title = "Animated Circular HUD Core",
                            subtitle = "Smooth rotating cyan orbital rings on Home HUD",
                            checked = settings.animationsEnabled,
                            onCheckedChange = viewModel::setAnimationsEnabled,
                            tag = "switch_hud_animations"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSwitchRow(
                            title = "Pause Persistent Memory",
                            subtitle = memorySync.phaseStatus,
                            checked = settings.memoryPaused,
                            onCheckedChange = viewModel::setMemoryPaused,
                            tag = "switch_memory_paused"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSwitchRow(
                            title = "Cross-Device Sync Preference",
                            subtitle = "Prepared for Phase 6 encrypted Android & Web sync",
                            checked = settings.cloudSyncEnabled,
                            onCheckedChange = viewModel::setCloudSyncEnabled,
                            tag = "switch_cloud_sync"
                        )
                    }
                }

                // 6. Permissions Audit
                item {
                    HudPanel(
                        title = "Device Permissions Audit",
                        trailingBadge = "LEAST PRIVILEGE"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            permissions.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NandoColors.DeepSpace.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, NandoColors.HudBorder.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.displayLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NandoColors.TextPrimary
                                            )
                                            StatusBadge(
                                                label = if (item.isGranted) "GRANTED" else "NOT REQUESTED",
                                                color = if (item.isGranted) NandoColors.StatusOnline else NandoColors.TextSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${item.phaseRequirement} • ${item.usageNote}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NandoColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Approval Audit Trail
                item {
                    HudPanel(
                        title = "User Approval Audit Log",
                        trailingBadge = "${auditLog.size} EVENTS"
                    ) {
                        if (auditLog.isEmpty()) {
                            Text(
                                text = "No approval decisions recorded in this session yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextSecondary
                            )
                        } else {
                            val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                auditLog.take(8).forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${fmt.format(Date(entry.timestampMillis))} • ${entry.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NandoColors.TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusBadge(
                                            label = entry.decision.label,
                                            color = if (entry.decision.name == "APPROVED") NandoColors.StatusOnline else NandoColors.StatusAlert
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Reset Settings
                item {
                    OutlinedButton(
                        onClick = { viewModel.requestResetSettings() },
                        border = BorderStroke(1.dp, NandoColors.StatusAlert.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NandoColors.StatusAlert),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_reset_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset Preferences to Defaults")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NandoColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = NandoColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NandoColors.DeepSpace,
                checkedTrackColor = NandoColors.ElectricCyan,
                uncheckedTrackColor = NandoColors.PanelElevated
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
