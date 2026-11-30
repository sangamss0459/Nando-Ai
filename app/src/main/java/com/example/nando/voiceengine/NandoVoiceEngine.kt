package com.example.nando.voiceengine

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.nando.settings.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "NandoVoiceEngine"

enum class VoiceEnginePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

enum class VoiceInputMode(val id: String, val displayName: String) {
    DIRECT_AUDIO("direct_audio", "Direct Gemini Mic (Recommended)"),
    SYSTEM_STT("system_stt", "Android SpeechRecognizer");

    companion object {
        fun fromId(id: String): VoiceInputMode =
            entries.firstOrNull { it.id == id } ?: DIRECT_AUDIO
    }
}

data class VoiceProfileInfo(
    val name: String,
    val displayLabel: String,
    val languageTag: String,
    val isFemaleLikely: Boolean
)

object VoiceProfileScorer {
    private val clearFemaleIds = listOf(
        "female", "x-sfg", "x-iob", "x-iod", "x-iog",
        "x-tpf", "x-sfb", "x-ena", "x-enc", "x-hia", "x-hic",
        "x-fis", "x-gba", "x-gbc"
    )
    private val maleOrHeavyIds = listOf(
        "male", "_m_", "-m-", "x-end", "x-ene", "x-iom", "x-iol",
        "x-tpd", "x-hid", "x-hie", "x-gbb", "x-gbd"
    )

    fun isFemaleVoiceName(voiceName: String): Boolean {
        val lower = voiceName.lowercase()
        if (maleOrHeavyIds.any { lower.contains(it) }) return false
        return clearFemaleIds.any { lower.contains(it) }
    }

    fun scoreVoice(
        voiceName: String,
        language: String,
        country: String,
        targetLangPrefix: String,
        quality: Int
    ): Int {
        val lower = voiceName.lowercase()
        var score = 0
        if (clearFemaleIds.any { lower.contains(it) }) score += 20
        if (maleOrHeavyIds.any { lower.contains(it) }) score -= 40
        if (language.equals(targetLangPrefix, ignoreCase = true)) score += 10
        if (country.equals("IN", ignoreCase = true)) score += 5
        if (quality >= android.speech.tts.Voice.QUALITY_VERY_HIGH) score += 8
        else if (quality >= android.speech.tts.Voice.QUALITY_HIGH) score += 5
        else if (quality <= android.speech.tts.Voice.QUALITY_LOW) score -= 10
        return score
    }
}

data class VoiceEngineState(
    val phase: VoiceEnginePhase = VoiceEnginePhase.IDLE,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val isSpeechRecognizerAvailable: Boolean = true,
    val isTtsReady: Boolean = false,
    val isHindiTtsSupported: Boolean = false,
    val selectedVoiceLabel: String = "Initializing...",
    val selectedVoiceName: String = "",
    val availableVoices: List<VoiceProfileInfo> = emptyList(),
    val activeInputMode: VoiceInputMode = VoiceInputMode.DIRECT_AUDIO,
    val lastError: String? = null
)

class NandoVoiceEngine(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onFinalAudioWav: (ByteArray) -> Unit,
    private val onAllSpeechFinished: () -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wavRecorder = WavRecorder()
    private val pendingUtterances = ConcurrentHashMap.newKeySet<String>()
    private val utteranceTextMap = ConcurrentHashMap<String, String>()
    private val pendingPreInitSpeech = mutableListOf<Pair<String, Boolean>>()

    private val _state = MutableStateFlow(
        VoiceEngineState(
            isSpeechRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var currentSpeechRate: Float = 1.06f
    private var currentPitch: Float = 1.12f
    private var currentLanguage: AssistantLanguage = AssistantLanguage.HINGLISH
    private var currentInputMode: VoiceInputMode = VoiceInputMode.DIRECT_AUDIO
    private var preferredVoiceName: String = ""
    private var isMuted: Boolean = false
    private var hasRetriedFallbackVoice = false
    private var ttsInitFailed = false
    private var cachedLocalEnglishVoice: android.speech.tts.Voice? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                mainHandler.post {
                    if (status == TextToSpeech.SUCCESS) {
                        ttsInitFailed = false
                        textToSpeech?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        applyVoiceConfig(currentLanguage, currentSpeechRate, currentPitch)
                        textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post {
                                    _state.value = _state.value.copy(phase = VoiceEnginePhase.SPEAKING)
                                }
                            }

                            override fun onDone(utteranceId: String?) {
                                if (utteranceId != null) {
                                    utteranceTextMap.remove(utteranceId)
                                }
                                handleUtteranceFinished(utteranceId)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                handleUtteranceError(utteranceId, -1)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                handleUtteranceError(utteranceId, errorCode)
                            }
                        })

                        // Flush any speech requested before TTS finished initializing
                        val queued = pendingPreInitSpeech.toList()
                        pendingPreInitSpeech.clear()
                        queued.forEach { (text, queueAdd) ->
                            speak(text, queueAdd)
                        }
                    } else {
                        Log.e(TAG, "TextToSpeech init failed with status=$status")
                        ttsInitFailed = true
                        pendingPreInitSpeech.clear()
                        _state.value = _state.value.copy(
                            isTtsReady = false,
                            selectedVoiceLabel = "TTS Unavailable on Device",
                            lastError = "Device Text-to-Speech engine failed to initialize (status=$status)."
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech", e)
            ttsInitFailed = true
            pendingPreInitSpeech.clear()
        }
    }

    private fun handleUtteranceError(utteranceId: String?, errorCode: Int) {
        Log.e(TAG, "TTS utterance error=$errorCode id=$utteranceId")
        val failedText = utteranceId?.let { utteranceTextMap.remove(it) }
        if (utteranceId != null) {
            pendingUtterances.remove(utteranceId)
        }
        mainHandler.post {
            if (!hasRetriedFallbackVoice && !failedText.isNullOrBlank()) {
                hasRetriedFallbackVoice = true
                val tts = textToSpeech
                if (tts != null) {
                    tts.setLanguage(Locale.US)
                    cachedLocalEnglishVoice?.let { tts.voice = it }
                    speakInternal(tts, failedText, queueAdd = false)
                    return@post
                }
            }
            if (pendingUtterances.isEmpty() && _state.value.phase == VoiceEnginePhase.SPEAKING) {
                _state.value = _state.value.copy(
                    phase = VoiceEnginePhase.IDLE,
                    lastError = "TTS audio playback error ($errorCode). Check device media volume."
                )
                onAllSpeechFinished()
            }
        }
    }

    private fun handleUtteranceFinished(utteranceId: String?) {
        if (utteranceId != null) {
            pendingUtterances.remove(utteranceId)
        }
        mainHandler.post {
            if (pendingUtterances.isEmpty() && _state.value.phase == VoiceEnginePhase.SPEAKING) {
                _state.value = _state.value.copy(phase = VoiceEnginePhase.IDLE)
                onAllSpeechFinished()
            }
        }
    }

    fun updateVoicePreferences(
        language: AssistantLanguage,
        speechRate: Float,
        pitch: Float,
        muted: Boolean,
        inputMode: VoiceInputMode,
        preferredVoice: String = preferredVoiceName
    ) {
        currentLanguage = language
        currentSpeechRate = speechRate.coerceIn(0.6f, 1.6f)
        currentPitch = pitch.coerceIn(0.7f, 1.4f)
        currentInputMode = inputMode
        preferredVoiceName = preferredVoice
        isMuted = muted
        _state.value = _state.value.copy(activeInputMode = inputMode)
        if (muted) {
            stopSpeaking()
        }
        if (_state.value.isTtsReady) {
            applyVoiceConfig(currentLanguage, currentSpeechRate, currentPitch)
        }
    }

    private fun applyVoiceConfig(
        language: AssistantLanguage,
        rate: Float,
        pitch: Float
    ) {
        val tts = textToSpeech ?: return
        val hindiLocale = Locale.Builder().setLanguage("hi").setRegion("IN").build()
        val hindiAvail = tts.isLanguageAvailable(hindiLocale)
        val hindiReady = hindiAvail >= TextToSpeech.LANG_AVAILABLE

        val desiredLocale = when (language) {
            AssistantLanguage.ENGLISH -> Locale.Builder().setLanguage("en").setRegion("IN").build()
            AssistantLanguage.HINDI -> if (hindiReady) hindiLocale else Locale.US
            AssistantLanguage.HINGLISH -> if (hindiReady) hindiLocale else Locale.Builder().setLanguage("en").setRegion("IN").build()
        }
        val langResult = tts.setLanguage(desiredLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }

        val voices = try {
            tts.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        val targetLangPrefix = if ((language == AssistantLanguage.HINDI || language == AssistantLanguage.HINGLISH) && hindiReady) {
            "hi"
        } else {
            "en"
        }

        // Filter out voices that are NOT installed locally or require network to avoid latency/silent failure
        val installedLocalVoices = voices.filter { v ->
            val notInstalled = v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
            !notInstalled && !v.isNetworkConnectionRequired
        }

        val profileList = installedLocalVoices
            .filter { it.locale.language in setOf("en", "hi") }
            .sortedByDescending { v ->
                VoiceProfileScorer.scoreVoice(
                    voiceName = v.name,
                    language = v.locale.language,
                    country = v.locale.country,
                    targetLangPrefix = targetLangPrefix,
                    quality = v.quality
                )
            }
            .take(12)
            .map { v ->
                val femaleLikely = VoiceProfileScorer.isFemaleVoiceName(v.name)
                val langLabel = v.locale.toLanguageTag()
                val friendlyName = v.name.substringAfterLast("#").take(22)
                VoiceProfileInfo(
                    name = v.name,
                    displayLabel = "${v.locale.displayLanguage} • $friendlyName",
                    languageTag = langLabel,
                    isFemaleLikely = femaleLikely
                )
            }

        cachedLocalEnglishVoice = installedLocalVoices
            .filter { it.locale.language == "en" }
            .sortedByDescending { v ->
                VoiceProfileScorer.scoreVoice(
                    voiceName = v.name,
                    language = v.locale.language,
                    country = v.locale.country,
                    targetLangPrefix = "en",
                    quality = v.quality
                )
            }
            .firstOrNull()

        val userPickedVoice = preferredVoiceName.takeIf { it.isNotBlank() }?.let { picked ->
            installedLocalVoices.firstOrNull { it.name == picked }
        }

        val chosenVoice = userPickedVoice
            ?: installedLocalVoices
                .filter { it.locale.language == targetLangPrefix }
                .sortedByDescending { v ->
                    VoiceProfileScorer.scoreVoice(
                        voiceName = v.name,
                        language = v.locale.language,
                        country = v.locale.country,
                        targetLangPrefix = targetLangPrefix,
                        quality = v.quality
                    )
                }
                .firstOrNull()
            ?: cachedLocalEnglishVoice
            ?: installedLocalVoices.firstOrNull()

        if (chosenVoice != null) {
            tts.voice = chosenVoice
        }

        tts.setSpeechRate(rate)
        tts.setPitch(pitch)

        _state.value = _state.value.copy(
            isTtsReady = true,
            isHindiTtsSupported = hindiReady,
            selectedVoiceName = chosenVoice?.name.orEmpty(),
            availableVoices = profileList,
            selectedVoiceLabel = chosenVoice?.let {
                "${it.locale.displayLanguage} (${it.name.take(18)})"
            } ?: "${desiredLocale.displayLanguage} Default Installed Voice"
        )
    }

    fun startListening(language: AssistantLanguage) {
        currentLanguage = language
        mainHandler.post {
            stopSpeaking()
            if (currentInputMode == VoiceInputMode.DIRECT_AUDIO) {
                startDirectWavRecording()
            } else {
                startSystemSpeechRecognizer(language)
            }
        }
    }

    private fun startDirectWavRecording() {
        _state.value = _state.value.copy(
            phase = VoiceEnginePhase.LISTENING,
            partialTranscript = "Listening... speak now (tap Send Voice or pause)",
            rmsLevel = 0f,
            lastError = null
        )

        wavRecorder.start(
            onRmsLevel = { rms ->
                _state.value = _state.value.copy(rmsLevel = rms)
            },
            onAutoSilenceStop = {
                mainHandler.post {
                    finishDirectWavRecording()
                }
            },
            onError = { msg ->
                mainHandler.post {
                    _state.value = _state.value.copy(
                        phase = VoiceEnginePhase.IDLE,
                        rmsLevel = 0f,
                        partialTranscript = "",
                        lastError = msg
                    )
                }
            }
        )
    }

    fun finishDirectWavRecording() {
        mainHandler.post {
            if (_state.value.phase != VoiceEnginePhase.LISTENING) return@post
            if (currentInputMode != VoiceInputMode.DIRECT_AUDIO) {
                stopListening()
                return@post
            }

            val recorded = wavRecorder.stopAndBuildWav()
            _state.value = _state.value.copy(rmsLevel = 0f, partialTranscript = "")

            if (recorded == null || recorded.durationMs < 250L) {
                _state.value = _state.value.copy(
                    phase = VoiceEnginePhase.IDLE,
                    lastError = "Recording too short. Speak for at least 1 second."
                )
                return@post
            }
            if (recorded.peakRms < 0.0008f) {
                _state.value = _state.value.copy(
                    phase = VoiceEnginePhase.IDLE,
                    lastError = "No microphone audio signal received. If you are on a browser emulator without mic passthrough, tap a quick prompt or type below — Nando will answer & speak!"
                )
                return@post
            }

            onFinalAudioWav(recorded.wavBytes)
        }
    }

    private fun startSystemSpeechRecognizer(language: AssistantLanguage) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            currentInputMode = VoiceInputMode.DIRECT_AUDIO
            _state.value = _state.value.copy(
                isSpeechRecognizerAvailable = false,
                activeInputMode = VoiceInputMode.DIRECT_AUDIO
            )
            startDirectWavRecording()
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        phase = VoiceEnginePhase.LISTENING,
                        partialTranscript = "",
                        lastError = null
                    )
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _state.value = _state.value.copy(rmsLevel = normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(rmsLevel = 0f)
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service network unavailable. Try Direct Gemini Mic mode."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Speak clearly or use Direct Gemini Mic mode."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy; please retry."
                        else -> "Speech recognizer error ($error). Switch to Direct Gemini Mic mode in Settings."
                    }
                    _state.value = _state.value.copy(
                        phase = VoiceEnginePhase.IDLE,
                        rmsLevel = 0f,
                        lastError = message
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull()?.trim().orEmpty()
                    _state.value = _state.value.copy(
                        rmsLevel = 0f,
                        partialTranscript = spokenText
                    )
                    if (spokenText.isNotEmpty()) {
                        onFinalTranscript(spokenText)
                    } else {
                        _state.value = _state.value.copy(
                            phase = VoiceEnginePhase.IDLE,
                            lastError = "Didn't catch any words. Try again."
                        )
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val langTag = when (language) {
                AssistantLanguage.ENGLISH -> "en-IN"
                AssistantLanguage.HINDI -> "hi-IN"
                AssistantLanguage.HINGLISH -> "en-IN"
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            _state.value = _state.value.copy(
                phase = VoiceEnginePhase.LISTENING,
                partialTranscript = "",
                lastError = null
            )
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer, falling back to Direct Mic", e)
            startDirectWavRecording()
        }
    }

    fun stopListening() {
        mainHandler.post {
            wavRecorder.cancel()
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            if (_state.value.phase == VoiceEnginePhase.LISTENING) {
                _state.value = _state.value.copy(
                    phase = VoiceEnginePhase.IDLE,
                    rmsLevel = 0f,
                    partialTranscript = ""
                )
            }
        }
    }

    fun setThinking() {
        _state.value = _state.value.copy(
            phase = VoiceEnginePhase.THINKING,
            rmsLevel = 0f,
            lastError = null
        )
    }

    fun setIdle(error: String? = null) {
        _state.value = _state.value.copy(
            phase = VoiceEnginePhase.IDLE,
            rmsLevel = 0f,
            lastError = error
        )
    }

    fun speak(text: String, queueAdd: Boolean = false): Boolean {
        if (isMuted || ttsInitFailed) return false
        val clean = sanitizeForSpeech(text)
        if (clean.isBlank()) return false

        mainHandler.post {
            val tts = textToSpeech
            if (tts == null || !_state.value.isTtsReady) {
                if (!ttsInitFailed) {
                    pendingPreInitSpeech.add(clean to queueAdd)
                }
                return@post
            }
            hasRetriedFallbackVoice = false
            speakInternal(tts, clean, queueAdd)
        }
        return true
    }

    private fun speakInternal(tts: TextToSpeech, cleanText: String, queueAdd: Boolean) {
        if (!queueAdd) {
            pendingUtterances.clear()
            utteranceTextMap.clear()
        }
        val utteranceId = UUID.randomUUID().toString()
        pendingUtterances.add(utteranceId)
        utteranceTextMap[utteranceId] = cleanText

        val mode = if (queueAdd) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
        _state.value = _state.value.copy(phase = VoiceEnginePhase.SPEAKING)

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        val result = tts.speak(cleanText, mode, params, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            Log.w(TAG, "tts.speak failed ($result), retrying with Locale.US installed voice")
            tts.setLanguage(Locale.US)
            cachedLocalEnglishVoice?.let { tts.voice = it }
            val retry = tts.speak(cleanText, mode, params, utteranceId)
            if (retry != TextToSpeech.SUCCESS) {
                pendingUtterances.remove(utteranceId)
                utteranceTextMap.remove(utteranceId)
                _state.value = _state.value.copy(
                    phase = VoiceEnginePhase.IDLE,
                    lastError = "Device Text-to-Speech failed to play audio."
                )
            }
        }
    }

    fun stopSpeaking() {
        pendingUtterances.clear()
        utteranceTextMap.clear()
        pendingPreInitSpeech.clear()
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
        }
        if (_state.value.phase == VoiceEnginePhase.SPEAKING) {
            _state.value = _state.value.copy(phase = VoiceEnginePhase.IDLE)
        }
    }

    fun stopAll() {
        stopListening()
        stopSpeaking()
        _state.value = _state.value.copy(
            phase = VoiceEnginePhase.IDLE,
            rmsLevel = 0f,
            partialTranscript = ""
        )
    }

    fun release() {
        wavRecorder.cancel()
        pendingUtterances.clear()
        utteranceTextMap.clear()
        pendingPreInitSpeech.clear()
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {
            }
            try {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
                textToSpeech = null
            } catch (_: Exception) {
            }
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("https?://\\S+"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace("#", "")
            .replace("~", "")
            .replace("|", ", ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
