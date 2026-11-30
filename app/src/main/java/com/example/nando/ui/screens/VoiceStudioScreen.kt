package com.example.nando.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.NandoCoreReactor
import com.example.nando.designsystem.StatusBadge
import com.example.nando.designsystem.VoiceWaveformBar
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import com.example.nando.settings.VoicePreset
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.voiceengine.VoiceEnginePhase
import com.example.nando.voiceengine.VoiceInputMode
import java.util.Locale

@Composable
fun VoiceStudioScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit,
    onOpenFeatureForge: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val featureState by viewModel.customFeatureState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var draftText by remember { mutableStateOf("") }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onMicPermissionGrantedAndStart() else viewModel.onMicPermissionDenied()
    }

    val triggerMic = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.onMicPermissionGrantedAndStart()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) viewModel.sendVoiceOrTextMessage(spoken)
        }
    }

    val launchSystemMic = {
        val tag = if (settings.language == AssistantLanguage.HINDI) "hi-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Nando...")
        }
        try {
            systemVoiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.postNotice("System voice dialog unavailable on this device.")
        }
    }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(
                    color = NandoColors.PanelSurface.copy(alpha = 0.92f),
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
                                .testTag("voice_studio_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_button),
                                tint = NandoColors.ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FEMALE VOICE STUDIO",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NandoColors.ElectricCyan
                            )
                            Text(
                                text = "Phase 5 Active • Natural Voice-to-Voice Engine",
                                style = MaterialTheme.typography.labelSmall,
                                color = NandoColors.TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_studio_settings")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Open Settings", tint = NandoColors.ElectricCyan)
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    val phaseLabel = when (voiceState.phase) {
                        VoiceEnginePhase.LISTENING -> "LISTENING"
                        VoiceEnginePhase.THINKING -> "THINKING"
                        VoiceEnginePhase.SPEAKING -> "SPEAKING"
                        VoiceEnginePhase.IDLE -> if (voiceState.isTtsReady) "VOICE READY" else "INITIALIZING"
                    }
                    HudPanel(
                        title = "Phase 5 Live Voice Core",
                        trailingBadge = phaseLabel,
                        accentColor = if (voiceState.phase == VoiceEnginePhase.SPEAKING) NandoColors.StatusOnline else NandoColors.ElectricCyan
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NandoCoreReactor(
                                isOnline = telemetry.isNetworkOnline,
                                animationsEnabled = settings.animationsEnabled,
                                activeBrainLabel = voiceState.phase.name,
                                size = 96.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Voice: ${voiceState.selectedVoiceLabel}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NandoColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Hindi TTS: ${if (voiceState.isHindiTtsSupported) "Supported" else "Roman Hinglish Fallback"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (voiceState.isHindiTtsSupported) NandoColors.StatusOnline else NandoColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                VoiceWaveformBar(
                                    isListening = voiceState.phase == VoiceEnginePhase.LISTENING,
                                    isSpeaking = voiceState.phase == VoiceEnginePhase.SPEAKING,
                                    rmsLevel = voiceState.rmsLevel
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = if (voiceState.phase == VoiceEnginePhase.LISTENING) {
                                    { viewModel.finishVoiceCaptureNow() }
                                } else {
                                    triggerMic
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (voiceState.phase == VoiceEnginePhase.LISTENING) NandoColors.StatusOnline else NandoColors.ElectricCyan,
                                    contentColor = NandoColors.DeepSpace
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_studio_talk_button")
                            ) {
                                Icon(
                                    imageVector = if (voiceState.phase == VoiceEnginePhase.LISTENING) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (voiceState.phase == VoiceEnginePhase.LISTENING) "Send Voice" else "Talk to Nando")
                            }

                            IconButton(
                                onClick = launchSystemMic,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NandoColors.PanelElevated)
                                    .border(1.dp, NandoColors.HudBorder, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = "System Voice Dialog", tint = NandoColors.NeonAzure)
                            }

                            IconButton(
                                onClick = { viewModel.toggleVoiceMute() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NandoColors.PanelElevated)
                                    .border(1.dp, NandoColors.HudBorder, RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = if (settings.voiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (settings.voiceMuted) "Unmute" else "Mute",
                                    tint = if (settings.voiceMuted) NandoColors.StatusAlert else NandoColors.ElectricCyan
                                )
                            }

                            IconButton(
                                onClick = { viewModel.stopVoiceSession() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NandoColors.StatusAlert.copy(alpha = 0.16f))
                                    .border(1.dp, NandoColors.StatusAlert, RoundedCornerShape(10.dp))
                                    .testTag("voice_studio_stop_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = "Interrupt and stop speaking", tint = NandoColors.StatusAlert)
                            }
                        }

                        voiceState.lastError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = err, style = MaterialTheme.typography.labelMedium, color = NandoColors.StatusWarning)
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Live Voice Conversation & Quick Tests",
                        trailingBadge = "${conversation.size} TURNS"
                    ) {
                        val activeFeature = featureState.activeVoiceFeature
                        if (activeFeature != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(label = "Feature: ${activeFeature.name}", color = NandoColors.StatusOnline)
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NandoColors.StatusAlert,
                                    modifier = Modifier.clickable { viewModel.activateFeatureInVoice(null) }
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Standard Nando Voice Persona",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NandoColors.TextSecondary
                                )
                                Text(
                                    text = "+ Use Custom Feature",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NandoColors.ElectricCyan,
                                    modifier = Modifier.clickable(onClick = onOpenFeatureForge)
                                )
                            }
                        }

                        val latestModel = streamingReply?.takeIf { it.isNotBlank() }
                            ?: conversation.lastOrNull { !it.isUser }?.text
                            ?: viewModel.greetingForLanguage(settings.language, telemetry.isNetworkOnline)
                        val latestUser = conversation.lastOrNull { it.isUser }?.text

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NandoColors.DeepSpace.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, NandoColors.HudBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!latestUser.isNullOrBlank()) {
                                    Text("You: $latestUser", style = MaterialTheme.typography.labelMedium, color = NandoColors.ElectricCyan)
                                }
                                Text("Nando: $latestModel", style = MaterialTheme.typography.bodyMedium, color = NandoColors.TextPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Speak Greeting" to { viewModel.speakGreetingAloud() },
                                "Voice Test: English" to { viewModel.speakVoiceSample("Hello! I am Nando, your female AI assistant. Phase 5 voice engine is active.") },
                                "Voice Test: Hinglish" to { viewModel.speakVoiceSample("Namaste! Main Nando hoon, aur Phase 5 female voice engine ab active hai.") },
                                "Ask: Kaise ho?" to { viewModel.sendVoiceOrTextMessage("Kaise ho Nando?") }
                            ).forEach { (label, action) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NandoColors.ElectricCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier.clickable(onClick = action)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NandoColors.ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draftText,
                                onValueChange = { draftText = it },
                                placeholder = { Text("Type anything for Nando to answer & speak...", color = NandoColors.TextMuted) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (draftText.isNotBlank()) {
                                            viewModel.sendVoiceOrTextMessage(draftText)
                                            draftText = ""
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NandoColors.ElectricCyan,
                                    unfocusedBorderColor = NandoColors.HudBorder,
                                    focusedTextColor = NandoColors.TextPrimary,
                                    unfocusedTextColor = NandoColors.TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (draftText.isNotBlank()) {
                                        viewModel.sendVoiceOrTextMessage(draftText)
                                        draftText = ""
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NandoColors.ElectricCyan.copy(alpha = 0.18f))
                                    .border(1.dp, NandoColors.ElectricCyan, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice prompt", tint = NandoColors.ElectricCyan)
                            }
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Language, Personality & Presets",
                        trailingBadge = settings.language.displayName.uppercase()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistantLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) NandoColors.ElectricCyan.copy(alpha = 0.2f) else NandoColors.PanelElevated,
                                    border = BorderStroke(1.dp, if (selected) NandoColors.ElectricCyan else NandoColors.HudBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.selectLanguage(lang) }
                                ) {
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) NandoColors.ElectricCyan else NandoColors.TextPrimary,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Quick Voice Presets", style = MaterialTheme.typography.labelLarge, color = NandoColors.TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoicePreset.entries.forEach { preset ->
                                val active = kotlin.math.abs(settings.voiceSpeed - preset.speed) < 0.03f &&
                                    kotlin.math.abs(settings.voicePitch - preset.pitch) < 0.03f
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) NandoColors.StatusOnline.copy(alpha = 0.18f) else NandoColors.PanelElevated,
                                    border = BorderStroke(1.dp, if (active) NandoColors.StatusOnline else NandoColors.HudBorder),
                                    modifier = Modifier.clickable { viewModel.applyVoicePreset(preset) }
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) NandoColors.StatusOnline else NandoColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Personality Tone", style = MaterialTheme.typography.labelLarge, color = NandoColors.TextPrimary)
                        AssistantPersonality.entries.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { viewModel.selectPersonality(p) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.personality == p,
                                    onClick = { viewModel.selectPersonality(p) },
                                    colors = RadioButtonDefaults.colors(selectedColor = NandoColors.ElectricCyan)
                                )
                                Column {
                                    Text(p.displayName, style = MaterialTheme.typography.bodyMedium, color = NandoColors.TextPrimary)
                                    Text(p.summary, style = MaterialTheme.typography.labelSmall, color = NandoColors.TextSecondary)
                                }
                            }
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Installed Voice Profiles (${voiceState.availableVoices.size})",
                        trailingBadge = "ON-DEVICE TTS"
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.selectPreferredVoice("", "Auto female voice profile selected.") },
                            border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NandoColors.ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Select Best Female Voice", color = NandoColors.ElectricCyan)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (voiceState.availableVoices.isEmpty()) {
                            Text(
                                text = "Using device default installed TTS voice profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NandoColors.TextSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                voiceState.availableVoices.forEach { profile ->
                                    val selected = profile.name == voiceState.selectedVoiceName
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) NandoColors.ElectricCyan.copy(alpha = 0.16f) else NandoColors.DeepSpace.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, if (selected) NandoColors.ElectricCyan else NandoColors.HudBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectPreferredVoice(
                                                    profile.name,
                                                    "Hello, this is Nando speaking with this voice profile."
                                                )
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    imageVector = Icons.Filled.GraphicEq,
                                                    contentDescription = null,
                                                    tint = if (selected) NandoColors.ElectricCyan else NandoColors.NeonAzure,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = profile.displayLabel,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = NandoColors.TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = profile.languageTag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NandoColors.TextSecondary
                                                    )
                                                }
                                            }
                                            if (profile.isFemaleLikely) {
                                                StatusBadge(label = "FEMALE", color = NandoColors.StatusOnline)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Voice Calibration & Hands-Free",
                        trailingBadge = "PHASE 5"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hands-Free Voice Loop", style = MaterialTheme.typography.titleMedium, color = NandoColors.TextPrimary)
                                Text("Auto-listen for next question after Nando finishes speaking", style = MaterialTheme.typography.bodySmall, color = NandoColors.TextSecondary)
                            }
                            Switch(
                                checked = settings.handsFreeLoop,
                                onCheckedChange = viewModel::setHandsFreeLoop,
                                colors = SwitchDefaults.colors(checkedThumbColor = NandoColors.DeepSpace, checkedTrackColor = NandoColors.ElectricCyan)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Speech Speed: ${String.format(Locale.US, "%.2fx", settings.voiceSpeed)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextPrimary
                        )
                        Slider(
                            value = settings.voiceSpeed,
                            onValueChange = viewModel::setVoiceSpeed,
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(thumbColor = NandoColors.ElectricCyan, activeTrackColor = NandoColors.ElectricCyan)
                        )
                        Text(
                            text = "Voice Pitch: ${String.format(Locale.US, "%.2fx", settings.voicePitch)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextPrimary
                        )
                        Slider(
                            value = settings.voicePitch,
                            onValueChange = viewModel::setVoicePitch,
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = NandoColors.ElectricCyan, activeTrackColor = NandoColors.ElectricCyan)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Microphone Input Mode", style = MaterialTheme.typography.labelLarge, color = NandoColors.TextPrimary)
                        VoiceInputMode.entries.forEach { mode ->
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
                                    colors = RadioButtonDefaults.colors(selectedColor = NandoColors.ElectricCyan)
                                )
                                Text(mode.displayName, style = MaterialTheme.typography.bodyMedium, color = NandoColors.TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
