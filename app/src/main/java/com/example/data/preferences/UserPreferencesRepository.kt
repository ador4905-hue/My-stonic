package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ComfortStyle
import com.example.model.LanguageMode
import com.example.model.VoiceTonePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.stonicDataStore: DataStore<Preferences> by preferencesDataStore(name = "stonic_prefs")

data class StonicUserPreferences(
    val userName: String = "",
    val userPhone: String = "",
    val isLoggedIn: Boolean = false,
    val isDarkMode: Boolean = true,
    val languageMode: LanguageMode = LanguageMode.BENGALI,
    val autoSpeakReplies: Boolean = true,
    val voiceTonePreset: VoiceTonePreset = VoiceTonePreset.GENTLE_SOUL,
    val voicePitch: Float = VoiceTonePreset.GENTLE_SOUL.defaultPitch,
    val voiceSpeed: Float = VoiceTonePreset.GENTLE_SOUL.defaultSpeed,
    val voiceSoftness: Float = 0.88f,
    val softPausesEnabled: Boolean = true,
    val preferredVoiceId: String = "",
    val comfortStyle: ComfortStyle = ComfortStyle.SOULFUL_COMFORT,
    val emotionAdaptiveVoice: Boolean = true,
    val autoSaveRoutines: Boolean = true,
    val screenOffCallEnabled: Boolean = true,
    val routineVibrateEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_PHONE = stringPreferencesKey("user_phone")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val VOICE_PRESET = stringPreferencesKey("voice_preset")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_SOFTNESS = floatPreferencesKey("voice_softness")
        val SOFT_PAUSES = booleanPreferencesKey("soft_pauses_enabled")
        val PREFERRED_VOICE_ID = stringPreferencesKey("preferred_voice_id")
        val COMFORT_STYLE = stringPreferencesKey("comfort_style")
        val EMOTION_ADAPTIVE_VOICE = booleanPreferencesKey("emotion_adaptive_voice")
        val AUTO_SAVE_ROUTINES = booleanPreferencesKey("auto_save_routines")
        val SCREEN_OFF_CALL = booleanPreferencesKey("screen_off_call_enabled")
        val ROUTINE_VIBRATE = booleanPreferencesKey("routine_vibrate_enabled")
    }

    val preferences: Flow<StonicUserPreferences> = context.stonicDataStore.data.map { prefs ->
        val name = prefs[Keys.USER_NAME].orEmpty()
        val phone = prefs[Keys.USER_PHONE].orEmpty()
        val loggedIn = prefs[Keys.IS_LOGGED_IN] ?: false
        val dark = prefs[Keys.DARK_MODE] ?: true
        val langName = prefs[Keys.LANGUAGE_MODE] ?: LanguageMode.BENGALI.name
        val language = runCatching { LanguageMode.valueOf(langName) }.getOrDefault(LanguageMode.BENGALI)
        val autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true
        val presetName = prefs[Keys.VOICE_PRESET] ?: VoiceTonePreset.GENTLE_SOUL.name
        val preset = runCatching { VoiceTonePreset.valueOf(presetName) }.getOrDefault(VoiceTonePreset.GENTLE_SOUL)
        val pitch = prefs[Keys.VOICE_PITCH] ?: preset.defaultPitch
        val speed = prefs[Keys.VOICE_SPEED] ?: preset.defaultSpeed
        val softness = prefs[Keys.VOICE_SOFTNESS] ?: 0.88f
        val softPauses = prefs[Keys.SOFT_PAUSES] ?: true
        val voiceId = prefs[Keys.PREFERRED_VOICE_ID].orEmpty()
        val styleName = prefs[Keys.COMFORT_STYLE] ?: ComfortStyle.SOULFUL_COMFORT.name
        val comfortStyle = runCatching { ComfortStyle.valueOf(styleName) }.getOrDefault(ComfortStyle.SOULFUL_COMFORT)
        val emotionAdaptive = prefs[Keys.EMOTION_ADAPTIVE_VOICE] ?: true
        val autoSave = prefs[Keys.AUTO_SAVE_ROUTINES] ?: true
        val screenOffCall = prefs[Keys.SCREEN_OFF_CALL] ?: true
        val routineVibrate = prefs[Keys.ROUTINE_VIBRATE] ?: true

        StonicUserPreferences(
            userName = name,
            userPhone = phone,
            isLoggedIn = loggedIn && name.isNotBlank() && phone.isNotBlank(),
            isDarkMode = dark,
            languageMode = language,
            autoSpeakReplies = autoSpeak,
            voiceTonePreset = preset,
            voicePitch = pitch.coerceIn(0.95f, 1.65f),
            voiceSpeed = speed.coerceIn(0.65f, 1.15f),
            voiceSoftness = softness.coerceIn(0.45f, 1.0f),
            softPausesEnabled = softPauses,
            preferredVoiceId = voiceId,
            comfortStyle = comfortStyle,
            emotionAdaptiveVoice = emotionAdaptive,
            autoSaveRoutines = autoSave,
            screenOffCallEnabled = screenOffCall,
            routineVibrateEnabled = routineVibrate
        )
    }

    suspend fun saveLoginProfile(name: String, phone: String, languageMode: LanguageMode) {
        context.stonicDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim()
            prefs[Keys.USER_PHONE] = phone.trim()
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.LANGUAGE_MODE] = languageMode.name
            prefs[Keys.AUTO_SPEAK] = true
        }
    }

    suspend fun updateProfile(name: String, phone: String) {
        context.stonicDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim()
            prefs[Keys.USER_PHONE] = phone.trim()
        }
    }

    suspend fun logout() {
        context.stonicDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.stonicDataStore.edit { it[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setVoiceTonePreset(preset: VoiceTonePreset) {
        context.stonicDataStore.edit {
            it[Keys.VOICE_PRESET] = preset.name
            if (preset != VoiceTonePreset.CUSTOM) {
                it[Keys.VOICE_PITCH] = preset.defaultPitch
                it[Keys.VOICE_SPEED] = preset.defaultSpeed
            }
        }
    }

    suspend fun setCustomVoiceTone(pitch: Float, speed: Float) {
        context.stonicDataStore.edit {
            it[Keys.VOICE_PRESET] = VoiceTonePreset.CUSTOM.name
            it[Keys.VOICE_PITCH] = pitch.coerceIn(0.95f, 1.65f)
            it[Keys.VOICE_SPEED] = speed.coerceIn(0.65f, 1.15f)
        }
    }

    suspend fun setVoiceSoftness(softness: Float) {
        context.stonicDataStore.edit {
            it[Keys.VOICE_SOFTNESS] = softness.coerceIn(0.45f, 1.0f)
        }
    }

    suspend fun setSoftPausesEnabled(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.SOFT_PAUSES] = enabled }
    }

    suspend fun setPreferredVoiceId(voiceId: String) {
        context.stonicDataStore.edit { it[Keys.PREFERRED_VOICE_ID] = voiceId }
    }

    suspend fun setComfortStyle(style: ComfortStyle) {
        context.stonicDataStore.edit { it[Keys.COMFORT_STYLE] = style.name }
    }

    suspend fun setEmotionAdaptiveVoice(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.EMOTION_ADAPTIVE_VOICE] = enabled }
    }

    suspend fun setAutoSaveRoutines(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.AUTO_SAVE_ROUTINES] = enabled }
    }

    suspend fun setScreenOffCallEnabled(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.SCREEN_OFF_CALL] = enabled }
    }

    suspend fun setRoutineVibrateEnabled(enabled: Boolean) {
        context.stonicDataStore.edit { it[Keys.ROUTINE_VIBRATE] = enabled }
    }
}
