package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ChatMessage
import com.example.model.CompanionActivityState
import com.example.model.DailyNoteItem
import com.example.model.LanguageMode
import com.example.model.UserEmotion
import com.example.ui.StonicViewModel
import com.example.ui.components.BilingualText
import com.example.ui.components.FirebaseSampleNoticeBanner
import com.example.ui.components.StonicCharacterStage
import com.example.ui.theme.AuroraGreen
import com.example.ui.theme.LocalStonicColors
import java.util.Locale

@Composable
fun CompanionScreen(
    viewModel: StonicViewModel,
    onOpenNotes: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val dailyNotes by viewModel.dailyNotes.collectAsStateWithLifecycle()
    val input by viewModel.chatInput.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val activityState by viewModel.activityState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val currentEmotion by viewModel.currentEmotion.collectAsStateWithLifecycle()

    val pendingNotes = dailyNotes.filter { !it.isCompleted }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            viewModel.startDirectCall()
        }
    }

    val handleDirectCallToggle = {
        if (liveVoiceState.isCallActive) {
            viewModel.endDirectCall()
        } else {
            val needed = mutableListOf<String>()
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                needed += Manifest.permission.RECORD_AUDIO
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                needed += Manifest.permission.POST_NOTIFICATIONS
            }
            if (needed.isEmpty()) {
                viewModel.startDirectCall()
            } else {
                permissionsLauncher.launch(needed.toTypedArray())
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompanionHeader(
                        userName = prefs.userName,
                        userPhone = prefs.userPhone,
                        activityState = activityState,
                        currentEmotion = currentEmotion,
                        isDarkMode = prefs.isDarkMode,
                        languageMode = prefs.languageMode,
                        autoSpeak = prefs.autoSpeakReplies,
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onCycleLanguage = {
                            val next = when (prefs.languageMode) {
                                LanguageMode.BENGALI -> LanguageMode.ENGLISH
                                LanguageMode.ENGLISH -> LanguageMode.AUTO
                                LanguageMode.AUTO -> LanguageMode.BENGALI
                            }
                            viewModel.setLanguageMode(next)
                        },
                        onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                        onOpenSettings = onOpenSettings
                    )
                    StonicCharacterStage(
                        activityState = activityState,
                        rmsLevel = rmsLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    DirectCallControlBar(
                        isCallActive = liveVoiceState.isCallActive,
                        callSeconds = liveVoiceState.callDurationSeconds,
                        activityState = activityState,
                        languageMode = prefs.languageMode,
                        onToggleCall = handleDirectCallToggle
                    )
                    if (!viewModel.isFirebaseConnected) {
                        FirebaseSampleNoticeBanner(compact = true)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pendingNotes.isNotEmpty()) {
                        UpcomingRoutineBanner(
                            nextNote = pendingNotes.first(),
                            totalPending = pendingNotes.size,
                            languageMode = prefs.languageMode,
                            onClick = onOpenNotes
                        )
                    }
                    HistorySectionHeader(languageMode = prefs.languageMode)
                    ChatConversationSection(
                        messages = messages,
                        languageMode = prefs.languageMode,
                        input = input,
                        isListening = isListening,
                        partialTranscript = partialTranscript,
                        isSpeaking = isSpeaking,
                        errorText = chatError ?: voiceError ?: liveVoiceState.errorMessage,
                        onDismissError = {
                            viewModel.clearChatError()
                            viewModel.clearVoiceError()
                        },
                        onInputChange = viewModel::updateChatInput,
                        onSend = { viewModel.sendChatMessage() },
                        onSpeakMessage = viewModel::speakMessage,
                        onStopSpeaking = viewModel::stopSpeaking,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                CompanionHeader(
                    userName = prefs.userName,
                    userPhone = prefs.userPhone,
                    activityState = activityState,
                    currentEmotion = currentEmotion,
                    isDarkMode = prefs.isDarkMode,
                    languageMode = prefs.languageMode,
                    autoSpeak = prefs.autoSpeakReplies,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onCycleLanguage = {
                        val next = when (prefs.languageMode) {
                            LanguageMode.BENGALI -> LanguageMode.ENGLISH
                            LanguageMode.ENGLISH -> LanguageMode.AUTO
                            LanguageMode.AUTO -> LanguageMode.BENGALI
                        }
                        viewModel.setLanguageMode(next)
                    },
                    onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                    onOpenSettings = onOpenSettings
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Preserved Stonic character: serene when idle, gentle micro-motion only when speaking
                StonicCharacterStage(
                    activityState = activityState,
                    rmsLevel = rmsLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                DirectCallControlBar(
                    isCallActive = liveVoiceState.isCallActive,
                    callSeconds = liveVoiceState.callDurationSeconds,
                    activityState = activityState,
                    languageMode = prefs.languageMode,
                    onToggleCall = handleDirectCallToggle
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (!viewModel.isFirebaseConnected) {
                    FirebaseSampleNoticeBanner(compact = true)
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (pendingNotes.isNotEmpty()) {
                    UpcomingRoutineBanner(
                        nextNote = pendingNotes.first(),
                        totalPending = pendingNotes.size,
                        languageMode = prefs.languageMode,
                        onClick = onOpenNotes
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                HistorySectionHeader(languageMode = prefs.languageMode)

                Spacer(modifier = Modifier.height(4.dp))

                ChatConversationSection(
                    messages = messages,
                    languageMode = prefs.languageMode,
                    input = input,
                    isListening = isListening,
                    partialTranscript = partialTranscript,
                    isSpeaking = isSpeaking,
                    errorText = chatError ?: voiceError ?: liveVoiceState.errorMessage,
                    onDismissError = {
                        viewModel.clearChatError()
                        viewModel.clearVoiceError()
                    },
                    onInputChange = viewModel::updateChatInput,
                    onSend = { viewModel.sendChatMessage() },
                    onSpeakMessage = viewModel::speakMessage,
                    onStopSpeaking = viewModel::stopSpeaking,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HistorySectionHeader(languageMode: LanguageMode) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        BilingualText(
            text = if (languageMode == LanguageMode.ENGLISH) {
                "Conversation History"
            } else {
                "কথাবার্তার হিস্ট্রি"
            },
            style = MaterialTheme.typography.labelLarge.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
private fun UpcomingRoutineBanner(
    nextNote: DailyNoteItem,
    totalPending: Int,
    languageMode: LanguageMode,
    onClick: () -> Unit
) {
    val stonicColors = LocalStonicColors.current
    val timeLabel = if (nextNote.scheduledHour != null && nextNote.scheduledMinute != null) {
        val amPm = if (nextNote.scheduledHour >= 12) "PM" else "AM"
        val h12 = if (nextNote.scheduledHour % 12 == 0) 12 else nextNote.scheduledHour % 12
        String.format(Locale.US, " • %d:%02d %s", h12, nextNote.scheduledMinute, amPm)
    } else ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("upcoming_routine_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${nextNote.content}$timeLabel",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (languageMode == LanguageMode.ENGLISH) "$totalPending notes" else "${totalPending}টি নোট",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DirectCallControlBar(
    isCallActive: Boolean,
    callSeconds: Int,
    activityState: CompanionActivityState,
    languageMode: LanguageMode,
    onToggleCall: () -> Unit
) {
    val mins = callSeconds / 60
    val secs = callSeconds % 60
    val formattedTimer = String.format(Locale.US, "%02d:%02d", mins, secs)

    if (isCallActive) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AuroraGreen.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AuroraGreen.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AuroraGreen)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        BilingualText(
                            text = when (activityState) {
                                CompanionActivityState.LISTENING -> "মনোযোগ দিয়ে শুনছি… ($formattedTimer)"
                                CompanionActivityState.SPEAKING -> "স্টোনিকএআই কথা বলছে… ($formattedTimer)"
                                CompanionActivityState.THINKING -> "ভাবছি… ($formattedTimer)"
                                CompanionActivityState.IDLE -> "কল চালু আছে ($formattedTimer)"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Text(
                            text = if (languageMode == LanguageMode.ENGLISH) {
                                "Active even when screen is off"
                            } else {
                                "ফোন বন্ধ থাকলেও শুনতে ও কথা বলতে পারবে"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onToggleCall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("direct_end_call_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    BilingualText(
                        text = if (languageMode == LanguageMode.ENGLISH) {
                            stringResource(R.string.call_end_en)
                        } else {
                            stringResource(R.string.call_end_bn)
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    } else {
        Button(
            onClick = onToggleCall,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("direct_start_call_button")
        ) {
            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            BilingualText(
                text = if (languageMode == LanguageMode.ENGLISH) {
                    stringResource(R.string.call_start_en)
                } else {
                    stringResource(R.string.call_start_bn)
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CompanionHeader(
    userName: String,
    userPhone: String,
    activityState: CompanionActivityState,
    currentEmotion: UserEmotion,
    isDarkMode: Boolean,
    languageMode: LanguageMode,
    autoSpeak: Boolean,
    onToggleDarkMode: () -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val stonicColors = LocalStonicColors.current
    val baseStatusText = when (activityState) {
        CompanionActivityState.IDLE -> stringResource(R.string.status_idle)
        CompanionActivityState.LISTENING -> stringResource(R.string.status_listening)
        CompanionActivityState.THINKING -> stringResource(R.string.status_thinking)
        CompanionActivityState.SPEAKING -> stringResource(R.string.status_speaking)
    }
    val emotionSuffix = if (currentEmotion != UserEmotion.NEUTRAL) {
        val label = if (languageMode == LanguageMode.ENGLISH) currentEmotion.labelEn else currentEmotion.labelBn
        " • $label"
    } else if (userPhone.isNotBlank()) {
        " • $userPhone"
    } else {
        ""
    }
    val statusText = "$baseStatusText$emotionSuffix"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (userName.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        BilingualText(
                            text = userName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(stonicColors.cyanPulse)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCycleLanguage)
                    .testTag("language_cycle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (languageMode) {
                            LanguageMode.AUTO -> "বাং/EN"
                            LanguageMode.ENGLISH -> "EN"
                            LanguageMode.BENGALI -> "বাংলা"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            IconButton(
                onClick = onToggleAutoSpeak,
                modifier = Modifier.testTag("toggle_tts_button")
            ) {
                Icon(
                    imageVector = if (autoSpeak) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = stringResource(R.string.toggle_tts_cd),
                    tint = if (autoSpeak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onToggleDarkMode,
                modifier = Modifier.testTag("toggle_theme_button")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.toggle_theme_cd),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.open_settings_cd),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ChatConversationSection(
    messages: List<ChatMessage>,
    languageMode: LanguageMode,
    input: String,
    isListening: Boolean,
    partialTranscript: String,
    isSpeaking: Boolean,
    errorText: String?,
    onDismissError: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val stonicColors = LocalStonicColors.current

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = messages,
                key = { if (it.id == -1L) "streaming" else "${it.id}_${it.timestampMillis}" }
            ) { message ->
                ChatBubbleItem(
                    message = message,
                    isSpeaking = isSpeaking,
                    onSpeak = { onSpeakMessage(message.text) },
                    onStopSpeaking = onStopSpeaking
                )
            }
        }

        AnimatedVisibility(visible = isListening || partialTranscript.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BilingualText(
                        text = partialTranscript.ifBlank { stringResource(R.string.voice_listening_now) },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        AnimatedVisibility(visible = errorText != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clickable(onClick = onDismissError)
            ) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = {
                    BilingualText(
                        text = if (languageMode == LanguageMode.ENGLISH) {
                            stringResource(R.string.chat_input_hint_en)
                        } else {
                            stringResource(R.string.chat_input_hint_bn)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = stonicColors.subtleBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )

            FilledIconButton(
                onClick = onSend,
                enabled = input.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.send_message_cd)
                )
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    val stonicColors = LocalStonicColors.current
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val bubbleColor = if (message.isUser) stonicColors.userBubble else stonicColors.assistantBubble
    val textColor = if (message.isUser) stonicColors.onUserBubble else stonicColors.onAssistantBubble
    val bubbleShape = if (message.isUser) {
        RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
    } else {
        RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(bubbleShape)
                .background(bubbleColor)
                .border(1.dp, stonicColors.subtleBorder.copy(alpha = if (message.isUser) 0.25f else 0.85f), bubbleShape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BilingualText(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(color = textColor)
                )

                if (!message.isUser && !message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (message.isSampleResponse) {
                            Text(
                                text = "StonicAI • Sample",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = stonicColors.noticeContent
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f, fill = false))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { if (isSpeaking) onStopSpeaking() else onSpeak() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isSpeaking) "Stop" else "Listen",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
