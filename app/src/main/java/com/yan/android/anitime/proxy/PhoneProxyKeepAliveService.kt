package com.yan.android.anitime.proxy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.yan.android.anitime.MainActivity
import com.yan.android.anitime.R
import com.yan.android.anitime.data.SettingsRepository

class PhoneProxyKeepAliveService : Service() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }
        startAsForeground()
        PhoneProxyState.setKeepAliveActive(true)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        PhoneProxyState.setKeepAliveActive(false)
        super.onDestroy()
    }

    private fun stopSelfCleanly() {
        PhoneProxyState.setKeepAliveActive(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Wear OS прокси-мост",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Активен только при передаче трафика с часов через VPN-прокси"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val port = SettingsRepository.getCurrent(this).proxyPort
        val openIntent = PendingIntent.getActivity(
            this,
            301,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("NekoClock Bluetooth-мост")
            .setContentText("Передача трафика часов → 127.0.0.1:$port")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openIntent)
            .build()
    }

    companion object {
        private const val TAG = "PhoneProxyKeepAlive"
        private const val CHANNEL_ID = "anitime_phone_proxy"
        private const val NOTIFICATION_ID = 4301
        private const val ACTION_START = "com.nekoclock.app.proxy.ACTION_START"
        private const val ACTION_STOP = "com.nekoclock.app.proxy.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, PhoneProxyKeepAliveService::class.java).apply {
                action = ACTION_START
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.w(TAG, "Foreground start deferred/skipped: ${e.message}")
            }
        }

        fun stop(context: Context) {
            if (!PhoneProxyState.snapshot.value.keepAliveActive) return
            val intent = Intent(context, PhoneProxyKeepAliveService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
