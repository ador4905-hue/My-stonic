package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.preferences.StonicUserPreferences
import com.example.model.TtsVoiceOption
import com.example.model.UserEmotion
import com.example.model.VoiceEngineStatus
import com.example.model.VoiceTonePreset
import com.example.ui.components.BilingualText
import com.example.ui.theme.LocalStonicColors
import java.util.Locale

@Composable
fun VoiceSoulSettingsCard(
    prefs: StonicUserPreferences,
    availableVoices: List<TtsVoiceOption>,
    voiceEngineStatus: VoiceEngineStatus,
    isSpeaking: Boolean,
    isBn: Boolean,
    onSelectPreset: (VoiceTonePreset) -> Unit,
    onChangePitchSpeed: (Float, Float) -> Unit,
    onChangeSoftness: (Float) -> Unit,
    onToggleSoftPauses: (Boolean) -> Unit,
    onToggleEmotionAdaptive: (Boolean) -> Unit,
    onTestEmotion: (UserEmotion) -> Unit,
    onSelectPreferredVoice: (String) -> Unit,
    onRefreshVoices: () -> Unit,
    onTestVoice: (pitch: Float, speed: Float, softness: Float) -> Unit,
    onStopVoice: () -> Unit
) {
    val context = LocalContext.current
    val stonicColors = LocalStonicColors.current

    var sliderPitch by remember(prefs.voicePitch) { mutableFloatStateOf(prefs.voicePitch) }
    var sliderSpeed by remember(prefs.voiceSpeed) { mutableFloatStateOf(prefs.voiceSpeed) }
    var sliderSoftness by remember(prefs.voiceSoftness) { mutableFloatStateOf(prefs.voiceSoftness) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(9.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BilingualText(
                        text = if (isBn) "কণ্ঠস্বর ও আত্মার সুর" else "Soul Voice & Tone",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    BilingualText(
                        text = if (isBn) {
                            "চিকন গলার অতি কোমল ও মন শান্ত করা মেয়ের কণ্ঠ"
                        } else {
                            "Slender, deeply soothing feminine soul voice"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                TextButton(
                    onClick = {
                        sliderPitch = VoiceTonePreset.GENTLE_SOUL.defaultPitch
                        sliderSpeed = VoiceTonePreset.GENTLE_SOUL.defaultSpeed
                        sliderSoftness = 0.88f
                        onSelectPreset(VoiceTonePreset.GENTLE_SOUL)
                        onChangeSoftness(0.88f)
                    },
                    modifier = Modifier.testTag("reset_voice_default_button")
                ) {
                    BilingualText(
                        text = if (isBn) "রিসেট" else "Reset",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Custom tone badge when sliders differ from presets
            if (prefs.voiceTonePreset == VoiceTonePreset.CUSTOM) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    BilingualText(
                        text = if (isBn) {
                            "নিজের মতো সুর (Custom) চালু আছে"
                        } else {
                            "Custom Pitch & Pace Active"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Soul Voice Presets
            val selectablePresets = listOf(
                VoiceTonePreset.GENTLE_SOUL,
                VoiceTonePreset.SLENDER_WHISPER,
                VoiceTonePreset.CALM_CARING,
                VoiceTonePreset.WARM_BRIGHT
            )
            selectablePresets.forEach { preset ->
                val isSelected = prefs.voiceTonePreset == preset
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (selectedColor(isSelected)) MaterialTheme.colorScheme.primary else stonicColors.subtleBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectPreset(preset) }
                        .testTag("tone_preset_${preset.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BilingualText(
                                text = if (isBn) preset.titleBn else preset.titleEn,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            BilingualText(
                                text = preset.subtitleBn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.2fx", preset.defaultPitch),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Slender Pitch Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BilingualText(
                        text = if (isBn) "গলার চিকন ও মিহি সুর (Pitch)" else "Voice Slenderness (Pitch)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", sliderPitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sliderPitch,
                    onValueChange = { sliderPitch = it },
                    onValueChangeFinished = { onChangePitchSpeed(sliderPitch, sliderSpeed) },
                    valueRange = 0.95f..1.65f,
                    modifier = Modifier.testTag("voice_pitch_slider")
                )
            }

            // Speaking Pace Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BilingualText(
                        text = if (isBn) "ধীর ও প্রশান্ত কথার গতি (Speed)" else "Soothing Pace (Speed)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", sliderSpeed),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sliderSpeed,
                    onValueChange = { sliderSpeed = it },
                    onValueChangeFinished = { onChangePitchSpeed(sliderPitch, sliderSpeed) },
                    valueRange = 0.65f..1.15f,
                    modifier = Modifier.testTag("voice_speed_slider")
                )
            }

            // Voice Softness Slider (TTS output volume)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BilingualText(
                        text = if (isBn) "কণ্ঠের মৃদুতা (Softness)" else "Voice Softness",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = "${(sliderSoftness * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sliderSoftness,
                    onValueChange = { sliderSoftness = it },
                    onValueChangeFinished = { onChangeSoftness(sliderSoftness) },
                    valueRange = 0.45f..1.0f,
                    modifier = Modifier.testTag("voice_softness_slider")
                )
            }

            // Gentle Breathing Pauses Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BilingualText(
                        text = if (isBn) "শ্বাস ও শান্ত বিরতি (Soft Pauses)" else "Gentle Breathing Pauses",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    BilingualText(
                        text = if (isBn) {
                            "প্রতিটি বাক্যের মাঝে কোমল বিরতি দিয়ে শান্তভাবে বলবে"
                        } else {
                            "Adds calm, tender pauses between phrases"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Switch(
                    checked = prefs.softPausesEnabled,
                    onCheckedChange = onToggleSoftPauses,
                    modifier = Modifier.testTag("settings_soft_pauses_switch")
                )
            }

            // Emotion-Adaptive Speaking Tone Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BilingualText(
                        text = if (isBn) "আবেগ অনুযায়ী সুর পরিবর্তন" else "Emotion-Adaptive Voice Tone",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    BilingualText(
                        text = if (isBn) {
                            "একই মেয়ের কণ্ঠে দুঃখ, আনন্দ, রাগ বা নীরবতা অনুযায়ী সুর ও গতি বদলাবে"
                        } else {
                            "Keeps the same female voice while adapting tone & pace to your mood"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Switch(
                    checked = prefs.emotionAdaptiveVoice,
                    onCheckedChange = onToggleEmotionAdaptive,
                    modifier = Modifier.testTag("settings_emotion_adaptive_switch")
                )
            }

            // Emotion Tone Quick Preview Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BilingualText(
                    text = if (isBn) "আবেগভিত্তিক সুর শুনে দেখুন" else "Preview Emotional Expressions",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val previewEmotions = listOf(
                        UserEmotion.SAD,
                        UserEmotion.HAPPY,
                        UserEmotion.ANGRY,
                        UserEmotion.EMOTIONAL,
                        UserEmotion.EXCITED,
                        UserEmotion.QUIET
                    )
                    previewEmotions.forEach { emotion ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onTestEmotion(emotion) }
                                .testTag("preview_emotion_${emotion.name.lowercase()}")
                        ) {
                            BilingualText(
                                text = if (isBn) emotion.labelBn else emotion.labelEn,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Device Female Voice Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        BilingualText(
                            text = if (isBn) "ফোনের কণ্ঠস্বর বাছাই" else "Device Voice Profile",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    IconButton(
                        onClick = onRefreshVoices,
                        modifier = Modifier.testTag("refresh_voices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh device voices",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val autoSelected = prefs.preferredVoiceId.isBlank()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (autoSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPreferredVoice("") }
                    ) {
                        BilingualText(
                            text = if (isBn) "অটো কোমল মেয়ে" else "Auto Soft Female",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (autoSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }

                    availableVoices.forEach { option ->
                        val selected = prefs.preferredVoiceId == option.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectPreferredVoice(option.id) }
                        ) {
                            Text(
                                text = option.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                val statusNotice = when {
                    voiceEngineStatus.isInitialized && !voiceEngineStatus.isTtsAvailable ->
                        if (isBn) {
                            "এই ডিভাইসে টেক্সট-টু-স্পিচ ইঞ্জিন পাওয়া যায়নি। নিচের বাটন থেকে সিস্টেম ভয়েস সেটিংস দেখুন।"
                        } else {
                            "Text-to-Speech engine is unavailable on this device. Check System Voice Settings below."
                        }
                    voiceEngineStatus.isInitialized && !voiceEngineStatus.hasBengaliSupport ->
                        if (isBn) {
                            "ফোনে বাংলা ভয়েস ডাউনলোড করা নেই—ইংরেজি ফিমেল ভয়েস দিয়ে কথা বলছে। নিচের বাটন থেকে বাংলা ভয়েস ডাউনলোড করতে পারেন।"
                        } else {
                            "Bengali TTS voice data is not installed on this device; falling back gracefully. Download Bengali voice data below."
                        }
                    voiceEngineStatus.isInitialized && (!voiceEngineStatus.hasFemaleBengaliVoice || voiceEngineStatus.usingPitchLiftFallback) ->
                        if (isBn) {
                            "ডেডিকেটেড ফিমেল ভয়েস না পাওয়ায় স্বয়ংক্রিয়ভাবে কোমল মেয়েলি সুর (Pitch Lift) ব্যবহার করা হচ্ছে।"
                        } else {
                            "No dedicated female voice pack reported by device; automatic soft feminine pitch shaping is active."
                        }
                    else -> null
                }

                if (statusNotice != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = stonicColors.noticeBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(12.dp))
                    ) {
                        BilingualText(
                            text = statusNotice,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = stonicColors.noticeContent
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("system_tts_settings_button")
                ) {
                    Icon(Icons.Rounded.SettingsVoice, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    BilingualText(
                        text = if (isBn) {
                            "ফোনের ভয়েস ইঞ্জিন থেকে আরও বাংলা/ইংরেজি ভয়েস ডাউনলোড করুন"
                        } else {
                            "Open System Voice Engine Settings"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Listen / Stop Soul Voice Preview Button
            Button(
                onClick = {
                    if (isSpeaking) {
                        onStopVoice()
                    } else {
                        if (sliderPitch != prefs.voicePitch || sliderSpeed != prefs.voiceSpeed) {
                            onChangePitchSpeed(sliderPitch, sliderSpeed)
                        }
                        if (sliderSoftness != prefs.voiceSoftness) {
                            onChangeSoftness(sliderSoftness)
                        }
                        onTestVoice(sliderPitch, sliderSpeed, sliderSoftness)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    contentColor = if (isSpeaking) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("test_voice_button")
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                BilingualText(
                    text = when {
                        isSpeaking && isBn -> "শোনা থামান"
                        isSpeaking -> "Stop Voice Preview"
                        isBn -> "এই কোমল কণ্ঠস্বরটি শুনুন"
                        else -> "Listen to This Soft Soul Voice"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun selectedColor(selected: Boolean): Boolean = selected

@Composable
fun EditProfileDialog(
    currentName: String,
    currentPhone: String,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var phone by remember { mutableStateOf(currentPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BilingualText(
                text = if (isBn) "প্রোফাইল তথ্য পরিবর্তন" else "Edit Profile",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        BilingualText(
                            text = if (isBn) "আপনার নাম" else "Your Name",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = {
                        BilingualText(
                            text = if (isBn) "ফোন নাম্বার" else "Phone Number",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), phone.trim()) },
                enabled = name.trim().length >= 2 && phone.count(Char::isDigit) >= 6
            ) {
                Text(if (isBn) "সেভ করুন" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun ClearHistoryConfirmDialog(
    isBn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BilingualText(
                text = if (isBn) "সব কথাবার্তা মুছে ফেলবেন?" else "Clear Conversation History?",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            BilingualText(
                text = if (isBn) {
                    "আগের সব কথোপকথন মুছে যাবে, তবে আপনার ডেইলি নোট ও রুটিনগুলো সুরক্ষিত থাকবে।"
                } else {
                    "All past chat messages will be cleared, while your daily notes and routines stay safe."
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(if (isBn) "হ্যাঁ, মুছুন" else "Clear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "থাক" else "Cancel")
            }
        }
    )
}
