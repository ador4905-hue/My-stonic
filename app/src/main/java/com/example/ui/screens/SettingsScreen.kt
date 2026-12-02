package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ComfortStyle
import com.example.model.LanguageMode
import com.example.ui.StonicViewModel
import com.example.ui.components.BilingualText
import com.example.ui.components.FirebaseSampleNoticeBanner
import com.example.ui.theme.LocalStonicColors

@Composable
fun SettingsScreen(
    viewModel: StonicViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val voiceEngineStatus by viewModel.voiceEngineStatus.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val stonicColors = LocalStonicColors.current
    val isBn = prefs.languageMode != LanguageMode.ENGLISH

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var notificationStatusHint by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val sent = viewModel.sendTestRoutineNotification()
            notificationStatusHint = if (sent) {
                if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে।" else "Test reminder notification sent."
            } else null
        } else {
            notificationStatusHint = if (isBn) {
                "নোটিফিকেশন পারমিশন না থাকায় রিমাইন্ডার দেখানো যাচ্ছে না।"
            } else {
                "Notification permission is required to display routine reminders."
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = prefs.userName,
            currentPhone = prefs.userPhone,
            isBn = isBn,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, phone ->
                viewModel.updateProfile(name, phone)
                showEditProfileDialog = false
            }
        )
    }

    if (showClearConfirmDialog) {
        ClearHistoryConfirmDialog(
            isBn = isBn,
            onDismiss = { showClearConfirmDialog = false },
            onConfirm = {
                viewModel.clearChatHistory()
                showClearConfirmDialog = false
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        BilingualText(
            text = if (isBn) "StonicAI সেটিংস ও কণ্ঠস্বর" else "StonicAI Settings & Voice",
            style = MaterialTheme.typography.headlineSmall.copy(
                color = MaterialTheme.colorScheme.onBackground
            )
        )

        // 1. Slender, Soft Female Soul Voice Card
        VoiceSoulSettingsCard(
            prefs = prefs,
            availableVoices = availableVoices,
            voiceEngineStatus = voiceEngineStatus,
            isSpeaking = isSpeaking,
            isBn = isBn,
            onSelectPreset = viewModel::setVoiceTonePreset,
            onChangePitchSpeed = viewModel::setCustomVoiceTone,
            onChangeSoftness = viewModel::setVoiceSoftness,
            onToggleSoftPauses = viewModel::setSoftPausesEnabled,
            onToggleEmotionAdaptive = viewModel::setEmotionAdaptiveVoice,
            onTestEmotion = viewModel::testEmotionVoice,
            onSelectPreferredVoice = viewModel::setPreferredVoiceId,
            onRefreshVoices = viewModel::refreshDeviceVoices,
            onTestVoice = { pitch, speed, softness ->
                viewModel.testVoiceSample(pitch, speed, softness)
            },
            onStopVoice = viewModel::stopSpeaking
        )

        // 2. Companion Personality & Background Call Card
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
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        BilingualText(
                            text = if (isBn) "কথাবার্তা ও সান্ত্বনার ধরন" else "Companion & Comfort Style",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        BilingualText(
                            text = if (isBn) "কীভাবে আপনার সাথে কথা বলবে ও সাহায্য করবে" else "How StonicAI speaks and cares for you",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                ComfortStyle.entries.forEach { style ->
                    val selected = prefs.comfortStyle == style
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else stonicColors.subtleBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { viewModel.setComfortStyle(style) }
                            .testTag("comfort_style_${style.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            BilingualText(
                                text = if (isBn) style.titleBn else style.titleEn,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            BilingualText(
                                text = style.subtitleBn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    title = if (isBn) "অটোমেটিক কণ্ঠে উত্তর" else "Auto Voice Read-Aloud",
                    subtitle = if (isBn) "প্রতিটি উত্তর নিজে থেকেই কোমল কণ্ঠে শোনাবে" else "Speak replies aloud automatically",
                    checked = prefs.autoSpeakReplies,
                    onCheckedChange = { viewModel.toggleAutoSpeak() },
                    testTag = "settings_auto_speak_switch"
                )

                SettingsSwitchRow(
                    title = if (isBn) "কথা থেকে অটো নোট ও রুটিন" else "Auto-Save Notes & Routines",
                    subtitle = if (isBn) "কথাবার্তায় সময়ের কথা বললেই রুটিন ও অ্যালার্ম সেভ করবে" else "Save detected routines & alarms from talks",
                    checked = prefs.autoSaveRoutines,
                    onCheckedChange = viewModel::setAutoSaveRoutines,
                    testTag = "settings_auto_save_notes_switch"
                )

                SettingsSwitchRow(
                    title = if (isBn) "ফোন বন্ধ থাকলেও কল চালু রাখা" else "Keep Call Active When Screen Off",
                    subtitle = if (isBn) "স্ক্রিন লক থাকলেও ব্যাকগ্রাউন্ডে শুনতে ও কথা বলতে পারবে" else "Continue direct voice calls while screen is locked",
                    checked = prefs.screenOffCallEnabled,
                    onCheckedChange = viewModel::setScreenOffCallEnabled,
                    testTag = "settings_screen_off_call_switch"
                )
            }
        }

        // 3. Routine & Alarm Settings Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    BilingualText(
                        text = if (isBn) "রুটিন ও রিমাইন্ডার অ্যালার্ম" else "Routine & Alarm Settings",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                SettingsSwitchRow(
                    title = if (isBn) "রিমাইন্ডারে ভাইব্রেশন" else "Reminder Vibration",
                    subtitle = if (isBn) "সময় হলে হালকা কম্পন দিয়ে মনে করিয়ে দেবে" else "Vibrate gently when a routine alarm triggers",
                    checked = prefs.routineVibrateEnabled,
                    onCheckedChange = viewModel::setRoutineVibrateEnabled,
                    testTag = "settings_routine_vibrate_switch"
                )

                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val sent = viewModel.sendTestRoutineNotification()
                            notificationStatusHint = if (sent) {
                                if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে।" else "Test reminder notification sent."
                            } else {
                                if (isBn) "নোটিফিকেশন চালু করা যায়নি।" else "Unable to display notification."
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("test_routine_notification_button")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    BilingualText(
                        text = if (isBn) "রিমাইন্ডার নোটিফিকেশন পরীক্ষা করুন" else "Test Routine Notification",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (notificationStatusHint != null) {
                    BilingualText(
                        text = notificationStatusHint.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // 4. Profile Card (Name + Phone Number + Edit + Logout)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        BilingualText(
                            text = prefs.userName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = prefs.userPhone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { showEditProfileDialog = true },
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isBn) "প্রোফাইল এডিট" else "Edit profile",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedButton(
                    onClick = viewModel::logout,
                    modifier = Modifier.testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "লগআউট" else "Logout")
                }
            }
        }

        // 5. Appearance & Language Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsSwitchRow(
                    title = if (isBn) "ডার্ক মোড (Dark Mode)" else "Dark Mode",
                    subtitle = if (isBn) "রাত বা দিনের চোখের আরাম অনুযায়ী থিম" else "Switch Midnight & Glacier themes",
                    checked = prefs.isDarkMode,
                    onCheckedChange = viewModel::setDarkMode,
                    testTag = "settings_dark_mode_switch"
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "কথোপকথনের ভাষা" else "Language",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageMode.entries.forEach { lang ->
                            val selected = prefs.languageMode == lang
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setLanguageMode(lang) }
                            ) {
                                BilingualText(
                                    text = lang.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!viewModel.isFirebaseConnected) {
            FirebaseSampleNoticeBanner(compact = false)
        }

        OutlinedButton(
            onClick = { showClearConfirmDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("clear_history_button")
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.clear_chat))
        }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            BilingualText(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            BilingualText(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
