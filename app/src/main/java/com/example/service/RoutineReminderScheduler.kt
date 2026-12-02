package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.StonicDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

object RoutineReminderScheduler {
    const val CHANNEL_REMINDERS = "stonic_routine_reminders"
    private const val TAG = "RoutineReminder"
    private const val EXTRA_NOTE_ID = "extra_note_id"
    private const val EXTRA_TITLE = "extra_title"
    private const val EXTRA_BODY = "extra_body"
    private const val EXTRA_VIBRATE = "extra_vibrate"
    private const val EXTRA_HOUR = "extra_hour"
    private const val EXTRA_MINUTE = "extra_minute"
    private const val EXTRA_IS_ROUTINE = "extra_is_routine"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_REMINDERS)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_REMINDERS,
                    "My Stonic Daily Routines & Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Reminds you of your scheduled routines and notes even when the screen is off."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun scheduleDailyRoutine(
        context: Context,
        noteId: Long,
        title: String,
        body: String,
        hour: Int,
        minute: Int,
        vibrate: Boolean = true,
        isRoutine: Boolean = true,
        forceNextDay: Boolean = false
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_VIBRATE, vibrate)
            putExtra(EXTRA_HOUR, safeHour)
            putExtra(EXTRA_MINUTE, safeMinute)
            putExtra(EXTRA_IS_ROUTINE, isRoutine)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            val useExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (useExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        }.onFailure { err ->
            Log.e(TAG, "Exact/idle alarm failed, falling back to setAndAllowWhileIdle", err)
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }.onFailure { fallbackErr ->
                Log.e(TAG, "Failed scheduling reminder", fallbackErr)
            }
        }
    }

    fun cancelReminder(context: Context, noteId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RoutineReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pendingIntent) }
    }

    suspend fun rescheduleAllActiveRoutines(context: Context) {
        val db = StonicDatabase.getInstance(context.applicationContext)
        val active = db.dailyNoteDao().getActiveScheduledNotes()
        active.forEach { entity ->
            val h = entity.scheduledHour ?: return@forEach
            val m = entity.scheduledMinute ?: return@forEach
            scheduleDailyRoutine(
                context = context.applicationContext,
                noteId = entity.id,
                title = "StonicAI • ${entity.title}",
                body = entity.content,
                hour = h,
                minute = m,
                vibrate = true,
                isRoutine = entity.isRoutine,
                forceNextDay = false
            )
        }
    }

    internal fun showReminderNotification(
        context: Context,
        noteId: Long,
        title: String,
        body: String,
        vibrate: Boolean = true
    ): Boolean {
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "POST_NOTIFICATIONS permission missing; cannot show notification")
            return false
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            noteId.toInt() + 10_000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stonic_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setContentIntent(openPending)

        if (!vibrate) {
            builder.setVibrate(longArrayOf(0L))
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return runCatching {
            manager.notify(noteId.toInt().coerceAtLeast(100), builder.build())
            true
        }.onFailure { err ->
            Log.e(TAG, "Failed posting notification", err)
        }.getOrDefault(false)
    }
}

class RoutineReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra("extra_note_id", -1L)
        val fallbackTitle = intent.getStringExtra("extra_title") ?: "StonicAI Reminder"
        val fallbackBody = intent.getStringExtra("extra_body") ?: "আপনার নির্ধারিত কাজের সময় হয়েছে।"
        val vibrate = intent.getBooleanExtra("extra_vibrate", true)
        val hour = intent.getIntExtra("extra_hour", -1)
        val minute = intent.getIntExtra("extra_minute", -1)
        val isRoutineExtra = intent.getBooleanExtra("extra_is_routine", true)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (noteId > 0L) {
                    val entity = StonicDatabase.getInstance(context.applicationContext)
                        .dailyNoteDao()
                        .getNoteById(noteId)
                    if (entity == null || !entity.isReminderEnabled || entity.isCompleted) {
                        return@launch
                    }
                    val title = "StonicAI • ${entity.title}"
                    RoutineReminderScheduler.showReminderNotification(
                        context = context.applicationContext,
                        noteId = noteId,
                        title = title,
                        body = entity.content,
                        vibrate = vibrate
                    )
                    val h = entity.scheduledHour ?: hour
                    val m = entity.scheduledMinute ?: minute
                    if (entity.isRoutine && h in 0..23 && m in 0..59) {
                        RoutineReminderScheduler.scheduleDailyRoutine(
                            context = context.applicationContext,
                            noteId = noteId,
                            title = title,
                            body = entity.content,
                            hour = h,
                            minute = m,
                            vibrate = vibrate,
                            isRoutine = true,
                            forceNextDay = true
                        )
                    }
                } else {
                    RoutineReminderScheduler.showReminderNotification(
                        context = context.applicationContext,
                        noteId = System.currentTimeMillis(),
                        title = fallbackTitle,
                        body = fallbackBody,
                        vibrate = vibrate
                    )
                    if (isRoutineExtra && hour in 0..23 && minute in 0..59) {
                        RoutineReminderScheduler.scheduleDailyRoutine(
                            context = context.applicationContext,
                            noteId = noteId,
                            title = fallbackTitle,
                            body = fallbackBody,
                            hour = hour,
                            minute = minute,
                            vibrate = vibrate,
                            isRoutine = true,
                            forceNextDay = true
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class RoutineBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                RoutineReminderScheduler.rescheduleAllActiveRoutines(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
