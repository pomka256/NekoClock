package com.yan.android.anitime.data

import android.content.Context
import android.content.SharedPreferences
import com.yan.android.anitime.widget.AniTimeWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AniTimeSettings(
    val theme: CharacterTheme = CharacterTheme.NEKO_ORIGINAL,
    val is24Hour: Boolean = true,
    val showLeadingZero: Boolean = true,
    /** 0f = 0% transparency (solid opaque), 1f = 100% transparency (fully invisible). */
    val bgTransparency: Float = 0.28f,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val proxyEnabled: Boolean = true,
    val proxyPort: Int = SettingsRepository.DEFAULT_PROXY_PORT
)

object SettingsRepository {
    const val DEFAULT_PROXY_PORT = 10809

    private const val PREFS_NAME = "anitime_prefs"
    private const val KEY_THEME = "theme_id"
    private const val KEY_24_HOUR = "is_24_hour"
    private const val KEY_LEADING_ZERO = "show_leading_zero"
    private const val KEY_WIDGET_TRANSPARENCY = "widget_transparency"
    private const val KEY_LEGACY_OPACITY = "widget_opacity"
    private const val KEY_ANIMATION_SPEED = "animation_speed"
    private const val KEY_PROXY_ENABLED = "wear_proxy_enabled"
    private const val KEY_PROXY_PORT = "wear_proxy_port"

    private val _settings = MutableStateFlow(AniTimeSettings())
    val settings: StateFlow<AniTimeSettings> = _settings.asStateFlow()

    @Volatile
    private var initialized = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): AniTimeSettings {
        val p = prefs(context)
        val transparency = when {
            p.contains(KEY_WIDGET_TRANSPARENCY) -> p.getFloat(KEY_WIDGET_TRANSPARENCY, 0.28f)
            p.contains(KEY_LEGACY_OPACITY) -> 1f - p.getFloat(KEY_LEGACY_OPACITY, 0.72f)
            else -> 0.28f
        }.coerceIn(0f, 1f)

        val loaded = AniTimeSettings(
            theme = CharacterTheme.fromId(p.getString(KEY_THEME, CharacterTheme.NEKO_ORIGINAL.id)),
            is24Hour = p.getBoolean(KEY_24_HOUR, true),
            showLeadingZero = p.getBoolean(KEY_LEADING_ZERO, true),
            bgTransparency = transparency,
            animationSpeed = AnimationSpeed.fromId(
                p.getString(KEY_ANIMATION_SPEED, AnimationSpeed.NORMAL.id)
            ),
            proxyEnabled = p.getBoolean(KEY_PROXY_ENABLED, true),
            proxyPort = p.getInt(KEY_PROXY_PORT, DEFAULT_PROXY_PORT).coerceIn(1, 65535)
        )
        _settings.value = loaded
        initialized = true
        return loaded
    }

    fun getCurrent(context: Context): AniTimeSettings {
        return if (initialized) _settings.value else load(context)
    }

    fun setTheme(context: Context, theme: CharacterTheme) {
        update(context, updateWidget = true) { it.copy(theme = theme) }
    }

    fun set24Hour(context: Context, is24Hour: Boolean) {
        update(context, updateWidget = true) { it.copy(is24Hour = is24Hour) }
    }

    fun setLeadingZero(context: Context, showLeadingZero: Boolean) {
        update(context, updateWidget = true) { it.copy(showLeadingZero = showLeadingZero) }
    }

    fun setWidgetTransparency(context: Context, transparency: Float, updateWidget: Boolean = true) {
        update(context, updateWidget = updateWidget) {
            it.copy(bgTransparency = transparency.coerceIn(0f, 1f))
        }
    }

    fun setAnimationSpeed(context: Context, speed: AnimationSpeed) {
        update(context, updateWidget = true) { it.copy(animationSpeed = speed) }
    }

    fun setProxyEnabled(context: Context, enabled: Boolean) {
        update(context, updateWidget = false) { it.copy(proxyEnabled = enabled) }
    }

    fun setProxyPort(context: Context, port: Int) {
        val validPort = port.coerceIn(1, 65535)
        update(context, updateWidget = false) { it.copy(proxyPort = validPort) }
    }

    private inline fun update(
        context: Context,
        updateWidget: Boolean,
        transform: (AniTimeSettings) -> AniTimeSettings
    ) {
        val appContext = context.applicationContext
        val current = getCurrent(appContext)
        val updated = transform(current)
        _settings.value = updated
        prefs(appContext).edit()
            .putString(KEY_THEME, updated.theme.id)
            .putBoolean(KEY_24_HOUR, updated.is24Hour)
            .putBoolean(KEY_LEADING_ZERO, updated.showLeadingZero)
            .putFloat(KEY_WIDGET_TRANSPARENCY, updated.bgTransparency)
            .remove(KEY_LEGACY_OPACITY)
            .putString(KEY_ANIMATION_SPEED, updated.animationSpeed.id)
            .putBoolean(KEY_PROXY_ENABLED, updated.proxyEnabled)
            .putInt(KEY_PROXY_PORT, updated.proxyPort)
            .apply()
        if (updateWidget) {
            AniTimeWidgetProvider.updateAllWidgets(appContext)
        }
    }
}
