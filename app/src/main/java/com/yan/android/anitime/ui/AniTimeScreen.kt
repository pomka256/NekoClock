package com.yan.android.anitime.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yan.android.anitime.data.AniTimeSettings
import com.yan.android.anitime.data.AnimationSpeed
import com.yan.android.anitime.data.CharacterTheme
import com.yan.android.anitime.data.ClockDigits
import com.yan.android.anitime.data.SettingsRepository
import com.yan.android.anitime.data.ThemeSprites
import com.yan.android.anitime.data.TimeFormatter
import com.yan.android.anitime.proxy.PhoneProxySnapshot
import com.yan.android.anitime.ui.components.AnimatedDigitSprite
import com.yan.android.anitime.ui.components.PixelDrawable
import com.yan.android.anitime.ui.theme.GraphiteBg
import com.yan.android.anitime.ui.theme.GraphiteStroke
import com.yan.android.anitime.ui.theme.GraphiteSurface
import com.yan.android.anitime.ui.theme.GraphiteSurfaceHigh
import com.yan.android.anitime.ui.theme.PreviewBackdrop
import com.yan.android.anitime.ui.theme.StatusError
import com.yan.android.anitime.ui.theme.StatusSuccess
import com.yan.android.anitime.ui.theme.TextPrimary
import com.yan.android.anitime.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val CardShape = RoundedCornerShape(14.dp)
private val InnerShape = RoundedCornerShape(12.dp)

@Composable
fun AniTimeScreen(
    settings: AniTimeSettings,
    proxySnapshot: PhoneProxySnapshot,
    isIgnoringBatteryOptimizations: Boolean,
    canScheduleExactAlarms: Boolean,
    snackbarHostState: SnackbarHostState,
    onSelectTheme: (CharacterTheme) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleLeadingZero: (Boolean) -> Unit,
    onChangeTransparency: (Float) -> Unit,
    onChangeTransparencyFinished: () -> Unit,
    onSelectSpeed: (AnimationSpeed) -> Unit,
    onToggleProxy: (Boolean) -> Unit,
    onSaveProxyPort: (Int) -> Unit,
    onRefreshWatchNode: () -> Unit,
    onPinWidgetClick: () -> Unit,
    onRequestBatteryOptimizationClick: () -> Unit,
    onRequestExactAlarmClick: () -> Unit
) {
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000L)
        }
    }

    val accent = Color(settings.theme.accentColorHex)
    val digits = remember(now, settings.is24Hour, settings.showLeadingZero) {
        TimeFormatter.format(settings.is24Hour, settings.showLeadingZero, now)
    }

    Scaffold(
        containerColor = GraphiteBg,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top)
        ) {
            HeaderRow(
                selectedTheme = settings.theme,
                accent = accent
            )

            LiveWidgetPreviewCard(
                settings = settings,
                digits = digits,
                accent = accent
            )

            ThemeCarouselSection(
                selectedTheme = settings.theme,
                animationSpeed = settings.animationSpeed,
                accent = accent,
                onSelectTheme = onSelectTheme
            )

            PinAndLockStarSection(
                accent = accent,
                onPinWidgetClick = onPinWidgetClick
            )

            WearOsWatchFaceCard(accent = accent)

            WearProxyBridgeSection(
                proxyEnabled = settings.proxyEnabled,
                proxyPort = settings.proxyPort,
                proxySnapshot = proxySnapshot,
                accent = accent,
                onToggleProxy = onToggleProxy,
                onSaveProxyPort = onSaveProxyPort,
                onRefreshWatchNode = onRefreshWatchNode
            )

            SettingsSection(
                settings = settings,
                accent = accent,
                isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                canScheduleExactAlarms = canScheduleExactAlarms,
                onToggle24Hour = onToggle24Hour,
                onToggleLeadingZero = onToggleLeadingZero,
                onChangeTransparency = onChangeTransparency,
                onChangeTransparencyFinished = onChangeTransparencyFinished,
                onSelectSpeed = onSelectSpeed,
                onRequestBatteryOptimizationClick = onRequestBatteryOptimizationClick,
                onRequestExactAlarmClick = onRequestExactAlarmClick
            )
        }
    }
}

@Composable
private fun HeaderRow(
    selectedTheme: CharacterTheme,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "NekoClock",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            letterSpacing = 0.2.sp
        )
        Surface(
            shape = InnerShape,
            color = GraphiteSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Text(
                text = selectedTheme.title,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun LiveWidgetPreviewCard(
    settings: AniTimeSettings,
    digits: ClockDigits,
    accent: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = PreviewBackdrop),
        border = BorderStroke(1.dp, GraphiteStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE ПРЕВЬЮ ВИДЖЕТА (4×2)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = TextSecondary
                )
                if (digits.amPm != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GraphiteSurfaceHigh,
                        border = BorderStroke(1.dp, GraphiteStroke)
                    ) {
                        Text(
                            text = digits.amPm,
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Solid dark backdrop with adjustable transparency (0% = opaque, 100% = transparent)
            val bgAlpha = (1f - settings.bgTransparency).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(InnerShape)
                    .background(GraphiteSurface.copy(alpha = bgAlpha))
                    .border(
                        width = 1.dp,
                        color = GraphiteStroke.copy(alpha = bgAlpha.coerceAtLeast(0.25f)),
                        shape = InnerShape
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (digits.h1 != null) {
                        AnimatedDigitSprite(
                            theme = settings.theme,
                            digit = digits.h1,
                            intervalMs = settings.animationSpeed.intervalMs,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    AnimatedDigitSprite(
                        theme = settings.theme,
                        digit = digits.h2,
                        intervalMs = settings.animationSpeed.intervalMs,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    PixelDrawable(
                        resId = ThemeSprites.colonRes(settings.theme),
                        contentDescription = ":",
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    )
                    AnimatedDigitSprite(
                        theme = settings.theme,
                        digit = digits.m1,
                        intervalMs = settings.animationSpeed.intervalMs,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    AnimatedDigitSprite(
                        theme = settings.theme,
                        digit = digits.m2,
                        intervalMs = settings.animationSpeed.intervalMs,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCarouselSection(
    selectedTheme: CharacterTheme,
    animationSpeed: AnimationSpeed,
    accent: Color,
    onSelectTheme: (CharacterTheme) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Персонажи",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(CharacterTheme.entries) { theme ->
                val isSelected = theme == selectedTheme
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) accent else GraphiteStroke,
                    label = "theme_border"
                )
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) GraphiteSurfaceHigh else GraphiteSurface,
                    label = "theme_bg"
                )

                Card(
                    modifier = Modifier
                        .width(136.dp)
                        .clip(CardShape)
                        .clickable { onSelectTheme(theme) },
                    shape = CardShape,
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(InnerShape)
                                .background(PreviewBackdrop)
                                .border(1.dp, GraphiteStroke, InnerShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                AnimatedDigitSprite(
                                    theme = theme,
                                    digit = 7,
                                    intervalMs = animationSpeed.intervalMs,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(vertical = 4.dp)
                                )
                            } else {
                                PixelDrawable(
                                    resId = ThemeSprites.digitFrames(theme, 7).first(),
                                    contentDescription = theme.title,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(vertical = 4.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = theme.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) accent else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = theme.subtitle,
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinAndLockStarSection(
    accent: Color,
    onPinWidgetClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onPinWidgetClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = InnerShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = GraphiteBg
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Добавить виджет на экран",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Card(
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = GraphiteSurface),
            border = BorderStroke(1.dp, GraphiteStroke)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(InnerShape)
                        .background(GraphiteSurfaceHigh)
                        .border(1.dp, GraphiteStroke, InnerShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockClock,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Для экрана блокировки (One UI)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Откройте Good Lock → LockStar → Экран блокировки → «Добавить виджет» и выберите NekoClock. Размер 4×2 свободно масштабируется.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WearOsWatchFaceCard(accent: Color) {
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = GraphiteSurface),
        border = BorderStroke(1.dp, GraphiteStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(InnerShape)
                    .background(GraphiteSurfaceHigh)
                    .border(1.dp, GraphiteStroke, InnerShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Циферблат для Wear OS / Galaxy Watch",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "Модуль :watchface работает на нативном Watch Face Format: 2 темы персонажей, 10-сегментный HP-бар батареи, 5 фонов, слоты виджетов и AOD.",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun WearProxyBridgeSection(
    proxyEnabled: Boolean,
    proxyPort: Int,
    proxySnapshot: PhoneProxySnapshot,
    accent: Color,
    onToggleProxy: (Boolean) -> Unit,
    onSaveProxyPort: (Int) -> Unit,
    onRefreshWatchNode: () -> Unit
) {
    var portInput by remember(proxyPort) { mutableStateOf(proxyPort.toString()) }
    val parsedPort = portInput.toIntOrNull()
    val isPortValid = parsedPort != null && parsedPort in 1..65535
    val hasPendingPortChange = isPortValid && parsedPort != proxyPort

    val statusColor = when {
        !proxyEnabled -> TextSecondary
        proxySnapshot.activeConnections > 0 -> StatusSuccess
        else -> accent
    }
    val statusLabel = when {
        !proxyEnabled -> "Выключен"
        proxySnapshot.activeConnections > 0 -> "Трафик (${proxySnapshot.activeConnections})"
        else -> "Ожидание"
    }

    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = GraphiteSurface),
        border = BorderStroke(1.dp, GraphiteStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BluetoothConnected,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Bluetooth-прокси для Wear OS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = InnerShape,
                    color = GraphiteSurfaceHigh,
                    border = BorderStroke(1.dp, GraphiteStroke)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            SettingSwitchRow(
                title = "Мост через ChannelClient",
                subtitle = "Перенаправляет 127.0.0.1:8899 с часов на локальный VPN-прокси телефона (в простое не тратит заряд)",
                checked = proxyEnabled,
                accent = accent,
                onCheckedChange = onToggleProxy
            )

            HorizontalDivider(color = GraphiteStroke)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Порт HTTP-прокси VPN на телефоне (127.0.0.1)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { raw ->
                            if (raw.length <= 5 && raw.all { it.isDigit() }) {
                                portInput = raw
                            }
                        },
                        singleLine = true,
                        isError = portInput.isNotEmpty() && !isPortValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("Порт (1-65535)") },
                        placeholder = { Text(SettingsRepository.DEFAULT_PROXY_PORT.toString()) },
                        shape = InnerShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = GraphiteStroke,
                            focusedLabelColor = accent,
                            unfocusedLabelColor = TextSecondary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = PreviewBackdrop,
                            unfocusedContainerColor = PreviewBackdrop
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = {
                            if (parsedPort != null && isPortValid) {
                                onSaveProxyPort(parsedPort)
                            }
                        },
                        enabled = hasPendingPortChange,
                        shape = InnerShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = GraphiteBg,
                            disabledContainerColor = GraphiteSurfaceHigh,
                            disabledContentColor = TextSecondary
                        ),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(
                            text = "Сохранить",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (proxyPort != SettingsRepository.DEFAULT_PROXY_PORT) {
                    OutlinedButton(
                        onClick = {
                            portInput = SettingsRepository.DEFAULT_PROXY_PORT.toString()
                            onSaveProxyPort(SettingsRepository.DEFAULT_PROXY_PORT)
                        },
                        shape = InnerShape,
                        border = BorderStroke(1.dp, GraphiteStroke),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                    ) {
                        Text(
                            text = "Сбросить на 10809",
                            fontSize = 12.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = GraphiteStroke)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Часы: ${proxySnapshot.connectedWatchName ?: "не найдены"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (proxySnapshot.connectedWatchName != null) StatusSuccess else TextSecondary
                    )
                    Text(
                        text = "Каналов: ${proxySnapshot.totalConnections} | " +
                            "↑ ${formatProxyBytes(proxySnapshot.bytesUp)}  ↓ ${formatProxyBytes(proxySnapshot.bytesDown)}",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onRefreshWatchNode) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Обновить статус часов",
                        tint = accent
                    )
                }
            }

            proxySnapshot.lastError?.let { errorText ->
                Surface(
                    shape = InnerShape,
                    color = PreviewBackdrop,
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Последняя ошибка: $errorText",
                        fontSize = 12.sp,
                        color = StatusError,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

private fun formatProxyBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

@Composable
private fun SettingsSection(
    settings: AniTimeSettings,
    accent: Color,
    isIgnoringBatteryOptimizations: Boolean,
    canScheduleExactAlarms: Boolean,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleLeadingZero: (Boolean) -> Unit,
    onChangeTransparency: (Float) -> Unit,
    onChangeTransparencyFinished: () -> Unit,
    onSelectSpeed: (AnimationSpeed) -> Unit,
    onRequestBatteryOptimizationClick: () -> Unit,
    onRequestExactAlarmClick: () -> Unit
) {
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = GraphiteSurface),
        border = BorderStroke(1.dp, GraphiteStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Настройки виджета",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }

            SettingSwitchRow(
                title = "24-часовой формат",
                subtitle = if (settings.is24Hour) "Отображение 00:00 - 23:59" else "12-часовой формат (AM / PM)",
                checked = settings.is24Hour,
                accent = accent,
                onCheckedChange = onToggle24Hour
            )

            HorizontalDivider(color = GraphiteStroke)

            SettingSwitchRow(
                title = "Ведущий ноль",
                subtitle = if (settings.showLeadingZero) "Показывать как 09:45" else "Показывать как 9:45",
                checked = settings.showLeadingZero,
                accent = accent,
                onCheckedChange = onToggleLeadingZero
            )

            HorizontalDivider(color = GraphiteStroke)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Прозрачность подложки",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Text(
                            text = "0% плотный фон, 100% без фона",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "${(settings.bgTransparency * 100).roundToInt()}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
                Slider(
                    value = settings.bgTransparency,
                    onValueChange = onChangeTransparency,
                    onValueChangeFinished = onChangeTransparencyFinished,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = GraphiteSurfaceHigh
                    )
                )
            }

            HorizontalDivider(color = GraphiteStroke)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Скорость анимации",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationSpeed.entries.forEach { speed ->
                        val selected = speed == settings.animationSpeed
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(InnerShape)
                                .clickable { onSelectSpeed(speed) },
                            shape = InnerShape,
                            color = if (selected) accent.copy(alpha = 0.16f) else GraphiteSurfaceHigh,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) accent else GraphiteStroke
                            )
                        ) {
                            Text(
                                text = speed.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) accent else TextSecondary,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = GraphiteStroke)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (isIgnoringBatteryOptimizations) StatusSuccess else accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Работа в фоне",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isIgnoringBatteryOptimizations) {
                                "Исключение из оптимизации батареи активно"
                            } else {
                                "Разрешите работу без ограничений для точных минут и стабильного прокси"
                            },
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                if (!isIgnoringBatteryOptimizations) {
                    OutlinedButton(
                        onClick = onRequestBatteryOptimizationClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = InnerShape,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                    ) {
                        Text(
                            text = "Отключить оптимизацию батареи",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Surface(
                        shape = InnerShape,
                        color = PreviewBackdrop,
                        border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Ограничения батареи отключены",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = StatusSuccess
                            )
                        }
                    }
                }

                if (!canScheduleExactAlarms) {
                    OutlinedButton(
                        onClick = onRequestExactAlarmClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = InnerShape,
                        border = BorderStroke(1.dp, GraphiteStroke),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Разрешить точные будильники минут",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GraphiteBg,
                checkedTrackColor = accent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = GraphiteSurfaceHigh,
                uncheckedBorderColor = GraphiteStroke
            )
        )
    }
}
