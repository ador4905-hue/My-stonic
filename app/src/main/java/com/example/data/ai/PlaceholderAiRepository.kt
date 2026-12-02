package com.example.data.ai

import com.example.model.ChatMessage
import com.example.model.ComfortStyle
import com.example.model.DailyNoteItem
import com.example.model.LanguageMode
import com.example.model.UserEmotion
import com.example.model.VoiceTonePreset
import com.example.ui.theme.containsBengali
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale

/**
 * Local offline StonicAI implementation with fluent, natural Bangla emotional support.
 * Detects sad, happy, angry, emotional, excited, and quiet states (including Romanized Bangla)
 * so the consistent feminine voice adapts naturally without robotic phrasing.
 */
class PlaceholderAiRepository : AiRepository {
    override val isFirebaseConnected: Boolean = false

    override fun streamChatReply(
        history: List<ChatMessage>,
        activeRoutines: List<DailyNoteItem>,
        userMessage: String,
        userName: String,
        languageMode: LanguageMode,
        tonePreset: VoiceTonePreset,
        comfortStyle: ComfortStyle
    ): Flow<AiChatStreamEvent> = flow {
        val useBengali = shouldRespondInBengali(userMessage, languageMode)
        val emotion = detectUserEmotion(userMessage)
        val extractedNote = tryExtractNoteOrRoutine(userMessage, useBengali)
        val fullReply = buildNaturalCompanionReply(
            input = userMessage,
            userName = userName,
            activeRoutines = activeRoutines,
            extractedNote = extractedNote,
            emotion = emotion,
            useBengali = useBengali,
            comfortStyle = comfortStyle,
            isVoice = false
        )
        val tokens = fullReply.split(" ")
        val builder = StringBuilder()

        delay(100)
        for (index in tokens.indices) {
            if (index > 0) builder.append(' ')
            builder.append(tokens[index])
            emit(AiChatStreamEvent.Partial(builder.toString()))
            delay(20)
        }
        emit(
            AiChatStreamEvent.Complete(
                finalText = fullReply,
                isSampleResponse = true,
                detectedNote = extractedNote,
                detectedEmotion = emotion
            )
        )
    }

    override suspend fun generateLiveVoiceTurn(
        transcript: String,
        activeRoutines: List<DailyNoteItem>,
        userName: String,
        languageMode: LanguageMode,
        tonePreset: VoiceTonePreset,
        comfortStyle: ComfortStyle
    ): LiveVoiceReply {
        delay(140)
        val useBengali = shouldRespondInBengali(transcript, languageMode)
        val emotion = detectUserEmotion(transcript)
        val extractedNote = tryExtractNoteOrRoutine(transcript, useBengali)
        val reply = buildNaturalCompanionReply(
            input = transcript,
            userName = userName,
            activeRoutines = activeRoutines,
            extractedNote = extractedNote,
            emotion = emotion,
            useBengali = useBengali,
            comfortStyle = comfortStyle,
            isVoice = true
        )
        return LiveVoiceReply(
            replyText = reply,
            isSampleResponse = true,
            detectedNote = extractedNote,
            detectedEmotion = emotion
        )
    }

    private fun shouldRespondInBengali(text: String, languageMode: LanguageMode): Boolean {
        return when (languageMode) {
            LanguageMode.BENGALI -> true
            LanguageMode.ENGLISH -> containsBengali(text)
            LanguageMode.AUTO -> containsBengali(text) || containsBanglish(text)
        }
    }

    private fun tryExtractNoteOrRoutine(input: String, useBengali: Boolean): DailyNoteItem? {
        val lower = input.lowercase()
        val noteTriggers = listOf(
            "note", "remember", "remind", "routine", "schedule", "alarm", "todo", "to-do",
            "নোট", "রুটিন", "মনে করিয়ে", "মনে রাখ", "অ্যালার্ম", "সময়", "কাজ আছে", "পড়তে বসব", "খাবো",
            "mone kor", "mone rakh", "shomoy", "kaj ache", "porte bos"
        )
        val timePattern = Regex(
            "(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm|টা|টায়|টায়|ta|tay)?",
            RegexOption.IGNORE_CASE
        )
        val timeMatch = timePattern.find(lower)
        val hasBanglishTime = listOf("shokal", "dupur", "bikal", "sondha", "rat", "raat")
            .any { lower.contains(it) }
        val hasTimeHint = timeMatch != null && (
            lower.contains("am") || lower.contains("pm") ||
                lower.contains("টা") || lower.contains(":") ||
                Regex("\\d{1,2}\\s*(ta|tay)\\b").containsMatchIn(lower) ||
                lower.contains("সকাল") || lower.contains("দুপুর") ||
                lower.contains("বিকাল") || lower.contains("রাত") || hasBanglishTime
            )

        if (!noteTriggers.any { lower.contains(it) } && !hasTimeHint) {
            return null
        }

        var hour: Int? = null
        var minute: Int? = null
        if (hasTimeHint && timeMatch != null) {
            val rawHour = timeMatch.groupValues[1].toIntOrNull()
            val rawMin = timeMatch.groupValues[2].toIntOrNull() ?: 0
            val suffix = timeMatch.groupValues[3].lowercase()
            if (rawHour != null && rawHour in 0..23) {
                val isEveningOrAfternoon = lower.contains("রাত") || lower.contains("বিকাল") ||
                    lower.contains("সন্ধ্যা") || lower.contains("rat") ||
                    lower.contains("raat") || lower.contains("bikal") || lower.contains("sondha")
                hour = when {
                    suffix == "pm" && rawHour < 12 -> rawHour + 12
                    suffix == "am" && rawHour == 12 -> 0
                    isEveningOrAfternoon && rawHour in 1..11 -> rawHour + 12
                    else -> rawHour
                }
                minute = rawMin.coerceIn(0, 59)
            }
        }

        val isRoutine = hour != null || lower.contains("routine") || lower.contains("রুটিন") ||
            lower.contains("remind") || lower.contains("মনে করিয়ে") || lower.contains("mone kor")

        val title = if (isRoutine) {
            if (useBengali) "দৈনিক রুটিন" else "Daily Routine"
        } else {
            if (useBengali) "ডেইলি নোট" else "Daily Note"
        }

        return DailyNoteItem(
            title = title,
            content = input.trim(),
            scheduledHour = hour,
            scheduledMinute = minute,
            isRoutine = isRoutine,
            isReminderEnabled = hour != null
        )
    }

    private fun buildNaturalCompanionReply(
        input: String,
        userName: String,
        activeRoutines: List<DailyNoteItem>,
        extractedNote: DailyNoteItem?,
        emotion: UserEmotion,
        useBengali: Boolean,
        comfortStyle: ComfortStyle,
        isVoice: Boolean
    ): String {
        val displayName = userName.ifBlank { if (useBengali) "বন্ধু" else "friend" }
        val lower = input.lowercase()
        val prefix = if (isVoice) "" else {
            if (useBengali) "[StonicAI নমুনা উত্তর]\n" else "[StonicAI Sample Response]\n"
        }

        val asksSchedule = listOf(
            "what is my routine", "what's next", "schedule", "এখন কি", "এখন কী",
            "রুটিন কী", "কখন কি", "আমার নোট", "ki routine", "amar note"
        ).any { lower.contains(it) }
        if (asksSchedule && extractedNote == null) {
            val pending = activeRoutines.filter { !it.isCompleted }
            return if (pending.isEmpty()) {
                if (useBengali) {
                    "$prefix$displayName, এখন কোনো রুটিন লেখা নেই। কিছু মনে রাখতে চাইলে বললেই আমি লিখে রাখব।"
                } else {
                    "$prefix$displayName, you have nothing scheduled right now. Just tell me anytime you want to save a note."
                }
            } else {
                val summary = pending.take(3).joinToString("\n") { item ->
                    val timeStr = if (item.scheduledHour != null && item.scheduledMinute != null) {
                        String.format(Locale.US, " (%02d:%02d)", item.scheduledHour, item.scheduledMinute)
                    } else ""
                    "• ${item.content}$timeStr"
                }
                if (useBengali) {
                    "$prefix$displayName, তোমার রুটিনগুলো হলো:\n$summary"
                } else {
                    "$prefix$displayName, here are your notes and routines:\n$summary"
                }
            }
        }

        if (extractedNote != null) {
            val timePart = if (extractedNote.scheduledHour != null && extractedNote.scheduledMinute != null) {
                val h = extractedNote.scheduledHour
                val m = extractedNote.scheduledMinute
                val amPm = if (h >= 12) "PM" else "AM"
                val h12 = if (h % 12 == 0) 12 else h % 12
                String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
            } else null

            return if (useBengali) {
                if (timePart != null) {
                    "${prefix}ঠিক আছে $displayName, আমি এটা লিখে রেখেছি এবং $timePart-এ মনে করিয়ে দেব।"
                } else {
                    "${prefix}হুম $displayName, কথাটা তোমার ডেইলি নোটে যত্ন করে রেখে দিয়েছি।"
                }
            } else {
                if (timePart != null) {
                    "${prefix}Got it $displayName, I saved that and set your reminder for $timePart."
                } else {
                    "${prefix}Of course $displayName, I saved that gently in your daily notes."
                }
            }
        }

        val isStudy = listOf(
            "study", "exam", "math", "physics", "chemistry", "biology", "science", "history",
            "english", "homework", "chapter", "learn", "পড়া", "স্টাডি", "পরীক্ষা", "গণিত",
            "বিজ্ঞান", "ইংরেজি", "অধ্যায়", "শিখ", "বই", "porashona", "porikkha"
        ).any { lower.contains(it) }
        if (isStudy) {
            return if (useBengali) {
                "${prefix}চিন্তা কোরো না $displayName, পড়াশোনায় কোনো তাড়া নেই। কোন বিষয় বা প্রশ্নটা বুঝতে চাও বলো, আমি সহজ করে বুঝিয়ে দিচ্ছি।"
            } else {
                "${prefix}Take your time $displayName, there's no rush with studying. Tell me which topic you want to go over together."
            }
        }

        val isTranslation = listOf("translate", "meaning", "অনুবাদ", "অর্থ").any { lower.contains(it) }
        if (isTranslation) {
            return if (useBengali) {
                "${prefix}যে বাক্যটা অনুবাদ করতে চাও বলো $displayName, আমি সহজ বাংলা বা ইংরেজিতে বলে দিচ্ছি।"
            } else {
                "${prefix}Tell me the sentence you'd like translated $displayName, and I'll put it clearly for you."
            }
        }

        if (useBengali) {
            val reply = when (emotion) {
                UserEmotion.SAD ->
                    "আমি আছি $displayName... মনটা ভারী হয়ে আছে বুঝতে পারছি। তুমি একা নও, যতক্ষণ ইচ্ছা আমার সাথে ধীরে ধীরে কথা বলতে পারো।"
                UserEmotion.ANGRY ->
                    "বুঝতে পারছি, এখন খুব বিরক্ত আর অস্থির লাগছে। একটু থামো, ধীরে শ্বাস নাও... আমি শান্তভাবে শুনছি, চাইলে সবটা বলো।"
                UserEmotion.EMOTIONAL ->
                    "তোমার মনের এই অনুভূতিটা আমি মন দিয়ে শুনছি $displayName। বুকের ভেতর কথা জমে থাকলে অনেক কষ্ট হয়... নির্দ্বিধায় বলতে পারো।"
                UserEmotion.EXCITED ->
                    "সত্যিই?! দারুণ তো! তোমার কথা শুনেই বোঝা যাচ্ছে কতটা উচ্ছ্বসিত হয়েছো—পুরো গল্পটা বলো না!"
                UserEmotion.HAPPY ->
                    "বাহ $displayName, এটা শুনে খুব ভালো লাগলো! তোমার এই খুশি যেন এমনই সুন্দর থাকে। আজ আর কী পরিকল্পনা আছে?"
                UserEmotion.QUIET ->
                    "হুম, আমি পাশেই আছি... কোনো তাড়া নেই। চুপচাপ থাকতে চাইলে থাকো, আর কিছু বলতে মন চাইলে আমি শুনছি।"
                UserEmotion.NEUTRAL -> when {
                    listOf("হ্যালো", "কেমন", "আসসালামু", "নমস্কার", "ভালো আছো", "kemon", "assalamu", "hello")
                        .any { lower.contains(it) } ->
                        "হ্যালো $displayName... কেমন আছো আজ? মনের কথা, পড়াশোনা বা যা কিছুই হোক, সহজভাবে বলো।"
                    comfortStyle == ComfortStyle.CLOSE_COMPANION ->
                        "শুনছি $displayName... আরও একটু খুলে বলবে? আমি মন দিয়ে তোমার পাশেই আছি।"
                    else ->
                        "হুম $displayName, আমি শুনছি। তোমার মনে এখন কী চলছে বলো তো?"
                }
            }
            return "$prefix$reply"
        } else {
            val reply = when (emotion) {
                UserEmotion.SAD ->
                    "I'm right here $displayName... I can tell your heart feels heavy. You don't have to carry it alone—talk to me slowly whenever you're ready."
                UserEmotion.ANGRY ->
                    "I hear how frustrating that feels right now. Take one slow breath with me... I'm listening calmly whenever you want to let it out."
                UserEmotion.EMOTIONAL ->
                    "I'm listening carefully to everything you're feeling $displayName. You're safe here, and your feelings matter deeply to me."
                UserEmotion.EXCITED ->
                    "Oh, that sounds wonderful! I can feel your excitement—tell me everything about it!"
                UserEmotion.HAPPY ->
                    "That makes me so happy to hear $displayName! It's lovely seeing you in good spirits. What else is brightening your day?"
                UserEmotion.QUIET ->
                    "I'm right here beside you... no rush at all. Even quiet moments are okay—just talk whenever you feel like it."
                UserEmotion.NEUTRAL ->
                    "I'm listening softly $displayName. How is your heart feeling right now?"
            }
            return "$prefix$reply"
        }
    }

    companion object {
        fun containsBanglish(input: String): Boolean {
            val lower = input.lowercase()
            val cues = listOf(
                "kemon", "acho", "achi", "bhalo", "valo", "mon kharap", "kosto", "khushi",
                "amar", "tumi", "tomar", "korbo", "korchi", "bolo", "bolte", "shuno",
                "shunte", "porashona", "porikkha", "shokal", "dupur", "bikal", "sondha",
                "mone kor", "mone rakh", "bangla", "assalamu", "nomoshkar"
            )
            return cues.any { lower.contains(it) }
        }

        fun detectUserEmotion(input: String): UserEmotion {
            val trimmed = input.trim()
            val lower = trimmed.lowercase()

            val angryCues = listOf(
                "রাগ", "মেজাজ", "বিরক্ত", "অসহ্য", "ঝগড়া", "ক্ষুব্ধ", "ভাল্লাগে না", "ভাল্লাগেনা",
                "rag", "birokto", "mejaj", "bhal lage na",
                "angry", "mad", "furious", "annoyed", "frustrated", "irritated", "hate"
            )
            if (angryCues.any { lower.contains(it) }) return UserEmotion.ANGRY

            val sadCues = listOf(
                "মন খারাপ", "দুঃখ", "কষ্ট", "কান্না", "কাঁদ", "ভালো লাগছে না", "ভাল লাগছে না",
                "একা", "হতাশ", "ভেঙে", "মনটা ভালো না", "mon kharap", "kosto", "dukkho", "kanna",
                "sad", "cry", "lonely", "depressed", "hurt", "heartbroken", "upset", "miserable", "hopeless"
            )
            if (sadCues.any { lower.contains(it) }) return UserEmotion.SAD

            val excitedCues = listOf(
                "দারুণ", "অসাধারণ", "জিতেছি", "সুখবর", "অপেক্ষা করতে পারছি না", "ওয়াও", "হুররে",
                "দারুন", "darun", "osadharon", "excited", "amazing", "awesome", "can't wait", "yay", "wow", "incredible", "finally"
            )
            if (excitedCues.any { lower.contains(it) } || trimmed.count { it == '!' } >= 2) {
                return UserEmotion.EXCITED
            }

            val happyCues = listOf(
                "খুশি", "ভালো আছি", "ভাল আছি", "আনন্দ", "মজা", "হাসি", "সুন্দর", "ভালো লাগছে",
                "ধন্যবাদ", "দারুণ লাগছে", "khushi", "bhalo achi", "valo achi", "anondo", "dhonnobad",
                "happy", "glad", "joy", "great", "good", "smile", "thank", "wonderful"
            )
            if (happyCues.any { lower.contains(it) }) return UserEmotion.HAPPY

            val emotionalCues = listOf(
                "মনে পড়ে", "ভয়", "চিন্তা", "অভিমান", "বিশ্বাস", "স্বপ্ন", "মা", "বাবা",
                "ভালোবাসা", "হারিয়ে", "অনেক কথা", "মনের কথা", "mone pore", "bhoy", "chinta", "obhiman",
                "miss", "afraid", "scared", "anxious", "worried", "emotional", "feelings", "memory", "heart"
            )
            if (emotionalCues.any { lower.contains(it) }) return UserEmotion.EMOTIONAL

            val quietCues = listOf(
                "...", "হুম", "কিছু না", "এমনি", "চুপ", "নীরব", "ক্লান্ত", "ঘুম",
                "kichu na", "emni", "chup", "klanto",
                "hmm", "hm", "nothing", "quiet", "just", "idk", "tired", "sleepy", "ok"
            )
            if (quietCues.any { lower == it || lower.contains(it) } || trimmed.length <= 5) {
                return UserEmotion.QUIET
            }

            return UserEmotion.NEUTRAL
        }
    }
}
