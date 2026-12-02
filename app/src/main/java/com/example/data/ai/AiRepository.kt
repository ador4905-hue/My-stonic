package com.example.data.ai

import com.example.model.ChatMessage
import com.example.model.ComfortStyle
import com.example.model.DailyNoteItem
import com.example.model.LanguageMode
import com.example.model.UserEmotion
import com.example.model.VoiceTonePreset
import kotlinx.coroutines.flow.Flow

sealed interface AiChatStreamEvent {
    data class Partial(val accumulatedText: String) : AiChatStreamEvent
    data class Complete(
        val finalText: String,
        val isSampleResponse: Boolean,
        val detectedNote: DailyNoteItem? = null,
        val detectedEmotion: UserEmotion = UserEmotion.NEUTRAL
    ) : AiChatStreamEvent
}

data class LiveVoiceReply(
    val replyText: String,
    val isSampleResponse: Boolean,
    val detectedNote: DailyNoteItem? = null,
    val detectedEmotion: UserEmotion = UserEmotion.NEUTRAL
)

/**
 * Single AI interface through which all emotion-aware chat, live voice,
 * and daily note/routine extraction requests are routed.
 */
interface AiRepository {
    val isFirebaseConnected: Boolean

    fun streamChatReply(
        history: List<ChatMessage>,
        activeRoutines: List<DailyNoteItem>,
        userMessage: String,
        userName: String,
        languageMode: LanguageMode,
        tonePreset: VoiceTonePreset,
        comfortStyle: ComfortStyle
    ): Flow<AiChatStreamEvent>

    suspend fun generateLiveVoiceTurn(
        transcript: String,
        activeRoutines: List<DailyNoteItem>,
        userName: String,
        languageMode: LanguageMode,
        tonePreset: VoiceTonePreset,
        comfortStyle: ComfortStyle
    ): LiveVoiceReply
}
