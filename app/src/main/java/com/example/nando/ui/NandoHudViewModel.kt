package com.example.nando.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nando.aiengine.AiBrainRegistration
import com.example.nando.aiengine.AiProviderId
import com.example.nando.aiengine.GeminiVoiceBrain
import com.example.nando.aiengine.MultiBrainRegistryManager
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.aiengine.VoiceTurnMessage
import com.example.nando.chat.ChatAttachmentLoader
import com.example.nando.chat.ChatStudioController
import com.example.nando.chat.ChatStudioUiState
import com.example.nando.codingstudio.CodingActionType
import com.example.nando.codingstudio.CodingLanguage
import com.example.nando.codingstudio.CodingStudioController
import com.example.nando.codingstudio.CodingStudioUiState
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalAuditEntry
import com.example.nando.core.ApprovalRequest
import com.example.nando.core.DefaultAgentCoordinator
import com.example.nando.core.DeviceTelemetryRepository
import com.example.nando.core.DeviceTelemetrySnapshot
import com.example.nando.core.NandoAgentRole
import com.example.nando.cybersecurity.SecurityAuditMode
import com.example.nando.cybersecurity.SecurityLabController
import com.example.nando.cybersecurity.SecurityLabUiState
import com.example.nando.devicecontrol.DeviceLaunchOutcome
import com.example.nando.devicecontrol.DeviceLauncher
import com.example.nando.features.CustomFeatureController
import com.example.nando.features.CustomFeatureDraft
import com.example.nando.features.CustomFeatureUiState
import com.example.nando.features.NandoCustomFeature
import com.example.nando.filemanager.FileManagerController
import com.example.nando.filemanager.FileManagerUiState
import com.example.nando.filemanager.WorkspaceDocument
import com.example.nando.memory.MemoryCategory
import com.example.nando.memory.MemoryCenterController
import com.example.nando.memory.MemoryCenterUiState
import com.example.nando.memory.MemoryRecord
import com.example.nando.memory.MemorySyncState
import com.example.nando.permissions.PermissionAuditItem
import com.example.nando.permissions.PermissionGate
import com.example.nando.plugins.PluginCenterController
import com.example.nando.plugins.PluginCenterUiState
import com.example.nando.plugins.PluginUiItem
import com.example.nando.settings.AssistantLanguage
import com.example.nando.settings.AssistantPersonality
import com.example.nando.settings.NandoSettingsRepository
import com.example.nando.settings.NandoSettingsState
import com.example.nando.settings.VoicePreset
import com.example.nando.voiceengine.NandoVoiceEngine
import com.example.nando.voiceengine.VoiceEnginePhase
import com.example.nando.voiceengine.VoiceEngineState
import com.example.nando.voiceengine.VoiceInputMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "NandoHudViewModel"

data class ClockSnapshot(
    val timeText: String = "--:--:--",
    val dateText: String = "---"
)

class NandoHudViewModel(application: Application) : AndroidViewModel(application) {

    private val telemetryRepository = DeviceTelemetryRepository(application)
    private val settingsRepository = NandoSettingsRepository(application)
    private val permissionGate = PermissionGate(application)
    private val deviceLauncher = DeviceLauncher(application)
    private val agentCoordinator = DefaultAgentCoordinator()
    private val geminiVoiceBrain = GeminiVoiceBrain()
    val approvalCoordinator = ActionApprovalCoordinator()
    val multiBrainManager = MultiBrainRegistryManager(application)

    val settings: StateFlow<NandoSettingsState> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NandoSettingsState()
        )

    private val _clock = MutableStateFlow(readNow())
    val clock: StateFlow<ClockSnapshot> = _clock.asStateFlow()

    private val _telemetry = MutableStateFlow(telemetryRepository.captureSnapshot())
    val telemetry: StateFlow<DeviceTelemetrySnapshot> = _telemetry.asStateFlow()

    private val _permissions = MutableStateFlow(permissionGate.inspectPermissions())
    val permissions: StateFlow<List<PermissionAuditItem>> = _permissions.asStateFlow()

    val brainCatalog: StateFlow<List<AiBrainRegistration>> = multiBrainManager.registrations

    private val _conversation = MutableStateFlow<List<VoiceTurnMessage>>(emptyList())
    val conversation: StateFlow<List<VoiceTurnMessage>> = _conversation.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val chatController = ChatStudioController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val chatState: StateFlow<ChatStudioUiState> = chatController.state

    private val memoryController = MemoryCenterController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val memoryState: StateFlow<MemoryCenterUiState> = memoryController.state

    private val codingController = CodingStudioController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val codingState: StateFlow<CodingStudioUiState> = codingController.state

    private val securityController = SecurityLabController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val securityState: StateFlow<SecurityLabUiState> = securityController.state

    private val fileManagerController = FileManagerController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val fileManagerState: StateFlow<FileManagerUiState> = fileManagerController.state

    private val pluginController = PluginCenterController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val pluginState: StateFlow<PluginCenterUiState> = pluginController.state

    private val customFeatureController = CustomFeatureController(
        context = application,
        scope = viewModelScope,
        multiBrain = multiBrainManager,
        approvalCoordinator = approvalCoordinator,
        onStatusNotice = { msg -> _statusBanner.value = msg }
    )
    val customFeatureState: StateFlow<CustomFeatureUiState> = customFeatureController.state

    private var activeAiJob: Job? = null
    private var lastTurnWasVoice = false

    private val voiceEngine: NandoVoiceEngine = NandoVoiceEngine(
        context = application,
        onFinalTranscript = { spokenText ->
            lastTurnWasVoice = true
            sendVoiceOrTextMessage(spokenText)
        },
        onFinalAudioWav = { wavBytes ->
            lastTurnWasVoice = true
            sendRecordedAudio(wavBytes)
        },
        onAllSpeechFinished = {
            if (lastTurnWasVoice && settings.value.handsFreeLoop) {
                val hasMic = ContextCompat.checkSelfPermission(
                    getApplication(),
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    voiceEngine.startListening(settings.value.language)
                }
            }
        }
    )

    init {

        viewModelScope.launch {
            settings.collectLatest { s ->
                voiceEngine.updateVoicePreferences(
                    language = s.language,
                    speechRate = s.voiceSpeed,
                    pitch = s.voicePitch,
                    muted = s.voiceMuted,
                    inputMode = s.voiceInputMode,
                    preferredVoice = s.preferredVoiceName
                )
            }
        }
        viewModelScope.launch {
            while (isActive) {
                _clock.value = readNow()
                delay(1000L)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(5000L)
                refreshTelemetry()
            }
        }
    }

    val voiceState: StateFlow<VoiceEngineState> = voiceEngine.state
    val pendingApproval: StateFlow<ApprovalRequest?> = approvalCoordinator.pendingRequest
    val auditLog: StateFlow<List<ApprovalAuditEntry>> = approvalCoordinator.auditLog
    val registeredAgents: List<NandoAgentRole> = agentCoordinator.registeredAgents()
    val memoryCategories: List<MemoryCategory> = MemoryCategory.entries

    fun refreshTelemetry() {
        _telemetry.value = telemetryRepository.captureSnapshot()
        _permissions.value = permissionGate.inspectPermissions()
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun postNotice(message: String) {
        _statusBanner.value = message
    }

    // --- Live Female Voice & Gemini Conversation ---

    fun onMicPermissionGrantedAndStart() {
        refreshTelemetry()
        val phase = voiceState.value.phase
        if (phase == VoiceEnginePhase.LISTENING) {
            if (settings.value.voiceInputMode == VoiceInputMode.DIRECT_AUDIO) {
                voiceEngine.finishDirectWavRecording()
            } else {
                voiceEngine.stopListening()
            }
        } else {
            activeAiJob?.cancel()
            voiceEngine.startListening(settings.value.language)
        }
    }

    fun finishVoiceCaptureNow() {
        voiceEngine.finishDirectWavRecording()
    }

    fun onMicPermissionDenied() {
        refreshTelemetry()
        _statusBanner.value =
            "Microphone permission denied. Type below and Nando will still reply and speak aloud."
    }

    fun stopVoiceSession() {
        lastTurnWasVoice = false
        activeAiJob?.cancel()
        _streamingReply.value = null
        voiceEngine.stopAll()
    }

    fun toggleVoiceMute() {
        val next = !settings.value.voiceMuted
        viewModelScope.launch {
            settingsRepository.setVoiceMuted(next)
        }
        _statusBanner.value = if (next) "Nando voice muted." else "Nando voice unmuted."
    }

    fun toggleHandsFreeLoop() {
        val next = !settings.value.handsFreeLoop
        viewModelScope.launch {
            settingsRepository.setHandsFreeLoop(next)
        }
        _statusBanner.value = if (next) {
            "Hands-Free Loop ON: Nando will auto-listen after speaking."
        } else {
            "Hands-Free Loop OFF: Tap Mic for each turn."
        }
    }

    fun speakGreetingAloud() {
        lastTurnWasVoice = false
        if (settings.value.voiceMuted) {
            viewModelScope.launch { settingsRepository.setVoiceMuted(false) }
        }
        val greeting = greetingForLanguage(settings.value.language, telemetry.value.isNetworkOnline)
        val started = voiceEngine.speak(greeting, queueAdd = false)
        if (!started) {
            _statusBanner.value = "Device Text-to-Speech unavailable or muted. Check device TTS & media volume."
        }
    }

    fun clearConversation() {
        lastTurnWasVoice = false
        activeAiJob?.cancel()
        _streamingReply.value = null
        _conversation.value = emptyList()
        geminiVoiceBrain.resetConversation()
        voiceEngine.stopAll()
    }

    fun sendVoiceOrTextMessage(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return

        val currentSettings = settings.value
        val allowDevanagari = voiceState.value.isHindiTtsSupported
        val activeFeature = customFeatureState.value.activeVoiceFeature
        geminiVoiceBrain.setActiveFeatureInstruction(
            activeFeature?.let { "${it.name}: ${it.systemPrompt}" }
        )

        streamReplyFromFlow(
            userLabel = text,
            replyFlow = geminiVoiceBrain.streamReply(
                userText = text,
                language = currentSettings.language,
                personality = currentSettings.personality,
                allowDevanagari = allowDevanagari
            )
        )
    }

    fun speakVoiceSample(sampleText: String) {
        lastTurnWasVoice = false
        if (settings.value.voiceMuted) {
            viewModelScope.launch { settingsRepository.setVoiceMuted(false) }
        }
        val started = voiceEngine.speak(sampleText, queueAdd = false)
        if (!started) {
            _statusBanner.value = "Device Text-to-Speech unavailable. Check media volume or TTS engine."
        }
    }

    fun selectPreferredVoice(voiceName: String, previewText: String? = null) {
        viewModelScope.launch {
            settingsRepository.setPreferredVoiceName(voiceName)
            val s = settings.value
            voiceEngine.updateVoicePreferences(
                language = s.language,
                speechRate = s.voiceSpeed,
                pitch = s.voicePitch,
                muted = false,
                inputMode = s.voiceInputMode,
                preferredVoice = voiceName
            )
            if (s.voiceMuted) {
                settingsRepository.setVoiceMuted(false)
            }
            previewText?.takeIf { it.isNotBlank() }?.let { voiceEngine.speak(it, queueAdd = false) }
            _statusBanner.value = if (voiceName.isBlank()) {
                "Voice profile reset to automatic female selection."
            } else {
                "Voice profile updated."
            }
        }
    }

    fun applyVoicePreset(preset: VoicePreset) {
        viewModelScope.launch {
            settingsRepository.setVoiceSpeed(preset.speed)
            settingsRepository.setVoicePitch(preset.pitch)
            _statusBanner.value = "Voice preset active: ${preset.label}"
        }
    }

    private fun sendRecordedAudio(wavBytes: ByteArray) {
        val currentSettings = settings.value
        val allowDevanagari = voiceState.value.isHindiTtsSupported
        val activeFeature = customFeatureState.value.activeVoiceFeature
        geminiVoiceBrain.setActiveFeatureInstruction(
            activeFeature?.let { "${it.name}: ${it.systemPrompt}" }
        )

        streamReplyFromFlow(
            userLabel = "[Voice Message]",
            replyFlow = geminiVoiceBrain.streamReplyFromAudio(
                wavBytes = wavBytes,
                language = currentSettings.language,
                personality = currentSettings.personality,
                allowDevanagari = allowDevanagari
            )
        )
    }

    private fun streamReplyFromFlow(
        userLabel: String,
        replyFlow: Flow<String>
    ) {
        activeAiJob?.cancel()
        voiceEngine.stopSpeaking()

        _conversation.value = _conversation.value + VoiceTurnMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = userLabel
        )
        _streamingReply.value = ""
        voiceEngine.setThinking()

        val currentSettings = settings.value
        activeAiJob = viewModelScope.launch {
            val fullBuilder = StringBuilder()
            val sentenceBuffer = StringBuilder()
            var hasSpokenFirstChunk = false

            try {
                replyFlow.collect { chunk ->
                    fullBuilder.append(chunk)
                    sentenceBuffer.append(chunk)
                    _streamingReply.value = fullBuilder.toString()

                    val buffered = sentenceBuffer.toString()
                    val splitIdx = findSentenceBoundary(buffered, isFirstChunk = !hasSpokenFirstChunk)
                    if (splitIdx >= 0) {
                        val readySentence = buffered.substring(0, splitIdx + 1).trim()
                        val remainder = buffered.substring(splitIdx + 1)
                        sentenceBuffer.clear()
                        sentenceBuffer.append(remainder)
                        if (readySentence.isNotBlank() && !currentSettings.voiceMuted) {
                            if (voiceEngine.speak(readySentence, queueAdd = hasSpokenFirstChunk)) {
                                hasSpokenFirstChunk = true
                            }
                        }
                    }
                }

                val remaining = sentenceBuffer.toString().trim()
                if (remaining.isNotBlank() && !currentSettings.voiceMuted) {
                    if (voiceEngine.speak(remaining, queueAdd = hasSpokenFirstChunk)) {
                        hasSpokenFirstChunk = true
                    }
                }

                val finalReply = fullBuilder.toString().trim()
                _streamingReply.value = null
                if (finalReply.isNotEmpty()) {
                    _conversation.value = _conversation.value + VoiceTurnMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = finalReply
                    )
                    if (!hasSpokenFirstChunk || currentSettings.voiceMuted) {
                        voiceEngine.setIdle()
                    }
                } else {
                    val emptyMsg = "Gemini returned an empty response. Please try speaking clearly or typing again."
                    _conversation.value = _conversation.value + VoiceTurnMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = emptyMsg
                    )
                    voiceEngine.setIdle(emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice AI generation timed out", e)
                _streamingReply.value = null
                val timeoutMsg = "Response timed out after 60s. Check internet connection and try again."
                _conversation.value = _conversation.value + VoiceTurnMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = timeoutMsg
                )
                voiceEngine.setIdle(timeoutMsg)
            } catch (e: CancellationException) {
                _streamingReply.value = null
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI conversation failed", e)
                _streamingReply.value = null
                val err = e.localizedMessage ?: "Failed to connect to Gemini AI."
                _conversation.value = _conversation.value + VoiceTurnMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = "Error: $err"
                )
                voiceEngine.setIdle(err)
                _statusBanner.value = err
            }
        }
    }

    private fun findSentenceBoundary(text: String, isFirstChunk: Boolean): Int {
        for (i in text.indices) {
            val ch = text[i]
            if (ch == '.' || ch == '!' || ch == '?' || ch == '।' || ch == '\n') {
                if (i >= 3 || ch == '\n') {
                    return i
                }
            } else if (isFirstChunk && (ch == ',' || ch == ';' || ch == ':' || ch == '—') && i >= 14) {
                return i
            }
        }
        return -1
    }

    fun greetingForLanguage(language: AssistantLanguage, isOnline: Boolean): String {
        val netText = if (isOnline) "online" else "offline"
        return when (language) {
            AssistantLanguage.ENGLISH ->
                "Hi, I am Nando ($netText). Ask me anything—I am ready!"
            AssistantLanguage.HINDI ->
                "नमस्ते, मैं Nando हूँ ($netText)। बताइए, आज मैं आपकी क्या help कर सकती हूँ?"
            AssistantLanguage.HINGLISH ->
                "नमस्ते! मैं Nando हूँ ($netText)। बोलिए, आपकी क्या help करूँ?"
        }
    }

    fun memorySyncSummary(state: NandoSettingsState): MemorySyncState = MemorySyncState(
        isPaused = state.memoryPaused,
        isCloudSyncEnabled = state.cloudSyncEnabled,
        totalRecords = memoryState.value.allRecords.size,
        phaseStatus = "Phase 6 Active (${memoryState.value.allRecords.size} stored)"
    )

    // --- Approval-gated Device Launch Actions ---

    fun requestOpenYouTube() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open YouTube",
                whatToDo = "Launch the YouTube application or youtube.com in your browser.",
                whyToDo = "You tapped the YouTube Quick Action on the NANDO HUD.",
                requiredPermissions = "Standard Android Intent (no additional permissions).",
                potentialChanges = "Brings YouTube to the foreground and pauses NANDO HUD.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { handleLaunchOutcome(deviceLauncher.launchYouTube()) }
            )
        )
    }

    fun requestOpenWhatsApp() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open WhatsApp",
                whatToDo = "Launch WhatsApp if installed on this device.",
                whyToDo = "You tapped the WhatsApp Quick Action. Nando will never send messages automatically.",
                requiredPermissions = "Standard Android package launcher intent.",
                potentialChanges = "Switches foreground focus to WhatsApp.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { handleLaunchOutcome(deviceLauncher.launchWhatsApp()) }
            )
        )
    }

    fun requestOpenBrowser() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open Web Browser",
                whatToDo = "Open the device web browser to https://www.google.com.",
                whyToDo = "You tapped Browse Web on the NANDO HUD.",
                requiredPermissions = "Standard Android ACTION_VIEW Intent.",
                potentialChanges = "Opens an external browser tab outside NANDO AI.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { handleLaunchOutcome(deviceLauncher.launchBrowser()) }
            )
        )
    }

    fun requestOpenMusic() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open Music Player",
                whatToDo = "Launch the default Android music application.",
                whyToDo = "You selected Music from the NANDO HUD dock.",
                requiredPermissions = "Standard Android CATEGORY_APP_MUSIC Intent.",
                potentialChanges = "Opens your installed music app in the foreground.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { handleLaunchOutcome(deviceLauncher.launchMusicApp()) }
            )
        )
    }

    fun requestOpenDisplayBrightness() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open Display & Brightness Settings",
                whatToDo = "Open Android System Display Settings so you can adjust screen brightness.",
                whyToDo = "You tapped the Brightness control in the HUD dock.",
                requiredPermissions = "Official Android Settings Intent (no WRITE_SETTINGS needed).",
                potentialChanges = "Navigates to Android System Display Settings.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { handleLaunchOutcome(deviceLauncher.launchDisplaySettings()) }
            )
        )
    }

    fun requestOpenAndroidSettings() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open Device Settings",
                whatToDo = "Open Android System Settings.",
                whyToDo = "You requested to inspect or open device applications and system controls.",
                requiredPermissions = "Standard Android ACTION_SETTINGS Intent.",
                potentialChanges = "Opens Android System Settings.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { handleLaunchOutcome(deviceLauncher.launchAndroidSettings()) }
            )
        )
    }

    fun requestOpenGalleryPicker(onLaunchPicker: () -> Unit) {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open Android Photo Picker",
                whatToDo = "Open the zero-permission Android system Photo Picker for Gallery preview.",
                whyToDo = "You tapped Gallery in the HUD dock.",
                requiredPermissions = "Zero storage permissions required (Android Photo Picker).",
                potentialChanges = "Opens system media chooser; only photos you tap are temporarily viewable.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = onLaunchPicker
            )
        )
    }

    fun requestResetSettings() {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Reset NANDO Preferences",
                whatToDo = "Reset brain selection, language, personality, voice, and visual toggles to defaults.",
                whyToDo = "You requested to restore default settings.",
                requiredPermissions = "Local Jetpack DataStore preference write.",
                potentialChanges = "Clears saved preferences in local DataStore.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = {
                    viewModelScope.launch {
                        settingsRepository.resetToDefaults()
                        _statusBanner.value = "Settings restored to defaults."
                    }
                }
            )
        )
    }

    fun approvePendingAction() {
        approvalCoordinator.approveCurrent()
    }

    fun denyPendingAction() {
        approvalCoordinator.denyCurrent()
        _statusBanner.value = "Action cancelled. NANDO took no action."
    }

    // --- Settings Mutations ---

    fun selectActiveBrain(provider: AiProviderId) {
        viewModelScope.launch {
            settingsRepository.setActiveBrain(provider)
            _statusBanner.value = when {
                provider == AiProviderId.GEMINI ->
                    "Active Brain: Gemini (${multiBrainManager.selectedModelFor(provider)})."
                provider == AiProviderId.MULTI_BRAIN ->
                    "Active Brain: Multi-Brain Orchestrator (Propose → Review → Verify)."
                multiBrainManager.isProviderReady(provider) ->
                    "Active Brain: ${provider.brainLabel} (${multiBrainManager.selectedModelFor(provider)})."
                else ->
                    "Selected ${provider.brainLabel}. Configure API key & test connection to connect."
            }
        }
    }

    fun testBrainConnection(provider: AiProviderId) {
        viewModelScope.launch {
            val status = multiBrainManager.testConnectionAndDiscover(provider)
            _statusBanner.value = when (status) {
                is ProviderConnectionStatus.Connected ->
                    "${provider.brainLabel} connected (${status.latencyMs}ms) • ${status.activeModel}"
                is ProviderConnectionStatus.NotConfigured ->
                    "${provider.brainLabel}: ${status.reason}"
                is ProviderConnectionStatus.Error ->
                    "${provider.brainLabel} error: ${status.message}"
                is ProviderConnectionStatus.Connecting -> "Testing ${provider.brainLabel}..."
            }
        }
    }

    fun configureProviderKey(provider: AiProviderId, key: String) {
        multiBrainManager.saveApiKey(provider, key)
        if (key.isNotBlank()) {
            testBrainConnection(provider)
        } else {
            _statusBanner.value = "Cleared API key for ${provider.brainLabel}."
        }
    }

    fun selectProviderModel(provider: AiProviderId, modelId: String) {
        multiBrainManager.selectModel(provider, modelId)
        _statusBanner.value = "${provider.brainLabel} model set to $modelId"
    }

    fun hasProviderApiKey(provider: AiProviderId): Boolean = multiBrainManager.hasApiKey(provider)

    // --- Phase 2: Text Chat Studio Actions ---

    fun updateChatSearch(query: String) = chatController.updateSearchQuery(query)
    fun createNewChat() = chatController.createNewConversation(settings.value.activeBrain)
    fun selectChat(conversationId: String) = chatController.selectConversation(conversationId)
    fun renameChat(conversationId: String, title: String) = chatController.renameConversation(conversationId, title)
    fun deleteChat(conversationId: String) = chatController.requestDeleteConversation(conversationId)
    fun setChatModel(conversationId: String, provider: AiProviderId, modelId: String) =
        chatController.setConversationModel(conversationId, provider, modelId)
    fun toggleChatVoiceContext(conversationId: String) = chatController.toggleShareVoiceContext(conversationId)
    fun attachFileToChat(uri: Uri, forceImage: Boolean) = chatController.attachUri(uri, forceImage)
    fun removeChatAttachment(attachmentId: String) = chatController.removePendingAttachment(attachmentId)
    fun stopChatGeneration() = chatController.stopGenerating()
    fun exportActiveChatMarkdown(): String? = chatController.exportActiveMarkdown()
    fun sendChatMessage(text: String) {
        val s = settings.value
        val activeFeatureId = chatState.value.activeConversation?.activeFeatureId
        val activeFeature = customFeatureState.value.enabledFeatures.firstOrNull { it.id == activeFeatureId }
        chatController.sendMessage(
            rawText = text,
            language = s.language,
            personality = s.personality,
            voiceContext = _conversation.value,
            activeFeature = activeFeature
        )
    }

    // --- Phase 2 Custom Feature Forge ---
    fun setChatCustomFeature(conversationId: String, feature: NandoCustomFeature?) =
        chatController.setConversationFeature(conversationId, feature)
    fun openFeatureInChat(feature: NandoCustomFeature) =
        chatController.openOrCreateFeatureConversation(feature)
    fun activateFeatureInVoice(feature: NandoCustomFeature?) {
        customFeatureController.setActiveVoiceFeature(feature?.id)
        geminiVoiceBrain.setActiveFeatureInstruction(
            feature?.let { "${it.name}: ${it.systemPrompt}" }
        )
    }
    fun designCustomFeatureWithAi(idea: String) =
        customFeatureController.designFeatureWithAi(idea, settings.value.activeBrain)
    fun clearAiFeatureDraft() = customFeatureController.clearAiDraft()
    fun requestSaveCustomFeature(existingId: String?, draft: CustomFeatureDraft) =
        customFeatureController.requestSaveFeature(existingId, draft)
    fun requestToggleCustomFeature(feature: NandoCustomFeature, enabled: Boolean) =
        customFeatureController.requestToggleFeature(feature, enabled)
    fun requestPinCustomFeatureToHud(feature: NandoCustomFeature) =
        customFeatureController.requestTogglePinHud(feature)
    fun requestDeleteCustomFeature(feature: NandoCustomFeature) =
        customFeatureController.requestDeleteFeature(feature)
    fun exportCustomFeaturesJson(): String = customFeatureController.exportAllJson()
    fun importCustomFeaturesFromUri(uri: Uri) {
        viewModelScope.launch {
            val meta = ChatAttachmentLoader.inspectUri(getApplication(), uri, forceImage = false)
            val jsonText = meta?.textExtract
            if (jsonText.isNullOrBlank()) {
                postNotice("Could not read JSON from selected file.")
            } else {
                customFeatureController.requestImportFeatureJson(jsonText)
            }
        }
    }

    // --- Phase 4: 5-Tier Memory Center ---
    fun selectMemoryCategory(category: MemoryCategory?) = memoryController.selectCategory(category)
    fun updateMemorySearch(query: String) = memoryController.updateSearchQuery(query)
    fun clearSuggestedMemoryDraft() = memoryController.clearSuggestedDraft()
    fun requestSaveNewMemory(category: MemoryCategory, title: String, summary: String) =
        memoryController.requestSaveNewMemory(category, title, summary, settings.value.memoryPaused)
    fun requestUpdateMemory(existing: MemoryRecord, category: MemoryCategory, title: String, summary: String) =
        memoryController.requestUpdateMemory(existing, category, title, summary)
    fun requestDeleteMemory(record: MemoryRecord) = memoryController.requestDeleteMemory(record)
    fun suggestMemoryFromVoiceContext() =
        memoryController.suggestMemoryFromVoiceTurns(settings.value.activeBrain, _conversation.value)
    suspend fun exportMemoriesJson(): String = memoryController.exportJson()

    // --- Phase 5: Coding Studio ---
    fun selectCodingFile(fileId: String) = codingController.selectFile(fileId)
    fun updateCodingPrompt(text: String) = codingController.updatePromptInput(text)
    fun updateCodingFileContent(content: String) = codingController.updateActiveFileContent(content)
    fun changeCodingLanguage(language: CodingLanguage) = codingController.changeActiveLanguage(language)
    fun createCodingFile(language: CodingLanguage) = codingController.createNewFile(language)
    fun closeActiveCodingFile() = codingController.closeActiveFile()
    fun importCodingFile(uri: Uri) = codingController.importFileFromUri(uri)
    fun writeCodingFileToUri(uri: Uri, content: String) = codingController.writeContentToUri(uri, content)
    fun requestExportCodingFile(onLaunch: (String, String) -> Unit) = codingController.requestExportActiveFile(onLaunch)
    fun runCodingAction(action: CodingActionType) = codingController.runAction(action, settings.value.activeBrain)
    fun requestApplyCodingOutputToEditor() = codingController.requestApplyGeneratedCodeToEditor()

    // --- Phase 6: Ethical Hacking & Security Lab ---
    fun selectSecurityMode(mode: SecurityAuditMode) = securityController.selectMode(mode)
    fun updateSecurityTarget(label: String) = securityController.updateTargetLabel(label)
    fun setSecurityOwnershipConfirmed(confirmed: Boolean) = securityController.setOwnershipConfirmed(confirmed)
    fun updateSecurityArtifact(input: String) = securityController.updateArtifactInput(input)
    fun importSecurityArtifact(uri: Uri) = securityController.importArtifactFromUri(uri)
    fun requestRunSecurityAudit() = securityController.requestRunDefensiveAudit(settings.value.activeBrain)

    // --- Phase 7: Device Control & Comms Drafts + File Manager ---
    fun requestWebSearch(query: String) {
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Search Web in Browser",
                whatToDo = "Open default browser to search Google for \"${query.trim().ifEmpty { "Google" }}\".",
                whyToDo = "You tapped Web Search in Device Control.",
                requiredPermissions = "Standard Android ACTION_VIEW Intent.",
                potentialChanges = "Opens browser outside NANDO AI.",
                riskLevel = ActionRiskLevel.LOW,
                onApproved = { handleLaunchOutcome(deviceLauncher.searchWeb(query)) }
            )
        )
    }

    fun requestDraftWhatsApp(phone: String, message: String) {
        if (message.isBlank()) {
            postNotice("Enter a message draft first.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open WhatsApp Draft",
                whatToDo = "Open WhatsApp composer pre-filled with your message draft.",
                whyToDo = "You tapped Prepare WhatsApp Draft. You must tap Send inside WhatsApp yourself.",
                requiredPermissions = "Standard Android Intent (never auto-sends).",
                potentialChanges = "Switches foreground to WhatsApp with unsent draft.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { handleLaunchOutcome(deviceLauncher.draftWhatsAppMessage(phone, message)) }
            )
        )
    }

    fun requestDraftEmail(recipient: String, subject: String, body: String) {
        if (body.isBlank() && subject.isBlank()) {
            postNotice("Enter an email subject or body first.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open Email Draft",
                whatToDo = "Open your email app composer pre-filled for ${recipient.ifBlank { "selected contact" }}.",
                whyToDo = "You tapped Prepare Email Draft. You must tap Send inside your email app.",
                requiredPermissions = "Standard Android ACTION_SENDTO mailto Intent.",
                potentialChanges = "Opens email app with unsent draft.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { handleLaunchOutcome(deviceLauncher.draftEmail(recipient, subject, body)) }
            )
        )
    }

    fun requestDraftSms(phone: String, body: String) {
        if (body.isBlank()) {
            postNotice("Enter an SMS draft message first.")
            return
        }
        approvalCoordinator.requestApproval(
            ApprovalRequest(
                title = "Open SMS Draft",
                whatToDo = "Open Messages composer pre-filled for ${phone.ifBlank { "recipient" }}.",
                whyToDo = "You tapped Prepare SMS Draft (never sends automatically).",
                requiredPermissions = "Standard Android ACTION_SENDTO smsto Intent (no SEND_SMS permission).",
                potentialChanges = "Opens Messages app with unsent SMS draft.",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { handleLaunchOutcome(deviceLauncher.draftSms(phone, body)) }
            )
        )
    }

    fun selectFileManagerDocument(docId: String) = fileManagerController.selectDocument(docId)
    fun toggleFileZipSelection(docId: String) = fileManagerController.toggleZipSelection(docId)
    fun importFileManagerDocument(uri: Uri) = fileManagerController.importSafDocument(uri)
    fun requestCreateFileManagerNote(name: String, content: String) = fileManagerController.requestCreateNote(name, content)
    fun requestDeleteFileManagerDocument(doc: WorkspaceDocument) = fileManagerController.requestDeleteDocument(doc)
    fun requestSummarizeFileManagerDocument(doc: WorkspaceDocument) =
        fileManagerController.requestSummarizeDocument(doc, settings.value.activeBrain)
    fun requestExportFileManagerDocument(onLaunch: (String, String) -> Unit) =
        fileManagerController.requestExportActiveDocument(onLaunch)
    fun requestPackageZipArchive(onLaunch: (String, ByteArray) -> Unit) =
        fileManagerController.requestPackageZip(onLaunch)
    fun writeFileManagerBytes(uri: Uri, bytes: ByteArray, successMsg: String) =
        fileManagerController.writeBytesToUri(uri, bytes, successMsg)

    // --- Phase 8: Plugin & Multi-Agent Center ---
    fun updatePluginTaskPrompt(text: String) = pluginController.updateTaskPrompt(text)
    fun previewRoutedAgent() = pluginController.routeTaskPreview()
    fun requestRunRoutedAgent() = pluginController.requestRunRoutedAgent(settings.value.activeBrain)
    fun requestTogglePlugin(item: PluginUiItem, enable: Boolean) = pluginController.requestTogglePlugin(item, enable)

    fun selectLanguage(language: AssistantLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(language) }
    }

    fun selectPersonality(personality: AssistantPersonality) {
        viewModelScope.launch { settingsRepository.setPersonality(personality) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAnimationsEnabled(enabled) }
    }

    fun setMemoryPaused(paused: Boolean) {
        viewModelScope.launch { settingsRepository.setMemoryPaused(paused) }
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCloudSyncEnabled(enabled) }
    }

    fun setVoiceSpeed(speed: Float) {
        viewModelScope.launch { settingsRepository.setVoiceSpeed(speed) }
    }

    fun setVoicePitch(pitch: Float) {
        viewModelScope.launch { settingsRepository.setVoicePitch(pitch) }
    }

    fun setVoiceMuted(muted: Boolean) {
        viewModelScope.launch { settingsRepository.setVoiceMuted(muted) }
    }

    fun setVoiceInputMode(mode: VoiceInputMode) {
        viewModelScope.launch { settingsRepository.setVoiceInputMode(mode) }
    }

    fun setHandsFreeLoop(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHandsFreeLoop(enabled) }
    }

    private fun handleLaunchOutcome(outcome: DeviceLaunchOutcome) {
        _statusBanner.value = when (outcome) {
            is DeviceLaunchOutcome.Launched -> outcome.message
            is DeviceLaunchOutcome.Unavailable -> outcome.reason
        }
    }

    private fun readNow(): ClockSnapshot {
        val now = Date()
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
        return ClockSnapshot(
            timeText = timeFmt.format(now),
            dateText = dateFmt.format(now).uppercase(Locale.getDefault())
        )
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
