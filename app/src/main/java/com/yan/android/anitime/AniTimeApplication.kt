package com.yan.android.anitime

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.yan.android.anitime.data.SettingsRepository
import com.yan.android.anitime.widget.AniTimeWidgetProvider

class AniTimeApplication : Application() {

    private val clockBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_USER_PRESENT,
                Intent.ACTION_SCREEN_ON -> {
                    AniTimeWidgetProvider.updateAllWidgets(context)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        SettingsRepository.load(this)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(
            this,
            clockBroadcastReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        AniTimeWidgetProvider.updateAllWidgets(this)
    }
}
