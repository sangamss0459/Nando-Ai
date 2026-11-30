package com.example.nando.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.nando.aiengine.AiProviderId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nandoSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nando_settings"
)

enum class AssistantLanguage(val id: String, val displayName: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "Hindi"),
    HINGLISH("hinglish", "Hinglish");

    companion object {
        fun fromId(id: String): AssistantLanguage =
            entries.firstOrNull { it.id == id } ?: ENGLISH
    }
}

enum class AssistantPersonality(val id: String, val displayName: String, val summary: String) {
    CALM_PROFESSIONAL(
        "calm_professional",
        "Calm & Intelligent",
        "Warm, composed, precise responses with clear approval explanations."
    ),
    EXPRESSIVE_FRIENDLY(
        "expressive_friendly",
        "Friendly & Expressive",
        "Conversational and encouraging while staying transparent and respectful."
    ),
    CONCISE_TACTICAL(
        "concise_tactical",
        "Concise HUD Mode",
        "Short, high-clarity technical briefings optimized for rapid HUD scanning."
    );

    companion object {
        fun fromId(id: String): AssistantPersonality =
            entries.firstOrNull { it.id == id } ?: CALM_PROFESSIONAL
    }
}

enum class VoicePreset(val id: String, val label: String, val speed: Float, val pitch: Float) {
    NATURAL_WARM("natural", "Warm Natural", 1.06f, 1.12f),
    CRISP_JARVIS("jarvis", "Crisp JARVIS", 1.12f, 1.08f),
    FAST_PRO("fast", "Fast Brief", 1.26f, 1.10f),
    GENTLE_SLOW("gentle", "Gentle Clear", 0.94f, 1.15f)
}

data class NandoSettingsState(
    val activeBrain: AiProviderId = AiProviderId.GEMINI,
    val language: AssistantLanguage = AssistantLanguage.HINGLISH,
    val personality: AssistantPersonality = AssistantPersonality.CALM_PROFESSIONAL,
    val animationsEnabled: Boolean = true,
    val memoryPaused: Boolean = false,
    val cloudSyncEnabled: Boolean = false,
    val voiceSpeed: Float = 1.06f,
    val voicePitch: Float = 1.12f,
    val voiceMuted: Boolean = false,
    val voiceInputMode: com.example.nando.voiceengine.VoiceInputMode = com.example.nando.voiceengine.VoiceInputMode.DIRECT_AUDIO,
    val handsFreeLoop: Boolean = false,
    val preferredVoiceName: String = "",
    val strictApprovalAlwaysEnforced: Boolean = true
)

class NandoSettingsRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_BRAIN = stringPreferencesKey("active_brain")
        val LANGUAGE = stringPreferencesKey("assistant_language")
        val PERSONALITY = stringPreferencesKey("assistant_personality")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val MEMORY_PAUSED = booleanPreferencesKey("memory_paused")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val VOICE_SPEED = androidx.datastore.preferences.core.floatPreferencesKey("voice_speed")
        val VOICE_PITCH = androidx.datastore.preferences.core.floatPreferencesKey("voice_pitch")
        val VOICE_MUTED = booleanPreferencesKey("voice_muted")
        val VOICE_INPUT_MODE = stringPreferencesKey("voice_input_mode")
        val HANDS_FREE_LOOP = booleanPreferencesKey("hands_free_loop")
        val PREFERRED_VOICE_NAME = stringPreferencesKey("preferred_voice_name")
    }

    val settingsFlow: Flow<NandoSettingsState> = context.nandoSettingsDataStore.data.map { prefs ->
        NandoSettingsState(
            activeBrain = AiProviderId.fromId(prefs[Keys.ACTIVE_BRAIN] ?: AiProviderId.GEMINI.id),
            language = AssistantLanguage.fromId(prefs[Keys.LANGUAGE] ?: AssistantLanguage.HINGLISH.id),
            personality = AssistantPersonality.fromId(
                prefs[Keys.PERSONALITY] ?: AssistantPersonality.CALM_PROFESSIONAL.id
            ),
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            memoryPaused = prefs[Keys.MEMORY_PAUSED] ?: false,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: false,
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.06f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.12f,
            voiceMuted = prefs[Keys.VOICE_MUTED] ?: false,
            voiceInputMode = com.example.nando.voiceengine.VoiceInputMode.fromId(
                prefs[Keys.VOICE_INPUT_MODE] ?: com.example.nando.voiceengine.VoiceInputMode.DIRECT_AUDIO.id
            ),
            handsFreeLoop = prefs[Keys.HANDS_FREE_LOOP] ?: false,
            preferredVoiceName = prefs[Keys.PREFERRED_VOICE_NAME] ?: "",
            strictApprovalAlwaysEnforced = true
        )
    }

    suspend fun setActiveBrain(provider: AiProviderId) {
        context.nandoSettingsDataStore.edit { it[Keys.ACTIVE_BRAIN] = provider.id }
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.nandoSettingsDataStore.edit { it[Keys.LANGUAGE] = language.id }
    }

    suspend fun setPersonality(personality: AssistantPersonality) {
        context.nandoSettingsDataStore.edit { it[Keys.PERSONALITY] = personality.id }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.nandoSettingsDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setMemoryPaused(paused: Boolean) {
        context.nandoSettingsDataStore.edit { it[Keys.MEMORY_PAUSED] = paused }
    }

    suspend fun setCloudSyncEnabled(enabled: Boolean) {
        context.nandoSettingsDataStore.edit { it[Keys.CLOUD_SYNC_ENABLED] = enabled }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.nandoSettingsDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setVoicePitch(pitch: Float) {
        context.nandoSettingsDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setVoiceMuted(muted: Boolean) {
        context.nandoSettingsDataStore.edit { it[Keys.VOICE_MUTED] = muted }
    }

    suspend fun setVoiceInputMode(mode: com.example.nando.voiceengine.VoiceInputMode) {
        context.nandoSettingsDataStore.edit { it[Keys.VOICE_INPUT_MODE] = mode.id }
    }

    suspend fun setHandsFreeLoop(enabled: Boolean) {
        context.nandoSettingsDataStore.edit { it[Keys.HANDS_FREE_LOOP] = enabled }
    }

    suspend fun setPreferredVoiceName(voiceName: String) {
        context.nandoSettingsDataStore.edit { it[Keys.PREFERRED_VOICE_NAME] = voiceName }
    }

    suspend fun resetToDefaults() {
        context.nandoSettingsDataStore.edit { it.clear() }
    }
}
