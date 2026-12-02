package com.example.model

enum class LanguageMode(val label: String, val localeTag: String) {
    AUTO("Auto (বাং/EN)", "bn-BD"),
    ENGLISH("English", "en-US"),
    BENGALI("বাংলা", "bn-BD")
}

enum class VoiceTonePreset(
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val defaultPitch: Float,
    val defaultSpeed: Float
) {
    GENTLE_SOUL(
        titleBn = "কোমল মেয়ের আত্মা (ডিফল্ট)",
        titleEn = "Gentle Female Soul (Default)",
        subtitleBn = "খুবই চিকন, মমতাময়ী ও মন শান্ত করা স্নিগ্ধ কণ্ঠ",
        defaultPitch = 1.36f,
        defaultSpeed = 0.84f
    ),
    SLENDER_WHISPER(
        titleBn = "অতি চিকন ও স্নিগ্ধ সুর",
        titleEn = "Slender & Airy Soul",
        subtitleBn = "হালকা, কোমল ও শান্ত বাতাসের মতো চিকন কণ্ঠস্বর",
        defaultPitch = 1.46f,
        defaultSpeed = 0.81f
    ),
    CALM_CARING(
        titleBn = "গভীর শান্ত সান্ত্বনা",
        titleEn = "Deep Calm Comfort",
        subtitleBn = "ধীর, স্নেহশীল ও মন জুড়ানো প্রশান্তির সুর",
        defaultPitch = 1.28f,
        defaultSpeed = 0.77f
    ),
    WARM_BRIGHT(
        titleBn = "মিষ্টি ও স্নেহময়ী",
        titleEn = "Warm & Sweet",
        subtitleBn = "স্নিগ্ধ, মিষ্টি ও প্রাণবন্ত কথোপকথন",
        defaultPitch = 1.32f,
        defaultSpeed = 0.90f
    ),
    CUSTOM(
        titleBn = "নিজের মতো (Custom)",
        titleEn = "Custom Tone",
        subtitleBn = "নিজের পছন্দমতো গলার সুর ও গতি সেট করা",
        defaultPitch = 1.36f,
        defaultSpeed = 0.84f
    )
}

enum class UserEmotion(
    val labelBn: String,
    val labelEn: String,
    val pitchDelta: Float,
    val speedDelta: Float,
    val softnessDelta: Float,
    val prefersSoftPauses: Boolean
) {
    SAD(
        labelBn = "কোমল সান্ত্বনা (দুঃখিত)",
        labelEn = "Sad • Gentle & Comforting",
        pitchDelta = -0.04f,
        speedDelta = -0.09f,
        softnessDelta = -0.06f,
        prefersSoftPauses = true
    ),
    HAPPY(
        labelBn = "প্রাণবন্ত ও হাসিখুশি",
        labelEn = "Happy • Cheerful & Bright",
        pitchDelta = 0.07f,
        speedDelta = 0.08f,
        softnessDelta = 0.05f,
        prefersSoftPauses = false
    ),
    ANGRY(
        labelBn = "ধীর ও ধৈর্যশীল (শান্ত)",
        labelEn = "Angry • Calm & Patient",
        pitchDelta = -0.06f,
        speedDelta = -0.08f,
        softnessDelta = -0.05f,
        prefersSoftPauses = true
    ),
    EMOTIONAL(
        labelBn = "সহমর্মী ও মনোযোগী",
        labelEn = "Emotional • Empathetic",
        pitchDelta = -0.02f,
        speedDelta = -0.06f,
        softnessDelta = -0.04f,
        prefersSoftPauses = true
    ),
    EXCITED(
        labelBn = "উচ্ছ্বসিত ও উজ্জ্বল",
        labelEn = "Excited • Enthusiastic",
        pitchDelta = 0.09f,
        speedDelta = 0.10f,
        softnessDelta = 0.07f,
        prefersSoftPauses = false
    ),
    QUIET(
        labelBn = "মৃদু ও স্বাভাবিক",
        labelEn = "Quiet • Soft & Natural",
        pitchDelta = 0.0f,
        speedDelta = -0.05f,
        softnessDelta = -0.08f,
        prefersSoftPauses = true
    ),
    NEUTRAL(
        labelBn = "স্নিগ্ধ ও প্রশান্ত",
        labelEn = "Sweet & Natural",
        pitchDelta = 0.0f,
        speedDelta = 0.0f,
        softnessDelta = 0.0f,
        prefersSoftPauses = true
    )
}

enum class ComfortStyle(
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String
) {
    SOULFUL_COMFORT(
        titleBn = "কোমল সান্ত্বনা ও শান্তি",
        titleEn = "Soulful Comfort",
        subtitleBn = "গভীর মমতা ও মন শান্ত করা কথা"
    ),
    CLOSE_COMPANION(
        titleBn = "কাছের মানুষের মতো",
        titleEn = "Close Companion",
        subtitleBn = "ঘরের আপনজনের মতো সহজ ও আন্তরিক"
    ),
    STUDY_GUIDE(
        titleBn = "পড়াশোনা ও রুটিন গাইড",
        titleEn = "Study & Routine Guide",
        subtitleBn = "ধৈর্য ধরে সহজভাবে বুঝিয়ে বলা"
    )
}

enum class CompanionActivityState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

data class TtsVoiceOption(
    val id: String,
    val displayLabel: String
)

data class VoiceEngineStatus(
    val isInitialized: Boolean = false,
    val isTtsAvailable: Boolean = true,
    val hasBengaliSupport: Boolean = true,
    val hasFemaleBengaliVoice: Boolean = true,
    val hasFemaleEnglishVoice: Boolean = true,
    val activeVoiceLabel: String = "",
    val usingPitchLiftFallback: Boolean = false
)

data class DailyNoteItem(
    val id: Long = 0L,
    val title: String,
    val content: String,
    val scheduledHour: Int? = null,
    val scheduledMinute: Int? = null,
    val isRoutine: Boolean = false,
    val isReminderEnabled: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: Long = System.currentTimeMillis(),
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSampleResponse: Boolean = false,
    val isStreaming: Boolean = false
)

data class LiveVoiceTurn(
    val id: Long = System.currentTimeMillis(),
    val speakerLabel: String,
    val isUser: Boolean,
    val text: String,
    val isSampleResponse: Boolean = false
)
