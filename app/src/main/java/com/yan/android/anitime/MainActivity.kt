package com.yan.android.anitime

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Wearable
import com.yan.android.anitime.data.SettingsRepository
import com.yan.android.anitime.proxy.PhoneProxyState
import com.yan.android.anitime.ui.AniTimeScreen
import com.yan.android.anitime.ui.theme.AniTimeTheme
import com.yan.android.anitime.widget.AniTimeWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        SettingsRepository.load(this)

        setContent {
            val settings by SettingsRepository.settings.collectAsState()
            AniTimeTheme(accentColor = ComposeColor(settings.theme.accentColorHex)) {
                val proxySnapshot by PhoneProxyState.snapshot.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val lifecycleOwner = LocalLifecycleOwner.current

                var isIgnoringBattery by remember { mutableStateOf(checkIgnoringBattery()) }
                var canExactAlarms by remember { mutableStateOf(checkExactAlarms()) }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            isIgnoringBattery = checkIgnoringBattery()
                            canExactAlarms = checkExactAlarms()
                            AniTimeWidgetProvider.updateAllWidgets(this@MainActivity)
                            scope.launch { refreshConnectedWatch() }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                AniTimeScreen(
                    settings = settings,
                    proxySnapshot = proxySnapshot,
                    isIgnoringBatteryOptimizations = isIgnoringBattery,
                    canScheduleExactAlarms = canExactAlarms,
                    snackbarHostState = snackbarHostState,
                    onSelectTheme = { theme ->
                        SettingsRepository.setTheme(this, theme)
                    },
                    onToggle24Hour = { enabled ->
                        SettingsRepository.set24Hour(this, enabled)
                    },
                    onToggleLeadingZero = { enabled ->
                        SettingsRepository.setLeadingZero(this, enabled)
                    },
                    onChangeTransparency = { transparency ->
                        SettingsRepository.setWidgetTransparency(this, transparency, updateWidget = false)
                    },
                    onChangeTransparencyFinished = {
                        AniTimeWidgetProvider.updateAllWidgets(this)
                    },
                    onSelectSpeed = { speed ->
                        SettingsRepository.setAnimationSpeed(this, speed)
                    },
                    onToggleProxy = { enabled ->
                        SettingsRepository.setProxyEnabled(this, enabled)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (enabled) "Bluetooth-прокси включён" else "Bluetooth-прокси отключён"
                            )
                        }
                    },
                    onSaveProxyPort = { port ->
                        SettingsRepository.setProxyPort(this, port)
                        scope.launch {
                            snackbarHostState.showSnackbar("Порт VPN-прокси сохранён: 127.0.0.1:$port")
                        }
                    },
                    onRefreshWatchNode = {
                        scope.launch { refreshConnectedWatch() }
                    },
                    onPinWidgetClick = {
                        val message = requestPinWidget()
                        scope.launch {
                            snackbarHostState.showSnackbar(message)
                        }
                    },
                    onRequestBatteryOptimizationClick = {
                        requestBatteryExemption()
                    },
                    onRequestExactAlarmClick = {
                        requestExactAlarmPermission()
                    }
                )
            }
        }
    }

    private suspend fun refreshConnectedWatch() {
        val watchName = withContext(Dispatchers.IO) {
            runCatching {
                val nodes = Tasks.await(
                    Wearable.getNodeClient(this@MainActivity).connectedNodes,
                    3,
                    TimeUnit.SECONDS
                )
                (nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull())?.displayName
            }.getOrNull()
        }
        PhoneProxyState.setConnectedWatchName(watchName)
    }

    private fun checkIgnoringBattery(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun checkExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return true
        return am.canScheduleExactAlarms()
    }

    private fun requestPinWidget(): String {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            return "Ваш лаунчер не поддерживает авто-добавление. Добавьте виджет NekoClock через меню виджетов."
        }
        val provider = ComponentName(this, AniTimeWidgetProvider::class.java)
        val callbackIntent = Intent(this, AniTimeWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val successCallback = PendingIntent.getBroadcast(
            this,
            2001,
            callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val requested = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
        return if (requested) {
            "Подтвердите добавление виджета в системном окне"
        } else {
            "Не удалось открыть окно добавления виджета"
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryExemption() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}
