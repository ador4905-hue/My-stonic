package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.model.LanguageMode
import com.example.model.TtsVoiceOption
import com.example.model.UserEmotion
import com.example.model.VoiceEngineStatus
import com.example.model.VoiceTonePreset
import com.example.ui.theme.containsBengali
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class VoiceInputManager(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var consecutiveTransientErrors = 0

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun startListening(
        languageMode: LanguageMode,
        continuousMode: Boolean = false,
        onNoSpeechContinue: ((retryDelayMs: Long) -> Unit)? = null,
        onFatalError: ((String) -> Unit)? = null,
        onFinalResult: (String) -> Unit
    ) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                val msg = "Speech recognition is unavailable on this device. Please type below."
                _errorMessage.value = msg
                _isListening.value = false
                onFatalError?.invoke(msg)
                return@post
            }

            _errorMessage.value = null
            _partialTranscript.value = ""

            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        consecutiveTransientErrors = 0
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f

                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            val msg = "Microphone permission is required."
                            _errorMessage.value = msg
                            onFatalError?.invoke(msg)
                            return
                        }

                        val isSilentTimeout = error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        if (continuousMode && isSilentTimeout && onNoSpeechContinue != null) {
                            consecutiveTransientErrors = 0
                            onNoSpeechContinue(300L)
                            return
                        }

                        val isTransient = error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                            error == SpeechRecognizer.ERROR_AUDIO ||
                            error == SpeechRecognizer.ERROR_NETWORK ||
                            error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                            error == SpeechRecognizer.ERROR_SERVER ||
                            error == SpeechRecognizer.ERROR_CLIENT

                        if (continuousMode && isTransient && onNoSpeechContinue != null) {
                            consecutiveTransientErrors++
                            if (consecutiveTransientErrors <= 5) {
                                if (consecutiveTransientErrors >= 3) {
                                    _errorMessage.value = "Reconnecting microphone… (code $error)"
                                }
                                val backoffMs = (700L * consecutiveTransientErrors).coerceAtMost(2200L)
                                onNoSpeechContinue(backoffMs)
                                return
                            }
                        }

                        val message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                "Didn't catch that. Speak clearly or try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Listening paused due to silence."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech recognition needs network connectivity."
                            else ->
                                "Could not recognize speech (code $error). You can type below."
                        }
                        _errorMessage.value = message
                        if (continuousMode) {
                            onFatalError?.invoke(message)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        consecutiveTransientErrors = 0
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = text
                        if (text.isNotEmpty()) {
                            onFinalResult(text)
                        } else if (continuousMode && onNoSpeechContinue != null) {
                            onNoSpeechContinue(300L)
                        } else {
                            _errorMessage.value = "Didn't hear anything. Please speak again."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val languageTag = when (languageMode) {
                LanguageMode.BENGALI -> "bn-BD"
                LanguageMode.ENGLISH -> "en-US"
                LanguageMode.AUTO -> "bn-BD"
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1400L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            }

            runCatching {
                speechRecognizer?.startListening(intent)
            }.onFailure { err ->
                Log.e("VoiceInputManager", "Failed to start SpeechRecognizer", err)
                _isListening.value = false
                val msg = err.localizedMessage ?: "Unable to start microphone."
                _errorMessage.value = msg
                if (continuousMode) {
                    onFatalError?.invoke(msg)
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            consecutiveTransientErrors = 0
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            }
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialTranscript.value = ""
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun release() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }
}

class VoiceOutputManager(context: Context) {
    private data class PendingSpeechRequest(
        val rawText: String,
        val languageMode: LanguageMode,
        val pitch: Float,
        val speed: Float,
        val softness: Float,
        val softPausesEnabled: Boolean,
        val preferredVoiceId: String,
        val emotion: UserEmotion,
        val adaptEmotionTone: Boolean,
        val onDone: (() -> Unit)?
    )

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isReady = false
    private var pendingSpeech: PendingSpeechRequest? = null
    private var activeFinalUtteranceId: String? = null
    private var onSpeakCompletedCallback: (() -> Unit)? = null

    private var lockedBnVoiceName: String? = null
    private var lockedEnVoiceName: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoiceOptions = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoiceOptions: StateFlow<List<TtsVoiceOption>> = _availableVoiceOptions.asStateFlow()

    private val _engineStatus = MutableStateFlow(VoiceEngineStatus())
    val engineStatus: StateFlow<VoiceEngineStatus> = _engineStatus.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            mainHandler.post {
                isInitialized = true
                isReady = status == TextToSpeech.SUCCESS
                if (isReady) {
                    configureAudioAttributes()
                    tts?.setPitch(VoiceTonePreset.GENTLE_SOUL.defaultPitch)
                    tts?.setSpeechRate(VoiceTonePreset.GENTLE_SOUL.defaultSpeed)
                    registerUtteranceListener()
                    refreshAvailableVoices()

                    val queued = pendingSpeech
                    pendingSpeech = null
                    if (queued != null) {
                        executeSpeak(queued)
                    }
                } else {
                    _engineStatus.value = VoiceEngineStatus(
                        isInitialized = true,
                        isTtsAvailable = false,
                        hasBengaliSupport = false,
                        hasFemaleBengaliVoice = false,
                        hasFemaleEnglishVoice = false,
                        activeVoiceLabel = "TTS Unavailable"
                    )
                    val queued = pendingSpeech
                    pendingSpeech = null
                    queued?.onDone?.invoke()
                }
            }
        }
    }

    private fun configureAudioAttributes() {
        val usage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioAttributes.USAGE_ASSISTANT
        } else {
            AudioAttributes.USAGE_MEDIA
        }
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        runCatching { tts?.setAudioAttributes(attrs) }
    }

    private fun registerUtteranceListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                val isFinal = utteranceId == null || utteranceId == activeFinalUtteranceId
                if (isFinal) {
                    finishSpeakingCycle()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                finishSpeakingCycle()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                finishSpeakingCycle()
            }
        })
    }

    private fun finishSpeakingCycle() {
        _isSpeaking.value = false
        activeFinalUtteranceId = null
        abandonAudioFocus()
        val cb = onSpeakCompletedCallback
        onSpeakCompletedCallback = null
        if (cb != null) {
            mainHandler.post { cb() }
        }
    }

    private fun requestSpeechAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener {}
                .build()
            audioFocusRequest = focusReq
            runCatching { manager.requestAudioFocus(focusReq) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                manager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { req ->
                runCatching { manager.abandonAudioFocusRequest(req) }
            }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { manager.abandonAudioFocus(null) }
        }
    }

    fun refreshAvailableVoices() {
        if (!isReady) return
        val voices = runCatching { tts?.voices }.getOrNull().orEmpty()
        val bnSupported = isLanguageSupported(Locale("bn", "BD")) || isLanguageSupported(Locale("bn", "IN"))
        val bnFemaleAvailable = voices.any {
            it.locale.language.equals("bn", ignoreCase = true) && scoreSoftFemaleVoice(it) >= 3
        }
        val enFemaleAvailable = voices.any {
            it.locale.language.equals("en", ignoreCase = true) && scoreSoftFemaleVoice(it) >= 3
        }

        val relevant = voices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                lang == "bn" || lang == "en"
            }
            .sortedWith(
                compareByDescending<Voice> { scoreSoftFemaleVoice(it) }
                    .thenBy { it.locale.language }
                    .thenByDescending { it.quality }
            )
            .distinctBy { it.name }
            .take(12)
            .mapIndexed { idx, voice ->
                val langTag = if (voice.locale.language.equals("bn", ignoreCase = true)) "বাংলা" else "EN"
                val score = scoreSoftFemaleVoice(voice)
                val tag = when {
                    score >= 4 -> "Soft Female"
                    score == 0 -> "Neutral/Male"
                    else -> "Voice ${idx + 1}"
                }
                val shortCode = voice.name.takeLast(12)
                TtsVoiceOption(
                    id = voice.name,
                    displayLabel = "$langTag • $tag ($shortCode)"
                )
            }
        _availableVoiceOptions.value = relevant

        val currentLabel = _engineStatus.value.activeVoiceLabel
        _engineStatus.value = _engineStatus.value.copy(
            isInitialized = true,
            isTtsAvailable = true,
            hasBengaliSupport = bnSupported,
            hasFemaleBengaliVoice = bnFemaleAvailable,
            hasFemaleEnglishVoice = enFemaleAvailable,
            activeVoiceLabel = currentLabel
        )
    }

    private fun isLanguageSupported(locale: Locale): Boolean {
        val code = runCatching { tts?.isLanguageAvailable(locale) }.getOrNull() ?: TextToSpeech.LANG_NOT_SUPPORTED
        return code >= TextToSpeech.LANG_AVAILABLE
    }

    fun speak(
        rawText: String,
        languageMode: LanguageMode,
        pitch: Float = VoiceTonePreset.GENTLE_SOUL.defaultPitch,
        speed: Float = VoiceTonePreset.GENTLE_SOUL.defaultSpeed,
        softness: Float = 0.88f,
        softPausesEnabled: Boolean = true,
        preferredVoiceId: String = "",
        emotion: UserEmotion = UserEmotion.NEUTRAL,
        adaptEmotionTone: Boolean = true,
        onDone: (() -> Unit)? = null
    ) {
        val request = PendingSpeechRequest(
            rawText = rawText,
            languageMode = languageMode,
            pitch = pitch,
            speed = speed,
            softness = softness,
            softPausesEnabled = softPausesEnabled,
            preferredVoiceId = preferredVoiceId,
            emotion = emotion,
            adaptEmotionTone = adaptEmotionTone,
            onDone = onDone
        )
        mainHandler.post {
            if (!isInitialized) {
                pendingSpeech?.onDone?.invoke()
                pendingSpeech = request
                return@post
            }
            if (!isReady) {
                onDone?.invoke()
                return@post
            }
            executeSpeak(request)
        }
    }

    private fun executeSpeak(request: PendingSpeechRequest) {
        val cleaned = sanitizeForNaturalSpeech(request.rawText)
        if (cleaned.isEmpty()) {
            request.onDone?.invoke()
            return
        }

        val applySoftPauses = if (request.adaptEmotionTone) {
            request.softPausesEnabled && request.emotion.prefersSoftPauses
        } else {
            request.softPausesEnabled
        }

        val shouldUseBengali = request.languageMode == LanguageMode.BENGALI || containsBengali(cleaned)
        val bdLocale = Locale("bn", "BD")
        val inLocale = Locale("bn", "IN")
        val bnSupported = isLanguageSupported(bdLocale) || isLanguageSupported(inLocale)

        val targetLocale = if (shouldUseBengali) {
            when {
                isLanguageSupported(bdLocale) -> bdLocale
                isLanguageSupported(inLocale) -> inLocale
                else -> Locale.US
            }
        } else {
            Locale.US
        }

        runCatching { tts?.language = targetLocale }
        val selectedVoice = selectConsistentFemaleVoice(targetLocale, request.preferredVoiceId)
        val selectedScore = selectedVoice?.let { scoreSoftFemaleVoice(it) } ?: 0
        val needsFemininePitchLift = request.preferredVoiceId.isBlank() && selectedScore < 3

        val basePitch = if (request.adaptEmotionTone) {
            request.pitch + request.emotion.pitchDelta
        } else {
            request.pitch
        }
        val effectivePitch = (if (needsFemininePitchLift) basePitch + 0.12f else basePitch)
            .coerceIn(0.95f, 1.72f)
        val effectiveSpeed = (if (request.adaptEmotionTone) {
            request.speed + request.emotion.speedDelta
        } else {
            request.speed
        }).coerceIn(0.65f, 1.15f)
        val effectiveSoftness = (if (request.adaptEmotionTone) {
            request.softness + request.emotion.softnessDelta
        } else {
            request.softness
        }).coerceIn(0.45f, 1.0f)

        _engineStatus.value = _engineStatus.value.copy(
            isInitialized = true,
            isTtsAvailable = true,
            hasBengaliSupport = bnSupported,
            activeVoiceLabel = selectedVoice?.name?.takeLast(16) ?: targetLocale.displayName,
            usingPitchLiftFallback = needsFemininePitchLift
        )

        tts?.setPitch(effectivePitch)
        tts?.setSpeechRate(effectiveSpeed)

        val phrases = splitIntoNaturalPhrases(cleaned, applySoftPauses)
        if (phrases.isEmpty()) {
            request.onDone?.invoke()
            return
        }

        onSpeakCompletedCallback = request.onDone
        requestSpeechAudioFocus()

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, effectiveSoftness)
        }

        val finalId = UUID.randomUUID().toString()
        activeFinalUtteranceId = finalId

        phrases.forEachIndexed { index, phrase ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = if (index == phrases.lastIndex) finalId else "${finalId}_$index"
            tts?.speak(phrase, queueMode, params, utteranceId)
            if (applySoftPauses && index < phrases.lastIndex) {
                tts?.playSilentUtterance(160L, TextToSpeech.QUEUE_ADD, "${finalId}_pause_$index")
            }
        }
    }

    private fun sanitizeForNaturalSpeech(rawText: String): String {
        return rawText
            .removePrefix("[StonicAI নমুনা উত্তর]\n")
            .removePrefix("[StonicAI Sample Response]\n")
            .removePrefix("[নমুনা উত্তর • Firebase প্রয়োজন]\n")
            .removePrefix("[Sample Response • Requires Firebase]\n")
            .replace("• ", "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace("...", "… ")
            .replace("—", ", ")
            .replace("।", "। ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun splitIntoNaturalPhrases(text: String, useSoftPauses: Boolean): List<String> {
        if (!useSoftPauses || text.length < 48) {
            return listOf(text)
        }
        val parts = text.split(Regex("(?<=[।.?!…])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (parts.isEmpty()) listOf(text) else parts
    }

    private fun scoreSoftFemaleVoice(voice: Voice): Int {
        val name = voice.name.lowercase()
        val features = runCatching { voice.features?.joinToString(" ")?.lowercase().orEmpty() }.getOrDefault("")
        val combined = "$name $features"

        val strongFemale = listOf(
            "female", "woman", "feminine", "sfg", "sfc", "tpf", "iob", "iol", "gba", "gbb", "gbc",
            "bn-bd-x-ban", "bn-bd-x-bdf", "bn-in-x-bnf", "bn-in-x-inf",
            "en-us-x-sfg", "en-us-x-tpf", "en-us-x-iob", "en-us-x-iol", "f00", "f01", "f02", "f03"
        )
        val maleTokens = listOf(
            "male", "man", "masculine", "m00", "m01", "m02", "iom", "iod", "rjs", "tpd", "tpm",
            "bn-bd-x-bdm", "bn-in-x-bnm", "bn-in-x-inm", "en-us-x-iom", "en-us-x-tpd"
        )

        return when {
            maleTokens.any { combined.contains(it) } && !combined.contains("female") -> 0
            strongFemale.any { combined.contains(it) } -> 4
            !voice.isNetworkConnectionRequired -> 2
            else -> 1
        }
    }

    private fun selectConsistentFemaleVoice(targetLocale: Locale, preferredVoiceId: String): Voice? {
        val availableVoices = runCatching { tts?.voices }.getOrNull() ?: return null
        val langPrefix = targetLocale.language.lowercase()

        if (preferredVoiceId.isNotBlank()) {
            val exact = availableVoices.firstOrNull {
                it.name == preferredVoiceId && it.locale.language.equals(langPrefix, ignoreCase = true)
            }
            if (exact != null) {
                runCatching { tts?.voice = exact }
                return exact
            }
        }

        val lockedName = if (langPrefix == "bn") lockedBnVoiceName else lockedEnVoiceName
        if (lockedName != null) {
            val locked = availableVoices.firstOrNull { it.name == lockedName }
            if (locked != null) {
                runCatching { tts?.voice = locked }
                return locked
            }
        }

        val matchingVoices = availableVoices.filter { voice ->
            voice.locale.language.equals(langPrefix, ignoreCase = true)
        }
        if (matchingVoices.isEmpty()) return null

        val preferred = matchingVoices
            .sortedWith(
                compareByDescending<Voice> { scoreSoftFemaleVoice(it) }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
            )
            .firstOrNull()

        if (preferred != null) {
            if (langPrefix == "bn") {
                lockedBnVoiceName = preferred.name
            } else {
                lockedEnVoiceName = preferred.name
            }
            runCatching { tts?.voice = preferred }
        }
        return preferred
    }

    fun stop() {
        pendingSpeech = null
        activeFinalUtteranceId = null
        onSpeakCompletedCallback = null
        abandonAudioFocus()
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun release() {
        pendingSpeech = null
        activeFinalUtteranceId = null
        onSpeakCompletedCallback = null
        abandonAudioFocus()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
