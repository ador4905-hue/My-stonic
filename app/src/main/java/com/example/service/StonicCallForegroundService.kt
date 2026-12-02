package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Keeps My Stonic's voice conversation active even when the phone screen is turned off
 * or the app is in the background.
 */
class StonicCallForegroundService : Service() {

    companion object {
        private const val TAG = "StonicCallFGS"
        const val CHANNEL_CALL = "stonic_active_call"
        const val NOTIFICATION_ID = 4102
        const val ACTION_START_CALL = "com.example.action.START_CALL"
        const val ACTION_END_CALL = "com.example.action.END_CALL"
        private const val EXTRA_USER_NAME = "extra_user_name"
        private const val WAKE_LOCK_CHUNK_MS = 50L * 60L * 1000L
        private const val WAKE_LOCK_RENEW_MS = 45L * 60L * 1000L

        var onExternalEndCallRequested: (() -> Unit)? = null

        fun start(context: Context, userName: String) {
            val intent = Intent(context, StonicCallForegroundService::class.java).apply {
                action = ACTION_START_CALL
                putExtra(EXTRA_USER_NAME, userName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, StonicCallForegroundService::class.java))
            }
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private val renewHandler = Handler(Looper.getMainLooper())
    private val renewWakeLockRunnable = object : Runnable {
        override fun run() {
            acquireOrRenewWakeLock()
            renewHandler.postDelayed(this, WAKE_LOCK_RENEW_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_END_CALL) {
            onExternalEndCallRequested?.invoke()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureCallChannel()
        val userName = intent?.getStringExtra(EXTRA_USER_NAME).orEmpty()
        val notification = buildCallNotification(userName)

        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val startedForeground = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val fgsType = if (hasMicPermission) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                }
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    fgsType
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.onFailure { err ->
            Log.e(TAG, "Unable to enter foreground call service safely", err)
            stopSelf()
        }.getOrDefault(false)

        if (!startedForeground) {
            return START_NOT_STICKY
        }

        renewHandler.removeCallbacks(renewWakeLockRunnable)
        acquireOrRenewWakeLock()
        renewHandler.postDelayed(renewWakeLockRunnable, WAKE_LOCK_RENEW_MS)
        return START_NOT_STICKY
    }

    private fun acquireOrRenewWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val current = wakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyStonic::CallWakeLock").apply {
            setReferenceCounted(false)
        }.also { wakeLock = it }

        runCatching {
            current.acquire(WAKE_LOCK_CHUNK_MS)
        }.onFailure { err ->
            Log.w(TAG, "WakeLock acquire failed", err)
        }
    }

    private fun ensureCallChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_CALL) == null) {
                val channel = NotificationChannel(
                    CHANNEL_CALL,
                    "My Stonic Voice Call",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps My Stonic voice companion ready while your screen is off."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildCallNotification(userName: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endCallIntent = Intent(this, StonicCallForegroundService::class.java).apply {
            action = ACTION_END_CALL
        }
        val endPending = PendingIntent.getService(
            this,
            2,
            endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (userName.isNotBlank()) "My Stonic • $userName" else "My Stonic Voice Call"
        return NotificationCompat.Builder(this, CHANNEL_CALL)
            .setSmallIcon(R.drawable.ic_stonic_icon)
            .setContentTitle(title)
            .setContentText("স্ক্রিন বন্ধ থাকলেও শুনছি • সরাসরি কথা বলুন")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "কল কাটুন / End Call", endPending)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        renewHandler.removeCallbacks(renewWakeLockRunnable)
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }
}
