package com.yan.android.anitime.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.yan.android.anitime.MainActivity
import com.yan.android.anitime.R
import com.yan.android.anitime.data.AniTimeSettings
import com.yan.android.anitime.data.CharacterTheme
import com.yan.android.anitime.data.SettingsRepository
import com.yan.android.anitime.data.ThemeSprites
import com.yan.android.anitime.data.TimeFormatter
import kotlin.math.roundToInt

class AniTimeWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        updateAllWidgets(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val settings = SettingsRepository.getCurrent(context)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, settings))
        }
        if (appWidgetIds.isNotEmpty()) {
            ClockUpdateScheduler.scheduleNextMinute(context)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val settings = SettingsRepository.getCurrent(context)
        appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, settings))
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        ClockUpdateScheduler.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ClockUpdateScheduler.ACTION_MINUTE_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, AniTimeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) {
                ClockUpdateScheduler.cancel(appContext)
                return
            }
            val settings = SettingsRepository.getCurrent(appContext)
            val views = buildRemoteViews(appContext, settings)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
            ClockUpdateScheduler.scheduleNextMinute(appContext)
        }

        fun buildRemoteViews(context: Context, settings: AniTimeSettings): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_anitime)
            val digits = TimeFormatter.format(settings.is24Hour, settings.showLeadingZero)

            val bgAlpha = (1f - settings.bgTransparency).coerceIn(0f, 1f)
            val alphaInt = (bgAlpha * 255f).roundToInt().coerceIn(0, 255)
            if (alphaInt == 0) {
                views.setViewVisibility(R.id.widget_bg, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_bg, View.VISIBLE)
                views.setInt(R.id.widget_bg, "setImageAlpha", alphaInt)
            }

            if (digits.h1 == null) {
                views.removeAllViews(R.id.slot_h1)
                views.setViewVisibility(R.id.slot_h1, View.GONE)
            } else {
                views.setViewVisibility(R.id.slot_h1, View.VISIBLE)
                bindDigitSlot(
                    context = context,
                    parent = views,
                    slotId = R.id.slot_h1,
                    theme = settings.theme,
                    digit = digits.h1,
                    intervalMs = settings.animationSpeed.intervalMs
                )
            }

            bindDigitSlot(
                context = context,
                parent = views,
                slotId = R.id.slot_h2,
                theme = settings.theme,
                digit = digits.h2,
                intervalMs = settings.animationSpeed.intervalMs
            )
            bindDigitSlot(
                context = context,
                parent = views,
                slotId = R.id.slot_m1,
                theme = settings.theme,
                digit = digits.m1,
                intervalMs = settings.animationSpeed.intervalMs
            )
            bindDigitSlot(
                context = context,
                parent = views,
                slotId = R.id.slot_m2,
                theme = settings.theme,
                digit = digits.m2,
                intervalMs = settings.animationSpeed.intervalMs
            )

            views.setImageViewResource(R.id.colon_image, ThemeSprites.colonRes(settings.theme))

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val clickPendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)

            return views
        }

        private fun bindDigitSlot(
            context: Context,
            parent: RemoteViews,
            slotId: Int,
            theme: CharacterTheme,
            digit: Int,
            intervalMs: Int
        ) {
            parent.removeAllViews(slotId)
            val flipperLayout = ThemeSprites.widgetDigitLayout(theme, digit)
            val digitViews = RemoteViews(context.packageName, flipperLayout)
            digitViews.setInt(R.id.digit_flipper, "setFlipInterval", intervalMs)
            parent.addView(slotId, digitViews)
        }
    }
}
