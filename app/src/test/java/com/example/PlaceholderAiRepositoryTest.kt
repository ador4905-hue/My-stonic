package com.example

import com.example.data.ai.AiChatStreamEvent
import com.example.data.ai.PlaceholderAiRepository
import com.example.model.ComfortStyle
import com.example.model.LanguageMode
import com.example.model.UserEmotion
import com.example.model.VoiceTonePreset
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceholderAiRepositoryTest {

    private val repository = PlaceholderAiRepository()

    @Test
    fun `detects Bengali and Banglish emotions accurately`() {
        assertEquals(UserEmotion.SAD, PlaceholderAiRepository.detectUserEmotion("আজ মনটা ভালো নেই, খুব কষ্ট হচ্ছে"))
        assertEquals(UserEmotion.SAD, PlaceholderAiRepository.detectUserEmotion("amar mon kharap aj"))
        assertEquals(UserEmotion.ANGRY, PlaceholderAiRepository.detectUserEmotion("খুব বিরক্ত লাগছে"))
        assertEquals(UserEmotion.HAPPY, PlaceholderAiRepository.detectUserEmotion("আজ আমি অনেক খুশি"))
        assertEquals(UserEmotion.EXCITED, PlaceholderAiRepository.detectUserEmotion("দারুণ সুখবর!!"))
        assertEquals(UserEmotion.QUIET, PlaceholderAiRepository.detectUserEmotion("হুম"))
    }

    @Test
    fun `extracts routine and time from Bengali and Banglish input`() = runTest {
        val reply = repository.generateLiveVoiceTurn(
            transcript = "রাত 8:30 টায় পড়তে বসব মনে করিয়ে দিও",
            activeRoutines = emptyList(),
            userName = "Aduri",
            languageMode = LanguageMode.AUTO,
            tonePreset = VoiceTonePreset.GENTLE_SOUL,
            comfortStyle = ComfortStyle.SOULFUL_COMFORT
        )

        val note = reply.detectedNote
        assertNotNull(note)
        assertTrue(note!!.isRoutine)
        assertTrue(note.isReminderEnabled)
        assertEquals(20, note.scheduledHour)
        assertEquals(30, note.scheduledMinute)
    }

    @Test
    fun `streams complete event in offline mode for Banglish under AUTO`() = runTest {
        val events = repository.streamChatReply(
            history = emptyList(),
            activeRoutines = emptyList(),
            userMessage = "aj kemon acho?",
            userName = "Aduri",
            languageMode = LanguageMode.AUTO,
            tonePreset = VoiceTonePreset.GENTLE_SOUL,
            comfortStyle = ComfortStyle.CLOSE_COMPANION
        ).toList()

        val complete = events.last() as AiChatStreamEvent.Complete
        assertTrue(complete.isSampleResponse)
        assertTrue(complete.finalText.contains("Aduri"))
    }
}
