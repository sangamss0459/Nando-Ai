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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.NandoScreenHeader

private enum class CommsChannel(val label: String) {
    WHATSAPP("WhatsApp Draft"),
    EMAIL("Email Draft"),
    SMS("SMS Draft")
}

@Composable
fun DeviceControlScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit
) {
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf(CommsChannel.WHATSAPP) }
    var recipient by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                NandoScreenHeader(
                    title = "Device Control & Comms",
                    subtitle = "Approval-Gated Intents • Zero Auto-Send",
                    badgeLabel = "PHASE 9 ACTIVE",
                    backTestTag = "device_control_back_button",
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
                    HudPanel(title = "Web Search & System Launchers", trailingBadge = "MAY I PROCEED?") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search query") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { viewModel.requestWebSearch(searchQuery) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NandoColors.ElectricCyan,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Search")
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.requestOpenYouTube() },
                                border = BorderStroke(1.dp, NandoColors.HudBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("YouTube", color = NandoColors.TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { viewModel.requestOpenBrowser() },
                                border = BorderStroke(1.dp, NandoColors.HudBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Language, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Browser", color = NandoColors.TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.requestOpenMusic() },
                                border = BorderStroke(1.dp, NandoColors.HudBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Music", color = NandoColors.TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { viewModel.requestOpenDisplayBrightness() },
                                border = BorderStroke(1.dp, NandoColors.HudBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Brightness6, contentDescription = null, tint = NandoColors.ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Display", color = NandoColors.TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.requestOpenAndroidSettings() },
                            border = BorderStroke(1.dp, NandoColors.HudBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, tint = NandoColors.ElectricCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Android Settings", color = NandoColors.TextPrimary)
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Safe Communication Drafts",
                        trailingBadge = "USER SENDS",
                        accentColor = NandoColors.NeonAzure
                    ) {
                        Text(
                            text = "Nando prepares your draft inside WhatsApp, Email, or Messages and never sends automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommsChannel.entries.forEach { item ->
                                FilterChip(
                                    selected = channel == item,
                                    onClick = { channel = item },
                                    label = { Text(item.label.removeSuffix(" Draft")) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = {
                                Text(
                                    when (channel) {
                                        CommsChannel.WHATSAPP -> "Phone w/ country code (optional)"
                                        CommsChannel.EMAIL -> "Recipient Email"
                                        CommsChannel.SMS -> "Phone Number"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (channel == CommsChannel.EMAIL) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = subject,
                                onValueChange = { subject = it },
                                label = { Text("Email Subject") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message Draft Text") },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("device_draft_body_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                when (channel) {
                                    CommsChannel.WHATSAPP -> viewModel.requestDraftWhatsApp(recipient, body)
                                    CommsChannel.EMAIL -> viewModel.requestDraftEmail(recipient, subject, body)
                                    CommsChannel.SMS -> viewModel.requestDraftSms(recipient, body)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NandoColors.ElectricCyan,
                                contentColor = NandoColors.DeepSpace
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("device_open_draft_button")
                        ) {
                            Icon(
                                imageVector = when (channel) {
                                    CommsChannel.WHATSAPP -> Icons.AutoMirrored.Filled.Chat
                                    CommsChannel.EMAIL -> Icons.Filled.Email
                                    CommsChannel.SMS -> Icons.Filled.Sms
                                },
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Prepare ${channel.label} (Approval Required)")
                        }
                    }
                }

                item {
                    HudPanel(title = "Permissions Audit", trailingBadge = "LEAST PRIVILEGE") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            permissions.forEach { perm ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = perm.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NandoColors.TextPrimary
                                    )
                                    StatusBadge(
                                        label = if (perm.isGranted) "GRANTED" else "NOT REQUESTED",
                                        color = if (perm.isGranted) NandoColors.StatusOnline else NandoColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
