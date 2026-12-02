package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiChatStreamEvent
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.ChatHistoryRepository
import com.example.data.local.DailyNoteRepository
import com.example.data.local.StonicDatabase
import com.example.data.preferences.StonicUserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.model.ChatMessage
import com.example.model.ComfortStyle
import com.example.model.CompanionActivityState
import com.example.model.DailyNoteItem
import com.example.model.LanguageMode
import com.example.model.LiveVoiceTurn
import com.example.model.TtsVoiceOption
import com.example.model.UserEmotion
import com.example.model.VoiceEngineStatus
import com.example.model.VoiceTonePreset
import com.example.service.RoutineReminderScheduler
import com.example.service.StonicCallForegroundService
import com.example.voice.VoiceInputManager
import com.example.voice.VoiceOutputManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "StonicViewModel"

data class LiveVoiceUiState(
    val isCallActive: Boolean = false,
    val callDurationSeconds: Int = 0,
    val turns: List<LiveVoiceTurn> = emptyList(),
    val isProcessingTurn: Boolean = false,
    val errorMessage: String? = null
)

class StonicViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository: AiRepository = PlaceholderAiRepository()
    private val preferencesRepository = UserPreferencesRepository(application)
    private val database = StonicDatabase.getInstance(application)
    private val chatHistoryRepository = ChatHistoryRepository(database.chatDao())
    private val dailyNoteRepository = DailyNoteRepository(database.dailyNoteDao())
    private val voiceInputManager = VoiceInputManager(application)
    private val voiceOutputManager = VoiceOutputManager(application)

    val userPreferences: StateFlow<StonicUserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StonicUserPreferences()
        )

    val dailyNotes: StateFlow<List<DailyNoteItem>> = dailyNoteRepository.notes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _streamingMessage = MutableStateFlow<ChatMessage?>(null)
    private val _isThinkingChat = MutableStateFlow(false)

    val chatMessages: StateFlow<List<ChatMessage>> = combine(
        chatHistoryRepository.messages,
        _streamingMessage
    ) { saved, streaming ->
        if (streaming != null) saved + streaming else saved
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _liveVoiceState = MutableStateFlow(LiveVoiceUiState())
    val liveVoiceState: StateFlow<LiveVoiceUiState> = _liveVoiceState.asStateFlow()

    val isListening: StateFlow<Boolean> = voiceInputManager.isListening
    val partialTranscript: StateFlow<String> = voiceInputManager.partialTranscript
    val rmsLevel: StateFlow<Float> = voiceInputManager.rmsLevel
    val voiceError: StateFlow<String?> = voiceInputManager.errorMessage
    val isSpeaking: StateFlow<Boolean> = voiceOutputManager.isSpeaking
    val availableVoices: StateFlow<List<TtsVoiceOption>> = voiceOutputManager.availableVoiceOptions
    val voiceEngineStatus: StateFlow<VoiceEngineStatus> = voiceOutputManager.engineStatus

    private val _currentEmotion = MutableStateFlow(UserEmotion.NEUTRAL)
    val currentEmotion: StateFlow<UserEmotion> = _currentEmotion.asStateFlow()

    val isFirebaseConnected: Boolean
        get() = aiRepository.isFirebaseConnected

    val activityState: StateFlow<CompanionActivityState> = combine(
        voiceInputManager.isListening,
        _isThinkingChat,
        _liveVoiceState,
        voiceOutputManager.isSpeaking
    ) { listening, thinkingChat, liveState, speaking ->
        when {
            listening -> CompanionActivityState.LISTENING
            thinkingChat || liveState.isProcessingTurn -> CompanionActivityState.THINKING
            speaking -> CompanionActivityState.SPEAKING
            else -> CompanionActivityState.IDLE
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CompanionActivityState.IDLE
    )

    private var chatJob: Job? = null
    private var callTimerJob: Job? = null
    private var resumeListeningJob: Job? = null

    init {
        StonicCallForegroundService.onExternalEndCallRequested = {
            endDirectCall()
        }
        seedInitialGreetingIfNeeded()
    }

    private fun seedInitialGreetingIfNeeded() {
        viewModelScope.launch {
            val existing = chatHistoryRepository.messages.first()
            if (existing.isEmpty()) {
                chatHistoryRepository.saveMessage(
                    ChatMessage(
                        isUser = false,
                        text = "হ্যালো... আমি মাই স্টোনিক। আপনার মনের সব কথা, মানসিক শান্তি, পড়াশোনা কিংবা প্রতিদিনের রুটিন—সবকিছুই আমি সযত্নে শুনে রাখবো।",
                        isSampleResponse = true
                    )
                )
            }
        }
    }

    private fun speakWithCurrentVoice(
        text: String,
        languageMode: LanguageMode = userPreferences.value.languageMode,
        emotion: UserEmotion = _currentEmotion.value,
        pitchOverride: Float? = null,
        speedOverride: Float? = null,
        softnessOverride: Float? = null,
        onDone: (() -> Unit)? = null
    ) {
        val prefs = userPreferences.value
        voiceOutputManager.speak(
            rawText = text,
            languageMode = languageMode,
            pitch = pitchOverride ?: prefs.voicePitch,
            speed = speedOverride ?: prefs.voiceSpeed,
            softness = softnessOverride ?: prefs.voiceSoftness,
            softPausesEnabled = prefs.softPausesEnabled,
            preferredVoiceId = prefs.preferredVoiceId,
            emotion = emotion,
            adaptEmotionTone = prefs.emotionAdaptiveVoice,
            onDone = onDone
        )
    }

    // --- Login & Profile ---

    fun completeLogin(name: String, phone: String, languageMode: LanguageMode) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return

        viewModelScope.launch {
            preferencesRepository.saveLoginProfile(cleanName, cleanPhone, languageMode)
            val greeting = if (languageMode == LanguageMode.ENGLISH) {
                "Welcome $cleanName... I'm StonicAI. Whenever your heart wants quiet comfort or someone to talk to, just call me."
            } else {
                "স্বাগতম $cleanName... আমি স্টোনিকএআই। যখনই আপনার মন শান্ত হতে চাইবে বা কথা বলতে ইচ্ছা করবে, আমাকে ডাকবেন—আমি খুব কাছেই আছি।"
            }
            chatHistoryRepository.saveMessage(
                ChatMessage(
                    isUser = false,
                    text = greeting,
                    isSampleResponse = true
                )
            )
            speakWithCurrentVoice(greeting, languageMode = languageMode)
        }
    }

    fun updateProfile(name: String, phone: String) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.length < 2 || cleanPhone.count(Char::isDigit) < 6) return
        viewModelScope.launch {
            preferencesRepository.updateProfile(cleanName, cleanPhone)
        }
    }

    fun logout() {
        endDirectCall()
        viewModelScope.launch {
            preferencesRepository.logout()
        }
    }

    // --- Voice, Soul Tone & Companion Settings ---

    fun refreshDeviceVoices() {
        voiceOutputManager.refreshAvailableVoices()
    }

    fun setVoiceTonePreset(preset: VoiceTonePreset) {
        viewModelScope.launch {
            preferencesRepository.setVoiceTonePreset(preset)
        }
    }

    fun setCustomVoiceTone(pitch: Float, speed: Float) {
        viewModelScope.launch {
            preferencesRepository.setCustomVoiceTone(pitch, speed)
        }
    }

    fun setVoiceSoftness(softness: Float) {
        viewModelScope.launch {
            preferencesRepository.setVoiceSoftness(softness)
        }
    }

    fun setSoftPausesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSoftPausesEnabled(enabled)
        }
    }

    fun setPreferredVoiceId(voiceId: String) {
        viewModelScope.launch {
            preferencesRepository.setPreferredVoiceId(voiceId)
        }
    }

    fun setComfortStyle(style: ComfortStyle) {
        viewModelScope.launch {
            preferencesRepository.setComfortStyle(style)
        }
    }

    fun setEmotionAdaptiveVoice(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setEmotionAdaptiveVoice(enabled)
        }
    }

    fun testEmotionVoice(emotion: UserEmotion) {
        _currentEmotion.value = emotion
        val isEn = userPreferences.value.languageMode == LanguageMode.ENGLISH
        val sample = if (isEn) {
            when (emotion) {
                UserEmotion.SAD -> "I'm right here with you... take a slow breath, you aren't alone."
                UserEmotion.HAPPY -> "That makes me so happy! It's wonderful hearing you smile!"
                UserEmotion.ANGRY -> "Take one quiet breath... I'm listening calmly and patiently."
                UserEmotion.EMOTIONAL -> "I hear every feeling in your heart, and you are safe with me."
                UserEmotion.EXCITED -> "Oh, that's amazing news! Tell me everything about it!"
                UserEmotion.QUIET -> "I'm beside you softly... no need to rush at all."
                UserEmotion.NEUTRAL -> "Hello... I'm listening with a sweet, gentle voice."
            }
        } else {
            when (emotion) {
                UserEmotion.SAD -> "আমি আছি... মনটা ভারী হলে একটু থামো, তুমি একদম একা নও।"
                UserEmotion.HAPPY -> "বাহ! শুনে আমারও মনটা ভীষণ খুশি হয়ে গেল!"
                UserEmotion.ANGRY -> "একটু থামো, ধীরে শ্বাস নাও... আমি শান্তভাবে তোমার পাশেই আছি।"
                UserEmotion.EMOTIONAL -> "তোমার মনের এই অনুভূতিটা আমি খুব মন দিয়ে শুনছি... নির্দ্বিধায় বলো।"
                UserEmotion.EXCITED -> "সত্যিই?! কী দারুণ খবর! পুরো গল্পটা আমাকে শোনাও!"
                UserEmotion.QUIET -> "হুম, আমি পাশেই আছি... কোনো তাড়া নেই।"
                UserEmotion.NEUTRAL -> "হ্যালো... আমি খুব শান্ত ও কোমলভাবে তোমার কথা শুনছি।"
            }
        }
        speakWithCurrentVoice(sample, emotion = emotion)
    }

    fun setAutoSaveRoutines(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSaveRoutines(enabled)
        }
    }

    fun setScreenOffCallEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setScreenOffCallEnabled(enabled)
        }
    }

    fun setRoutineVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRoutineVibrateEnabled(enabled)
        }
    }

    fun sendTestRoutineNotification(): Boolean {
        val prefs = userPreferences.value
        val name = prefs.userName.ifBlank { if (prefs.languageMode == LanguageMode.ENGLISH) "friend" else "প্রিয় মানুষ" }
        val title = "StonicAI • ${if (prefs.languageMode == LanguageMode.ENGLISH) "Gentle Reminder" else "স্নেহশীল রুটিন অ্যালার্ম"}"
        val body = if (prefs.languageMode == LanguageMode.ENGLISH) {
            "$name, remember to take a deep calm breath and drink some water."
        } else {
            "$name, একটু শান্ত হয়ে লম্বা শ্বাস নিন এবং একটু পানি পান করুন—আমি আপনার রুটিন মনে করিয়ে দিচ্ছি।"
        }
        return RoutineReminderScheduler.showReminderNotification(
            context = getApplication(),
            noteId = 999_999L,
            title = title,
            body = body,
            vibrate = prefs.routineVibrateEnabled
        )
    }

    fun testVoiceSample(
        pitchOverride: Float? = null,
        speedOverride: Float? = null,
        softnessOverride: Float? = null
    ) {
        val prefs = userPreferences.value
        val name = prefs.userName.ifBlank { if (prefs.languageMode == LanguageMode.ENGLISH) "dear friend" else "প্রিয় মানুষ" }
        val sample = if (prefs.languageMode == LanguageMode.ENGLISH) {
            "Hello $name... take a soft, quiet breath with me. My voice is here only to bring calm and comfort to your heart."
        } else {
            "হ্যালো $name... একটু ধীরে শ্বাস নিন। আমি খুব কোমল ও শান্ত কণ্ঠে আপনার মনের পাশে আছি... একদম চিন্তা করবেন না, সবকিছু সুন্দর হয়ে যাবে।"
        }
        speakWithCurrentVoice(
            text = sample,
            pitchOverride = pitchOverride,
            speedOverride = speedOverride,
            softnessOverride = softnessOverride
        )
    }

    // --- Direct Hands-Free Call (Screen-off capable) ---

    fun startDirectCall() {
        if (_liveVoiceState.value.isCallActive) return

        val hasMic = ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            _liveVoiceState.update {
                it.copy(errorMessage = "Microphone permission is required for voice calls.")
            }
            return
        }

        voiceOutputManager.stop()
        voiceInputManager.clearError()

        val prefs = userPreferences.value
        if (prefs.screenOffCallEnabled) {
            runCatching {
                StonicCallForegroundService.start(getApplication(), prefs.userName)
            }.onFailure { err ->
                Log.e(TAG, "Could not start foreground call service", err)
            }
        }

        _liveVoiceState.update {
            it.copy(
                isCallActive = true,
                callDurationSeconds = 0,
                errorMessage = null
            )
        }

        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (_liveVoiceState.value.isCallActive) {
                delay(1000L)
                _liveVoiceState.update { it.copy(callDurationSeconds = it.callDurationSeconds + 1) }
            }
        }

        val name = prefs.userName.ifBlank { if (prefs.languageMode == LanguageMode.ENGLISH) "dear friend" else "প্রিয় মানুষ" }
        val openingLine = if (prefs.languageMode == LanguageMode.ENGLISH) {
            "Hi $name... I'm listening softly. Tell me whatever is resting on your heart."
        } else {
            "হ্যালো $name... আমি খুব কোমলভাবে আপনার কথা শুনছি। মনের সব কথা বলুন..."
        }

        viewModelScope.launch {
            chatHistoryRepository.saveMessage(
                ChatMessage(
                    isUser = false,
                    text = openingLine,
                    isSampleResponse = true
                )
            )
        }

        _liveVoiceState.update { state ->
            state.copy(
                turns = state.turns + LiveVoiceTurn(
                    speakerLabel = "StonicAI",
                    isUser = false,
                    text = openingLine,
                    isSampleResponse = true
                )
            )
        }

        speakWithCurrentVoice(openingLine) {
            scheduleNextContinuousListen(delayMs = 300L)
        }
    }

    fun endDirectCall() {
        callTimerJob?.cancel()
        resumeListeningJob?.cancel()
        voiceInputManager.stopListening()
        voiceOutputManager.stop()
        StonicCallForegroundService.stop(getApplication())
        _liveVoiceState.update {
            it.copy(
                isCallActive = false,
                isProcessingTurn = false,
                callDurationSeconds = 0
            )
        }
    }

    private fun scheduleNextContinuousListen(delayMs: Long = 350L) {
        resumeListeningJob?.cancel()
        resumeListeningJob = viewModelScope.launch {
            delay(delayMs)
            if (_liveVoiceState.value.isCallActive &&
                !_liveVoiceState.value.isProcessingTurn &&
                !voiceOutputManager.isSpeaking.value
            ) {
                beginAttentiveCallListening()
            }
        }
    }

    private fun beginAttentiveCallListening() {
        if (!_liveVoiceState.value.isCallActive) return
        val hasMic = ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            _liveVoiceState.update { it.copy(errorMessage = "Microphone permission was revoked.") }
            endDirectCall()
            return
        }

        val lang = userPreferences.value.languageMode
        voiceInputManager.startListening(
            languageMode = lang,
            continuousMode = true,
            onNoSpeechContinue = { retryDelayMs ->
                if (_liveVoiceState.value.isCallActive) {
                    scheduleNextContinuousListen(delayMs = retryDelayMs)
                }
            },
            onFatalError = { errorMsg ->
                _liveVoiceState.update { it.copy(errorMessage = errorMsg) }
                endDirectCall()
            },
            onFinalResult = { spoken ->
                processDirectCallTurn(spoken)
            }
        )
    }

    private fun processDirectCallTurn(spokenText: String) {
        viewModelScope.launch {
            val prefs = userPreferences.value
            val lang = prefs.languageMode
            val userLabel = prefs.userName.ifBlank { "You" }

            chatHistoryRepository.saveMessage(
                ChatMessage(
                    isUser = true,
                    text = spokenText
                )
            )

            _liveVoiceState.update { state ->
                state.copy(
                    isProcessingTurn = true,
                    errorMessage = null,
                    turns = state.turns + LiveVoiceTurn(
                        speakerLabel = userLabel,
                        isUser = true,
                        text = spokenText
                    )
                )
            }

            try {
                val reply = withTimeout(60_000L) {
                    aiRepository.generateLiveVoiceTurn(
                        transcript = spokenText,
                        activeRoutines = dailyNotes.value,
                        userName = prefs.userName,
                        languageMode = lang,
                        tonePreset = prefs.voiceTonePreset,
                        comfortStyle = prefs.comfortStyle
                    )
                }

                _currentEmotion.value = reply.detectedEmotion

                if (prefs.autoSaveRoutines) {
                    reply.detectedNote?.let { note ->
                        saveNoteAndScheduleAlarm(note)
                    }
                }

                chatHistoryRepository.saveMessage(
                    ChatMessage(
                        isUser = false,
                        text = reply.replyText,
                        isSampleResponse = reply.isSampleResponse
                    )
                )

                _liveVoiceState.update { state ->
                    state.copy(
                        isProcessingTurn = false,
                        turns = state.turns + LiveVoiceTurn(
                            speakerLabel = "StonicAI",
                            isUser = false,
                            text = reply.replyText,
                            isSampleResponse = reply.isSampleResponse
                        )
                    )
                }

                speakWithCurrentVoice(
                    text = reply.replyText,
                    languageMode = lang,
                    emotion = reply.detectedEmotion
                ) {
                    if (_liveVoiceState.value.isCallActive) {
                        scheduleNextContinuousListen(delayMs = 350L)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice turn timed out", e)
                _liveVoiceState.update {
                    it.copy(isProcessingTurn = false, errorMessage = "Voice response timed out. Still listening…")
                }
                scheduleNextContinuousListen(delayMs = 600L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice turn failed", e)
                _liveVoiceState.update {
                    it.copy(isProcessingTurn = false, errorMessage = e.localizedMessage ?: "Voice turn failed.")
                }
                scheduleNextContinuousListen(delayMs = 800L)
            }
        }
    }

    // --- Daily Notes & Screen-Off Routine Reminders ---

    fun addManualNoteOrRoutine(
        content: String,
        hour: Int?,
        minute: Int?,
        isRoutine: Boolean
    ) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            val useBn = userPreferences.value.languageMode != LanguageMode.ENGLISH
            val title = when {
                isRoutine && useBn -> "দৈনিক রুটিন"
                isRoutine -> "Daily Routine"
                useBn -> "ডেইলি নোট"
                else -> "Daily Note"
            }
            saveNoteAndScheduleAlarm(
                DailyNoteItem(
                    title = title,
                    content = trimmed,
                    scheduledHour = hour,
                    scheduledMinute = minute,
                    isRoutine = isRoutine,
                    isReminderEnabled = hour != null
                )
            )
        }
    }

    private suspend fun saveNoteAndScheduleAlarm(item: DailyNoteItem) {
        val insertedId = dailyNoteRepository.addNote(item)
        if (item.isReminderEnabled && item.scheduledHour != null && item.scheduledMinute != null) {
            RoutineReminderScheduler.scheduleDailyRoutine(
                context = getApplication(),
                noteId = insertedId,
                title = "StonicAI • ${item.title}",
                body = item.content,
                hour = item.scheduledHour,
                minute = item.scheduledMinute,
                vibrate = userPreferences.value.routineVibrateEnabled,
                isRoutine = item.isRoutine
            )
        }
    }

    fun toggleNoteCompleted(item: DailyNoteItem) {
        viewModelScope.launch {
            val nextCompleted = !item.isCompleted
            dailyNoteRepository.setCompleted(item.id, nextCompleted)
            if (nextCompleted) {
                RoutineReminderScheduler.cancelReminder(getApplication(), item.id)
            } else if (item.isReminderEnabled && item.scheduledHour != null && item.scheduledMinute != null) {
                RoutineReminderScheduler.scheduleDailyRoutine(
                    context = getApplication(),
                    noteId = item.id,
                    title = "StonicAI • ${item.title}",
                    body = item.content,
                    hour = item.scheduledHour,
                    minute = item.scheduledMinute,
                    vibrate = userPreferences.value.routineVibrateEnabled,
                    isRoutine = item.isRoutine
                )
            }
        }
    }

    fun toggleNoteReminder(item: DailyNoteItem) {
        viewModelScope.launch {
            val next = !item.isReminderEnabled
            dailyNoteRepository.setReminderEnabled(item.id, next)
            if (next && item.scheduledHour != null && item.scheduledMinute != null) {
                RoutineReminderScheduler.scheduleDailyRoutine(
                    context = getApplication(),
                    noteId = item.id,
                    title = "StonicAI • ${item.title}",
                    body = item.content,
                    hour = item.scheduledHour,
                    minute = item.scheduledMinute,
                    vibrate = userPreferences.value.routineVibrateEnabled,
                    isRoutine = item.isRoutine
                )
            } else {
                RoutineReminderScheduler.cancelReminder(getApplication(), item.id)
            }
        }
    }

    fun deleteNote(item: DailyNoteItem) {
        viewModelScope.launch {
            RoutineReminderScheduler.cancelReminder(getApplication(), item.id)
            dailyNoteRepository.deleteNote(item.id)
        }
    }

    // --- Chat Input ---

    fun updateChatInput(value: String) {
        _chatInput.value = value
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun clearVoiceError() {
        voiceInputManager.clearError()
        _liveVoiceState.update { it.copy(errorMessage = null) }
    }

    fun sendChatMessage(overrideText: String? = null) {
        val trimmed = (overrideText ?: _chatInput.value).trim()
        if (trimmed.isEmpty()) return

        if (overrideText == null) {
            _chatInput.value = ""
        }
        _chatError.value = null
        voiceOutputManager.stop()

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val prefs = userPreferences.value
            val lang = prefs.languageMode
            val userMessage = ChatMessage(
                isUser = true,
                text = trimmed
            )
            chatHistoryRepository.saveMessage(userMessage)
            _isThinkingChat.value = true

            try {
                withTimeout(60_000L) {
                    val snapshotHistory = chatMessages.value
                    aiRepository.streamChatReply(
                        history = snapshotHistory,
                        activeRoutines = dailyNotes.value,
                        userMessage = trimmed,
                        userName = prefs.userName,
                        languageMode = lang,
                        tonePreset = prefs.voiceTonePreset,
                        comfortStyle = prefs.comfortStyle
                    ).collect { event ->
                        when (event) {
                            is AiChatStreamEvent.Partial -> {
                                _streamingMessage.value = ChatMessage(
                                    id = -1L,
                                    isUser = false,
                                    text = event.accumulatedText,
                                    isSampleResponse = !isFirebaseConnected,
                                    isStreaming = true
                                )
                            }
                            is AiChatStreamEvent.Complete -> {
                                _streamingMessage.value = null
                                _currentEmotion.value = event.detectedEmotion
                                if (prefs.autoSaveRoutines) {
                                    event.detectedNote?.let { note ->
                                        saveNoteAndScheduleAlarm(note)
                                    }
                                }
                                chatHistoryRepository.saveMessage(
                                    ChatMessage(
                                        isUser = false,
                                        text = event.finalText,
                                        isSampleResponse = event.isSampleResponse
                                    )
                                )
                                if (prefs.autoSpeakReplies) {
                                    speakWithCurrentVoice(
                                        text = event.finalText,
                                        languageMode = lang,
                                        emotion = event.detectedEmotion
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                _streamingMessage.value = null
                _chatError.value = "Response timed out after 60 seconds. Please try again."
            } catch (e: CancellationException) {
                _streamingMessage.value = null
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _streamingMessage.value = null
                _chatError.value = e.localizedMessage ?: "Failed to generate reply."
            } finally {
                _isThinkingChat.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            voiceOutputManager.stop()
            chatHistoryRepository.clearHistory()
            val name = userPreferences.value.userName.ifBlank { "প্রিয় মানুষ" }
            chatHistoryRepository.saveMessage(
                ChatMessage(
                    isUser = false,
                    text = "$name, নতুন করে শুরু করলাম... খুব ধীরে বলুন, আজ আপনার মনে কী চলছে?",
                    isSampleResponse = true
                )
            )
        }
    }

    // --- Preferences & Audio ---

    fun toggleDarkMode() {
        viewModelScope.launch {
            preferencesRepository.setDarkMode(!userPreferences.value.isDarkMode)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDarkMode(enabled)
        }
    }

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            preferencesRepository.setLanguageMode(mode)
        }
    }

    fun toggleAutoSpeak() {
        viewModelScope.launch {
            val next = !userPreferences.value.autoSpeakReplies
            preferencesRepository.setAutoSpeak(next)
            if (!next) {
                voiceOutputManager.stop()
            }
        }
    }

    fun speakMessage(text: String) {
        val inferred = PlaceholderAiRepository.detectUserEmotion(text)
        speakWithCurrentVoice(text, emotion = inferred)
    }

    fun stopSpeaking() {
        voiceOutputManager.stop()
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        resumeListeningJob?.cancel()
        StonicCallForegroundService.onExternalEndCallRequested = null
        voiceInputManager.release()
        voiceOutputManager.release()
    }
}
