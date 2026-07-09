package com.example.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class BackgroundVoiceService : Service() {
    private val TAG = "BackgroundVoiceService"
    private val CHANNEL_ID = "aymc_voice_channel"
    private val NOTIFICATION_ID = 2026

    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        var isServiceRunning = false
            private set
        var activeRoomName = "None"
            private set
    }

    override fun onCreate() {
        super.onCreate()
        isServiceRunning = true
        createNotificationChannel()

        // Acquire partial WakeLock to keep audio threads running smoothly with low-latency when screen is off
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AYMC:VoiceServiceWakeLock").apply {
                acquire(10 * 60 * 1000L /* 10 minutes max or persistent depending on connection */)
            }
        } catch (e: Exception) {
            // Safe fallback if permission is restricted
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val roomName = intent?.getStringExtra("ROOM_NAME") ?: "Active Voice Channel"
        activeRoomName = roomName

        if (action == "STOP_SERVICE") {
            stopForegroundService()
            return START_NOT_STICKY
        }

        startForegroundNotification(roomName)
        return START_STICKY
    }

    private fun startForegroundNotification(roomName: String) {
        val notificationIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val leaveIntent = Intent(this, BackgroundVoiceService::class.java).apply {
            action = "STOP_SERVICE"
        }
        val leavePendingIntent = PendingIntent.getService(
            this, 1, leaveIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AYMC Voice • Active")
            .setContentText("Room: $roomName")
            .setSmallIcon(android.R.drawable.presence_audio_busy)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Leave Room", leavePendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundService() {
        isServiceRunning = false
        stopForeground(true)
        stopSelf()

        // Notify app components to clear active connection state
        val intent = Intent("AYMC_ROOM_DISCONNECTED")
        sendBroadcast(intent)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AYMC Active Voice Channels",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the active voice room and provides quick controls."
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            // Ignored
        }
        wakeLock = null
        isServiceRunning = false
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
