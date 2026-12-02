package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DailyNoteItem
import com.example.model.LanguageMode
import com.example.ui.StonicViewModel
import com.example.ui.components.BilingualText
import com.example.ui.theme.AuroraGreen
import com.example.ui.theme.LocalStonicColors
import java.util.Locale

@Composable
fun NotesRoutinesScreen(
    viewModel: StonicViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val notes by viewModel.dailyNotes.collectAsStateWithLifecycle()
    val stonicColors = LocalStonicColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Note/alarm is saved either way; notification displays if granted */ }

    val requestNotificationIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (showAddDialog) {
        AddDailyNoteRoutineDialog(
            languageMode = prefs.languageMode,
            onDismiss = { showAddDialog = false },
            onSave = { content, hour, minute, isRoutine ->
                if (isRoutine && hour != null) {
                    requestNotificationIfNeeded()
                }
                viewModel.addManualNoteOrRoutine(content, hour, minute, isRoutine)
                showAddDialog = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BilingualText(
                    text = if (prefs.languageMode == LanguageMode.ENGLISH) {
                        "Daily Notes & Routines"
                    } else {
                        "ডেইলি নোট ও রুটিন"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                BilingualText(
                    text = if (prefs.languageMode == LanguageMode.ENGLISH) {
                        "Reminds you on time even when your phone is locked"
                    } else {
                        "ফোন বন্ধ থাকলেও সময়মতো আপনাকে মনে করিয়ে দেবে"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("add_note_routine_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                BilingualText(
                    text = if (prefs.languageMode == LanguageMode.ENGLISH) "Add" else "যোগ করুন",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        BilingualText(
                            text = if (prefs.languageMode == LanguageMode.ENGLISH) {
                                "No daily notes or routines yet.\nTell My Stonic anytime or tap Add to schedule a reminder."
                            } else {
                                "এখনো কোনো ডেইলি নোট বা রুটিন নেই।\nকথা বলার সময় বলুন অথবা উপরের যোগ করুন বাটনে চাপ দিন।"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, stonicColors.subtleBorder, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.toggleNoteCompleted(note) }) {
                                Icon(
                                    imageVector = if (note.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle completed",
                                    tint = if (note.isCompleted) AuroraGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                BilingualText(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (note.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val subtitle = if (note.scheduledHour != null && note.scheduledMinute != null) {
                                    val amPm = if (note.scheduledHour >= 12) "PM" else "AM"
                                    val h12 = if (note.scheduledHour % 12 == 0) 12 else note.scheduledHour % 12
                                    String.format(Locale.US, "%s • %d:%02d %s", note.title, h12, note.scheduledMinute, amPm)
                                } else {
                                    note.title
                                }
                                BilingualText(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            if (note.scheduledHour != null) {
                                IconButton(
                                    onClick = {
                                        if (!note.isReminderEnabled) {
                                            requestNotificationIfNeeded()
                                        }
                                        viewModel.toggleNoteReminder(note)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (note.isReminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                        contentDescription = "Toggle reminder alarm",
                                        tint = if (note.isReminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(onClick = { viewModel.deleteNote(note) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete note",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddDailyNoteRoutineDialog(
    languageMode: LanguageMode,
    onDismiss: () -> Unit,
    onSave: (content: String, hour: Int?, minute: Int?, isRoutine: Boolean) -> Unit
) {
    var content by remember { mutableStateOf("") }
    var isRoutine by remember { mutableStateOf(true) }
    var hourText by remember { mutableStateOf("20") }
    var minuteText by remember { mutableStateOf("00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BilingualText(
                text = if (languageMode == LanguageMode.ENGLISH) "Add Note or Routine" else "নোট বা রুটিন যোগ করুন",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = {
                        BilingualText(
                            text = if (languageMode == LanguageMode.ENGLISH) "What should I remember?" else "কী মনে রাখতে হবে?",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isRoutine, onCheckedChange = { isRoutine = it })
                    BilingualText(
                        text = if (languageMode == LanguageMode.ENGLISH) {
                            "Remind me at a specific time (works when locked)"
                        } else {
                            "নির্দিষ্ট সময়ে মনে করিয়ে দাও (ফোন বন্ধ থাকলেও)"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (isRoutine) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minuteText,
                            onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                            label = { Text("Min (0-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = if (isRoutine) (hourText.toIntOrNull() ?: 20).coerceIn(0, 23) else null
                    val m = if (isRoutine) (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59) else null
                    onSave(content, h, m, isRoutine)
                },
                enabled = content.isNotBlank()
            ) {
                Text(if (languageMode == LanguageMode.ENGLISH) "Save" else "সেভ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (languageMode == LanguageMode.ENGLISH) "Cancel" else "বাতিল")
            }
        }
    )
}
