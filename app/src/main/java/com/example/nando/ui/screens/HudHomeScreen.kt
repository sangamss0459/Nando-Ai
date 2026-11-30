package com.example.nando.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nando.aiengine.VoiceTurnMessage
import com.example.nando.core.DeviceTelemetryRepository
import com.example.nando.core.DeviceTelemetrySnapshot
import com.example.nando.designsystem.HolographicGlobeCard
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.NandoCoreReactor
import com.example.nando.designsystem.StatusBadge
import com.example.nando.designsystem.VoiceWaveformBar
import com.example.nando.features.CustomFeatureUiState
import com.example.nando.features.NandoCustomFeature
import com.example.nando.settings.NandoSettingsState
import com.example.nando.ui.ClockSnapshot
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.voiceengine.VoiceEnginePhase
import com.example.nando.voiceengine.VoiceEngineState

@Composable
fun HudHomeScreen(
    viewModel: NandoHudViewModel,
    onOpenChatStudio: () -> Unit,
    onOpenBrainCenter: () -> Unit,
    onOpenFeatureForge: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModule: (String) -> Unit
) {
    val context = LocalContext.current
    val clock by viewModel.clock.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val auditLog by viewModel.auditLog.collectAsStateWithLifecycle()
    val featureState by viewModel.customFeatureState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onMicPermissionGrantedAndStart()
        } else {
            viewModel.onMicPermissionDenied()
        }
    }

    val triggerMicTap = remember(context) {
        {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                viewModel.onMicPermissionGrantedAndStart()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                viewModel.sendVoiceOrTextMessage(spoken)
            } else {
                viewModel.postNotice("No speech detected from system voice dialog.")
            }
        }
    }

    val launchSystemVoicePopup = remember(context, settings.language) {
        {
            val langTag = when (settings.language) {
                com.example.nando.settings.AssistantLanguage.HINDI -> "hi-IN"
                else -> "en-IN"
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Nando...")
            }
            try {
                systemSpeechLauncher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                viewModel.postNotice("System speech dialog not installed; using Direct Mic or Text input.")
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.postNotice("Selected media item via Android Photo Picker.")
        } else {
            viewModel.postNotice("Gallery picker closed with no item selected.")
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 84.dp)
                )
            },
            topBar = {
                HudTopHeader(
                    clock = clock,
                    telemetry = telemetry,
                    onOpenChatStudio = onOpenChatStudio,
                    onOpenBrainCenter = onOpenBrainCenter,
                    onOpenSettings = onOpenSettings
                )
            },
            bottomBar = {
                HudBottomDock(
                    voiceState = voiceState,
                    onHome = { viewModel.refreshTelemetry(); viewModel.postNotice("HUD telemetry refreshed.") },
                    onFiles = { onOpenModule("file_manager") },
                    onGallery = {
                        viewModel.requestOpenGalleryPicker {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    onMusic = { viewModel.requestOpenMusic() },
                    onMic = triggerMicTap,
                    onStop = { viewModel.stopVoiceSession() },
                    onNotifications = {
                        val count = auditLog.size
                        viewModel.postNotice("Approval audit log: $count recorded user decisions.")
                    },
                    onBrightness = { viewModel.requestOpenDisplayBrightness() },
                    onPower = {
                        viewModel.postNotice("NANDO active. Strict User Control Gate enforced.")
                    }
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideHud = maxWidth >= 820.dp

                if (isWideHud) {
                    WideJarvisHudLayout(
                        viewModel = viewModel,
                        telemetry = telemetry,
                        settings = settings,
                        voiceState = voiceState,
                        conversation = conversation,
                        streamingReply = streamingReply,
                        featureState = featureState,
                        onMicTap = triggerMicTap,
                        onSystemVoicePopup = launchSystemVoicePopup,
                        onOpenChatStudio = onOpenChatStudio,
                        onOpenBrainCenter = onOpenBrainCenter,
                        onOpenFeatureForge = onOpenFeatureForge,
                        onOpenModule = onOpenModule
                    )
                } else {
                    CompactJarvisHudLayout(
                        viewModel = viewModel,
                        telemetry = telemetry,
                        settings = settings,
                        voiceState = voiceState,
                        conversation = conversation,
                        streamingReply = streamingReply,
                        featureState = featureState,
                        onMicTap = triggerMicTap,
                        onSystemVoicePopup = launchSystemVoicePopup,
                        onOpenChatStudio = onOpenChatStudio,
                        onOpenBrainCenter = onOpenBrainCenter,
                        onOpenFeatureForge = onOpenFeatureForge,
                        onOpenModule = onOpenModule
                    )
                }
            }
        }
    }
}

@Composable
private fun HudTopHeader(
    clock: ClockSnapshot,
    telemetry: DeviceTelemetrySnapshot,
    onOpenChatStudio: () -> Unit,
    onOpenBrainCenter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = NandoColors.PanelSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, NandoColors.HudBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = clock.timeText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = NandoColors.ElectricCyan
                )
                Text(
                    text = clock.dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = NandoColors.TextSecondary
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "NANDO AI",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = NandoColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.isNetworkOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = if (telemetry.isNetworkOnline) NandoColors.StatusOnline else NandoColors.StatusWarning,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = telemetry.networkTransportLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telemetry.isNetworkOnline) NandoColors.StatusOnline else NandoColors.StatusWarning
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                            contentDescription = null,
                            tint = NandoColors.ElectricCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = telemetry.batteryPercent?.let { "$it%" } ?: "N/A",
                            style = MaterialTheme.typography.labelSmall,
                            color = NandoColors.TextPrimary
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenChatStudio,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Open Text Chat Studio",
                        tint = NandoColors.ElectricCyan
                    )
                }
                IconButton(
                    onClick = onOpenBrainCenter,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_brain_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = stringResource(R.string.cd_brain_button),
                        tint = NandoColors.ElectricCyan
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.cd_settings_button),
                        tint = NandoColors.ElectricCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun WideJarvisHudLayout(
    viewModel: NandoHudViewModel,
    telemetry: DeviceTelemetrySnapshot,
    settings: NandoSettingsState,
    voiceState: VoiceEngineState,
    conversation: List<VoiceTurnMessage>,
    streamingReply: String?,
    featureState: CustomFeatureUiState,
    onMicTap: () -> Unit,
    onSystemVoicePopup: () -> Unit,
    onOpenChatStudio: () -> Unit,
    onOpenBrainCenter: () -> Unit,
    onOpenFeatureForge: () -> Unit,
    onOpenModule: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AssistantVoiceCard(
                greeting = viewModel.greetingForLanguage(settings.language, telemetry.isNetworkOnline),
                settings = settings,
                voiceState = voiceState,
                conversation = conversation,
                streamingReply = streamingReply,
                activeVoiceFeature = featureState.activeVoiceFeature,
                onClearVoiceFeature = { viewModel.activateFeatureInVoice(null) },
                onOpenFeatureForge = onOpenFeatureForge,
                onOpenVoiceStudio = { onOpenModule("voice_engine") },
                onMicTap = onMicTap,
                onSystemVoicePopup = onSystemVoicePopup,
                onSendVoiceNow = { viewModel.finishVoiceCaptureNow() },
                onStopTap = { viewModel.stopVoiceSession() },
                onMuteToggle = { viewModel.toggleVoiceMute() },
                onHandsFreeToggle = { viewModel.toggleHandsFreeLoop() },
                onSpeakGreeting = { viewModel.speakGreetingAloud() },
                onClearChat = { viewModel.clearConversation() },
                onSendText = { viewModel.sendVoiceOrTextMessage(it) }
            )
            SystemStatusPanel(
                telemetry = telemetry,
                activeBrainLabel = settings.activeBrain.brainLabel,
                onSelectBrainClick = onOpenBrainCenter
            )
        }

        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            NandoCoreReactor(
                isOnline = telemetry.isNetworkOnline,
                animationsEnabled = settings.animationsEnabled,
                activeBrainLabel = "${settings.activeBrain.brainLabel} • ${voiceState.phase.name}",
                size = 240.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            ActivePhasesQuickStrip(onOpenModule = onOpenModule)
            Spacer(modifier = Modifier.height(14.dp))
            HolographicGlobeCard(modifier = Modifier.fillMaxWidth())
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomFeaturesHudPanel(
                pinnedFeatures = featureState.hudPinnedFeatures,
                totalCount = featureState.features.size,
                activeVoiceFeatureId = featureState.activeVoiceFeatureId,
                onAddFeature = onOpenFeatureForge,
                onOpenInChat = { feature ->
                    viewModel.openFeatureInChat(feature)
                    onOpenChatStudio()
                },
                onUseVoice = { feature ->
                    viewModel.activateFeatureInVoice(feature)
                }
            )
            QuickActionsPanel(
                onTextChat = onOpenChatStudio,
                onMultiBrain = onOpenBrainCenter,
                onOpenApps = { viewModel.requestOpenAndroidSettings() },
                onYouTube = { viewModel.requestOpenYouTube() },
                onWhatsApp = { viewModel.requestOpenWhatsApp() },
                onBrowseWeb = { viewModel.requestOpenBrowser() },
                onCoding = { onOpenModule("coding_studio") },
                onMoreTools = { onOpenModule("plugins") }
            )
            FeaturesPanel(onOpenModule = onOpenModule)
        }
    }
}

@Composable
private fun CompactJarvisHudLayout(
    viewModel: NandoHudViewModel,
    telemetry: DeviceTelemetrySnapshot,
    settings: NandoSettingsState,
    voiceState: VoiceEngineState,
    conversation: List<VoiceTurnMessage>,
    streamingReply: String?,
    featureState: CustomFeatureUiState,
    onMicTap: () -> Unit,
    onSystemVoicePopup: () -> Unit,
    onOpenChatStudio: () -> Unit,
    onOpenBrainCenter: () -> Unit,
    onOpenFeatureForge: () -> Unit,
    onOpenModule: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                NandoCoreReactor(
                    isOnline = telemetry.isNetworkOnline,
                    animationsEnabled = settings.animationsEnabled,
                    activeBrainLabel = "${settings.activeBrain.brainLabel} • ${voiceState.phase.name}",
                    size = 128.dp
                )
            }
        }
        item {
            ActivePhasesQuickStrip(onOpenModule = onOpenModule)
        }
        item {
            AssistantVoiceCard(
                greeting = viewModel.greetingForLanguage(settings.language, telemetry.isNetworkOnline),
                settings = settings,
                voiceState = voiceState,
                conversation = conversation,
                streamingReply = streamingReply,
                activeVoiceFeature = featureState.activeVoiceFeature,
                onClearVoiceFeature = { viewModel.activateFeatureInVoice(null) },
                onOpenFeatureForge = onOpenFeatureForge,
                onOpenVoiceStudio = { onOpenModule("voice_engine") },
                onMicTap = onMicTap,
                onSystemVoicePopup = onSystemVoicePopup,
                onSendVoiceNow = { viewModel.finishVoiceCaptureNow() },
                onStopTap = { viewModel.stopVoiceSession() },
                onMuteToggle = { viewModel.toggleVoiceMute() },
                onHandsFreeToggle = { viewModel.toggleHandsFreeLoop() },
                onSpeakGreeting = { viewModel.speakGreetingAloud() },
                onClearChat = { viewModel.clearConversation() },
                onSendText = { viewModel.sendVoiceOrTextMessage(it) }
            )
        }
        item {
            CustomFeaturesHudPanel(
                pinnedFeatures = featureState.hudPinnedFeatures,
                totalCount = featureState.features.size,
                activeVoiceFeatureId = featureState.activeVoiceFeatureId,
                onAddFeature = onOpenFeatureForge,
                onOpenInChat = { feature ->
                    viewModel.openFeatureInChat(feature)
                    onOpenChatStudio()
                },
                onUseVoice = { feature ->
                    viewModel.activateFeatureInVoice(feature)
                }
            )
        }
        item {
            HolographicGlobeCard(modifier = Modifier.fillMaxWidth())
        }
        item {
            SystemStatusPanel(
                telemetry = telemetry,
                activeBrainLabel = settings.activeBrain.brainLabel,
                onSelectBrainClick = onOpenBrainCenter
            )
        }
        item {
            QuickActionsPanel(
                onTextChat = onOpenChatStudio,
                onMultiBrain = onOpenBrainCenter,
                onOpenApps = { viewModel.requestOpenAndroidSettings() },
                onYouTube = { viewModel.requestOpenYouTube() },
                onWhatsApp = { viewModel.requestOpenWhatsApp() },
                onBrowseWeb = { viewModel.requestOpenBrowser() },
                onCoding = { onOpenModule("coding_studio") },
                onMoreTools = { onOpenModule("plugins") }
            )
        }
        item {
            FeaturesPanel(onOpenModule = onOpenModule)
        }
    }
}

@Composable
private fun AssistantVoiceCard(
    greeting: String,
    settings: NandoSettingsState,
    voiceState: VoiceEngineState,
    conversation: List<VoiceTurnMessage>,
    streamingReply: String?,
    activeVoiceFeature: NandoCustomFeature?,
    onClearVoiceFeature: () -> Unit,
    onOpenFeatureForge: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onMicTap: () -> Unit,
    onSystemVoicePopup: () -> Unit,
    onSendVoiceNow: () -> Unit,
    onStopTap: () -> Unit,
    onMuteToggle: () -> Unit,
    onHandsFreeToggle: () -> Unit,
    onSpeakGreeting: () -> Unit,
    onClearChat: () -> Unit,
    onSendText: (String) -> Unit
) {
    var draftText by remember { mutableStateOf("") }

    val (micBadgeText, micBadgeColor) = when (voiceState.phase) {
        VoiceEnginePhase.LISTENING -> "MIC ON • LISTENING" to NandoColors.ElectricCyan
        VoiceEnginePhase.THINKING -> "THINKING..." to NandoColors.StatusWarning
        VoiceEnginePhase.SPEAKING -> "SPEAKING" to NandoColors.StatusOnline
        VoiceEnginePhase.IDLE -> "MIC OFF • READY" to NandoColors.TextSecondary
    }

    HudPanel(
        title = "Nando Voice Assistant",
        trailingBadge = micBadgeText,
        accentColor = micBadgeColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 2.dp,
                        color = if (voiceState.phase == VoiceEnginePhase.SPEAKING) NandoColors.StatusOnline else NandoColors.ElectricCyan,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(NandoColors.DeepSpace)
                    .clickable(onClick = onSpeakGreeting)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_nando_avatar),
                    contentDescription = stringResource(R.string.cd_nando_avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(label = settings.language.displayName, color = NandoColors.NeonAzure)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (settings.handsFreeLoop) NandoColors.StatusOnline.copy(alpha = 0.16f) else NandoColors.PanelElevated,
                        border = BorderStroke(
                            1.dp,
                            if (settings.handsFreeLoop) NandoColors.StatusOnline else NandoColors.HudBorder
                        ),
                        modifier = Modifier.clickable(onClick = onHandsFreeToggle)
                    ) {
                        Text(
                            text = if (settings.handsFreeLoop) "LOOP: ON" else "LOOP: OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.handsFreeLoop) NandoColors.StatusOnline else NandoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NandoColors.ElectricCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clickable(onClick = onSpeakGreeting)
                            .testTag("assistant_test_voice_chip")
                    ) {
                        Text(
                            text = "TEST VOICE",
                            style = MaterialTheme.typography.labelSmall,
                            color = NandoColors.ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NandoColors.StatusOnline.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NandoColors.StatusOnline.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .clickable(onClick = onOpenVoiceStudio)
                            .testTag("assistant_voice_studio_chip")
                    ) {
                        Text(
                            text = "P5 STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = NandoColors.StatusOnline,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (activeVoiceFeature != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NandoColors.StatusOnline.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NandoColors.StatusOnline),
                            modifier = Modifier
                                .clickable(onClick = onClearVoiceFeature)
                                .testTag("assistant_active_voice_feature_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Mode: ${activeVoiceFeature.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NandoColors.StatusOnline
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Reset standard voice mode",
                                    tint = NandoColors.StatusOnline,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NandoColors.PanelElevated,
                            border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable(onClick = onOpenFeatureForge)
                        ) {
                            Text(
                                text = "+ FEATURE",
                                style = MaterialTheme.typography.labelSmall,
                                color = NandoColors.ElectricCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val latestModelReply = streamingReply?.takeIf { it.isNotBlank() }
                    ?: if (voiceState.phase == VoiceEnginePhase.THINKING) {
                        "Soch rahi hoon..."
                    } else {
                        conversation.lastOrNull { !it.isUser }?.text ?: greeting
                    }

                val latestUserPrompt = when {
                    voiceState.phase == VoiceEnginePhase.LISTENING && voiceState.partialTranscript.isNotBlank() ->
                        voiceState.partialTranscript
                    else -> conversation.lastOrNull { it.isUser }?.text?.let { "You: $it" }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NandoColors.PanelElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, NandoColors.HudBorderBright.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        if (!latestUserPrompt.isNullOrBlank()) {
                            Text(
                                text = latestUserPrompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = NandoColors.ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = latestModelReply,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextPrimary
                        )
                    }
                }
            }
        }

        if (voiceState.lastError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NandoColors.StatusWarning.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, NandoColors.StatusWarning.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = voiceState.lastError,
                    style = MaterialTheme.typography.labelMedium,
                    color = NandoColors.StatusWarning,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick 1-tap starter prompts to test Gemini answer + female TTS speech anytime
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Hi Nando!", "Kaise ho?").forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NandoColors.DeepSpace.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, NandoColors.HudBorder.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clickable { onSendText(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = NandoColors.ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (conversation.isNotEmpty()) {
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NandoColors.DeepSpace.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, NandoColors.HudBorder.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable(onClick = onClearChat)
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = NandoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Voice Action Controls: Talk / Send Voice / System Mic / Mute / Stop
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = if (voiceState.phase == VoiceEnginePhase.LISTENING) onSendVoiceNow else onMicTap,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (voiceState.phase == VoiceEnginePhase.LISTENING) {
                        NandoColors.StatusOnline
                    } else {
                        NandoColors.ElectricCyan
                    },
                    contentColor = NandoColors.DeepSpace
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("assistant_talk_button")
            ) {
                Icon(
                    imageVector = if (voiceState.phase == VoiceEnginePhase.LISTENING) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (voiceState.phase == VoiceEnginePhase.LISTENING) "Send Voice" else "Talk to Nando",
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onSystemVoicePopup,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NandoColors.PanelElevated)
                    .border(1.dp, NandoColors.HudBorder, RoundedCornerShape(10.dp))
                    .testTag("assistant_system_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = "System Voice Dialog",
                    tint = NandoColors.NeonAzure
                )
            }

            IconButton(
                onClick = onMuteToggle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NandoColors.PanelElevated)
                    .border(1.dp, NandoColors.HudBorder, RoundedCornerShape(10.dp))
                    .testTag("assistant_mute_button")
            ) {
                Icon(
                    imageVector = if (settings.voiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (settings.voiceMuted) "Unmute Nando" else "Mute Nando",
                    tint = if (settings.voiceMuted) NandoColors.StatusAlert else NandoColors.ElectricCyan
                )
            }

            if (voiceState.phase != VoiceEnginePhase.IDLE) {
                IconButton(
                    onClick = onStopTap,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(NandoColors.StatusAlert.copy(alpha = 0.2f))
                        .border(1.dp, NandoColors.StatusAlert, RoundedCornerShape(10.dp))
                        .testTag("assistant_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.cd_stop_button),
                        tint = NandoColors.StatusAlert
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Direct text message fallback (also speaks Nando's reply aloud)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                placeholder = {
                    Text(
                        text = "Bolkar ya likhkar baat karein...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NandoColors.TextMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (draftText.isNotBlank()) {
                            onSendText(draftText)
                            draftText = ""
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NandoColors.ElectricCyan,
                    unfocusedBorderColor = NandoColors.HudBorder,
                    focusedTextColor = NandoColors.TextPrimary,
                    unfocusedTextColor = NandoColors.TextPrimary,
                    cursorColor = NandoColors.ElectricCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_text_input")
            )
            IconButton(
                onClick = {
                    if (draftText.isNotBlank()) {
                        onSendText(draftText)
                        draftText = ""
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NandoColors.ElectricCyan.copy(alpha = 0.18f))
                    .border(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .testTag("assistant_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message to Nando",
                    tint = NandoColors.ElectricCyan
                )
            }
        }
    }
}

@Composable
private fun SystemStatusPanel(
    telemetry: DeviceTelemetrySnapshot,
    activeBrainLabel: String,
    onSelectBrainClick: () -> Unit
) {
    HudPanel(
        title = "System Status",
        trailingBadge = "LIVE OS"
    ) {
        TelemetryProgressRow(
            label = "CPU",
            detail = telemetry.cpuStatusLabel,
            progress = null
        )
        Spacer(modifier = Modifier.height(8.dp))
        TelemetryProgressRow(
            label = "RAM",
            detail = "${DeviceTelemetryRepository.formatGb(telemetry.ramUsedGb)} / ${DeviceTelemetryRepository.formatGb(telemetry.ramTotalGb)} (${telemetry.ramPercent}%)",
            progress = telemetry.ramPercent / 100f
        )
        Spacer(modifier = Modifier.height(8.dp))
        TelemetryProgressRow(
            label = "STORAGE",
            detail = "${DeviceTelemetryRepository.formatGb(telemetry.storageUsedGb)} / ${DeviceTelemetryRepository.formatGb(telemetry.storageTotalGb)} (${telemetry.storagePercent}%)",
            progress = telemetry.storagePercent / 100f
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NETWORK",
                style = MaterialTheme.typography.labelMedium,
                color = NandoColors.TextSecondary
            )
            Text(
                text = if (telemetry.isNetworkOnline) "ONLINE (${telemetry.networkTransportLabel})" else "OFFLINE",
                style = MaterialTheme.typography.labelMedium,
                color = if (telemetry.isNetworkOnline) NandoColors.StatusOnline else NandoColors.StatusWarning
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = NandoColors.PanelElevated,
            border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(onClick = onSelectBrainClick)
                .testTag("active_brain_selector_chip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = NandoColors.ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Active AI: $activeBrainLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = NandoColors.TextPrimary
                    )
                }
                StatusBadge(label = "SWITCH", color = NandoColors.ElectricCyan)
            }
        }
    }
}

@Composable
private fun TelemetryProgressRow(
    label: String,
    detail: String,
    progress: Float?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NandoColors.TextSecondary
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelMedium,
                color = NandoColors.TextPrimary
            )
        }
        if (progress != null) {
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NandoColors.ElectricCyan,
                trackColor = NandoColors.HudBorder.copy(alpha = 0.35f)
            )
        }
    }
}

@Composable
private fun ActivePhasesQuickStrip(
    onOpenModule: (String) -> Unit
) {
    val chips = listOf(
        Triple("Phase 1: Core & Settings", Icons.Filled.Settings, "settings"),
        Triple("Phase 2: Chat Studio", Icons.AutoMirrored.Filled.Chat, "chat"),
        Triple("Phase 3: Multi-Brain", Icons.Filled.Psychology, "ai_engine"),
        Triple("Phase 4: Feature Forge", Icons.Filled.AutoAwesome, "feature_forge"),
        Triple("Phase 5: Voice Studio", Icons.Filled.Mic, "voice_engine"),
        Triple("Phase 6: Memory", Icons.Filled.Memory, "memory"),
        Triple("Phase 7: Coding", Icons.Filled.Code, "coding_studio"),
        Triple("Phase 8: Security", Icons.Filled.Security, "cybersecurity"),
        Triple("Phase 9: Device", Icons.Filled.TouchApp, "device_control"),
        Triple("Phase 10: Files & ZIP", Icons.Filled.Folder, "file_manager"),
        Triple("Phase 11: Plugins", Icons.Filled.Extension, "plugins")
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { (label, icon, moduleId) ->
            val isHighlighted = moduleId == "chat" || moduleId == "ai_engine" || moduleId == "feature_forge"
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isHighlighted) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.PanelElevated.copy(alpha = 0.9f),
                border = BorderStroke(
                    1.dp,
                    if (isHighlighted) NandoColors.ElectricCyan else NandoColors.StatusOnline.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onOpenModule(moduleId) }
                    .testTag("phase_strip_$moduleId")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isHighlighted) NandoColors.ElectricCyan else NandoColors.StatusOnline,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = NandoColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomFeaturesHudPanel(
    pinnedFeatures: List<NandoCustomFeature>,
    totalCount: Int,
    activeVoiceFeatureId: String?,
    onAddFeature: () -> Unit,
    onOpenInChat: (NandoCustomFeature) -> Unit,
    onUseVoice: (NandoCustomFeature) -> Unit
) {
    HudPanel(
        title = "My Custom Features (Phase 4)",
        trailingBadge = "$totalCount SAVED",
        accentColor = NandoColors.ElectricCyan
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pinnedFeatures.isEmpty()) {
                Text(
                    text = "Build your own custom AI skills, bots & workflows inside Nando (manual or AI Auto-Build) and pin them here for 1-tap access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NandoColors.TextSecondary
                )
            } else {
                pinnedFeatures.forEach { feature ->
                    val isVoiceActive = feature.id == activeVoiceFeatureId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NandoColors.DeepSpace.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (isVoiceActive) NandoColors.StatusOnline else NandoColors.ElectricCyan.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = NandoColors.ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = feature.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NandoColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusBadge(
                                    label = feature.category.displayName,
                                    color = NandoColors.NeonAzure
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = feature.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = NandoColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NandoColors.ElectricCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenInChat(feature) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Run in Chat", style = MaterialTheme.typography.labelSmall, color = NandoColors.ElectricCyan)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isVoiceActive) NandoColors.StatusOnline.copy(alpha = 0.2f) else NandoColors.PanelElevated,
                                    border = BorderStroke(1.dp, if (isVoiceActive) NandoColors.StatusOnline else NandoColors.HudBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onUseVoice(feature) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = null, tint = if (isVoiceActive) NandoColors.StatusOnline else NandoColors.NeonAzure, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isVoiceActive) "Voice Active" else "Use Voice",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isVoiceActive) NandoColors.StatusOnline else NandoColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NandoColors.ElectricCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NandoColors.ElectricCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onAddFeature)
                    .testTag("hud_add_new_feature_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Add New Feature to Nando",
                        style = MaterialTheme.typography.labelLarge,
                        color = NandoColors.ElectricCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsPanel(
    onTextChat: () -> Unit,
    onMultiBrain: () -> Unit,
    onOpenApps: () -> Unit,
    onYouTube: () -> Unit,
    onWhatsApp: () -> Unit,
    onBrowseWeb: () -> Unit,
    onCoding: () -> Unit,
    onMoreTools: () -> Unit
) {
    HudPanel(
        title = "Quick Actions",
        trailingBadge = "APPROVAL GATE"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionTile(
                    label = "Text Chat (P2)",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    onClick = onTextChat,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_text_chat")
                )
                HudActionTile(
                    label = "Multi-Brain (P3)",
                    icon = Icons.Filled.Psychology,
                    onClick = onMultiBrain,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_multi_brain")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionTile(
                    label = "Open Apps",
                    icon = Icons.Filled.Apps,
                    onClick = onOpenApps,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_open_apps")
                )
                HudActionTile(
                    label = "YouTube",
                    icon = Icons.Filled.PlayCircle,
                    onClick = onYouTube,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_youtube")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionTile(
                    label = "WhatsApp",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    onClick = onWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_whatsapp")
                )
                HudActionTile(
                    label = "Browse Web",
                    icon = Icons.Filled.Language,
                    onClick = onBrowseWeb,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_browser")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionTile(
                    label = "Coding (P7)",
                    icon = Icons.Filled.Code,
                    onClick = onCoding,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_coding")
                )
                HudActionTile(
                    label = "More Tools (P11)",
                    icon = Icons.Filled.MoreHoriz,
                    onClick = onMoreTools,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_more_tools")
                )
            }
        }
    }
}

@Composable
private fun HudActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = NandoColors.PanelElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, NandoColors.HudBorderBright.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NandoColors.ElectricCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                color = NandoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturesPanel(
    onOpenModule: (String) -> Unit
) {
    HudPanel(
        title = "All Phases & Modules (1–11)",
        trailingBadge = "PHASE 1–11 ACTIVE"
    ) {
        val features = listOf(
            Triple("Core HUD & Settings", Icons.Filled.Settings, "settings" to "Phase 1 • Active"),
            Triple("Text Chat Studio", Icons.AutoMirrored.Filled.Chat, "chat" to "Phase 2 • Active"),
            Triple("Multi-Brain AI Engine", Icons.Filled.Psychology, "ai_engine" to "Phase 3 • Active"),
            Triple("Custom Feature Forge (+ Add)", Icons.Filled.AutoAwesome, "feature_forge" to "Phase 4 • Active"),
            Triple("Female Voice Studio", Icons.Filled.Mic, "voice_engine" to "Phase 5 • Active"),
            Triple("5-Tier Memory Center", Icons.Filled.Memory, "memory" to "Phase 6 • Active"),
            Triple("Coding Assistant", Icons.Filled.Code, "coding_studio" to "Phase 7 • Active"),
            Triple("Ethical Hacking Lab", Icons.Filled.Security, "cybersecurity" to "Phase 8 • Active"),
            Triple("Device Control & Comms", Icons.Filled.TouchApp, "device_control" to "Phase 9 • Active"),
            Triple("File & ZIP Manager", Icons.Filled.Folder, "file_manager" to "Phase 10 • Active"),
            Triple("Plugin & Agent Center", Icons.Filled.Extension, "plugins" to "Phase 11 • Active")
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            features.forEach { (title, icon, target) ->
                val (moduleId, phaseLabel) = target
                val badgeColor = NandoColors.StatusOnline
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NandoColors.DeepSpace.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, NandoColors.HudBorder.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenModule(moduleId) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = NandoColors.NeonAzure,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(label = phaseLabel, color = badgeColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudBottomDock(
    voiceState: VoiceEngineState,
    onHome: () -> Unit,
    onFiles: () -> Unit,
    onGallery: () -> Unit,
    onMusic: () -> Unit,
    onMic: () -> Unit,
    onStop: () -> Unit,
    onNotifications: () -> Unit,
    onBrightness: () -> Unit,
    onPower: () -> Unit
) {
    val isListening = voiceState.phase == VoiceEnginePhase.LISTENING
    val isSpeaking = voiceState.phase == VoiceEnginePhase.SPEAKING
    val micBgColor = when (voiceState.phase) {
        VoiceEnginePhase.LISTENING -> NandoColors.ElectricCyan
        VoiceEnginePhase.THINKING -> NandoColors.StatusWarning.copy(alpha = 0.25f)
        VoiceEnginePhase.SPEAKING -> NandoColors.StatusOnline.copy(alpha = 0.25f)
        VoiceEnginePhase.IDLE -> NandoColors.ElectricCyan.copy(alpha = 0.18f)
    }
    val micIconColor = when (voiceState.phase) {
        VoiceEnginePhase.LISTENING -> NandoColors.DeepSpace
        VoiceEnginePhase.THINKING -> NandoColors.StatusWarning
        VoiceEnginePhase.SPEAKING -> NandoColors.StatusOnline
        VoiceEnginePhase.IDLE -> NandoColors.ElectricCyan
    }

    Surface(
        color = NandoColors.PanelSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, NandoColors.HudBorderBright.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DockIconButton(Icons.Filled.Home, "Home", onHome, "dock_home")
            DockIconButton(Icons.Filled.Folder, "Files", onFiles, "dock_files")
            DockIconButton(Icons.Filled.PhotoLibrary, "Gallery", onGallery, "dock_gallery")
            DockIconButton(Icons.Filled.MusicNote, "Music", onMusic, "dock_music")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(NandoColors.PanelElevated)
                    .border(
                        width = if (isListening || isSpeaking) 1.5.dp else 1.dp,
                        color = if (isListening) NandoColors.ElectricCyan else if (isSpeaking) NandoColors.StatusOnline else NandoColors.ElectricCyan.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                IconButton(
                    onClick = onMic,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(micBgColor)
                        .testTag("dock_mic")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.cd_mic_button),
                        tint = micIconColor
                    )
                }
                Box(modifier = Modifier.width(54.dp)) {
                    VoiceWaveformBar(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        rmsLevel = voiceState.rmsLevel
                    )
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("dock_stop")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.cd_stop_button),
                        tint = NandoColors.StatusAlert
                    )
                }
            }

            DockIconButton(Icons.Filled.Notifications, "Alerts", onNotifications, "dock_notifications")
            DockIconButton(Icons.Filled.Brightness6, "Display", onBrightness, "dock_brightness")
            DockIconButton(Icons.Filled.PowerSettingsNew, "Power", onPower, "dock_power")
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = NandoColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
