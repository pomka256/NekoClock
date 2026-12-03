package com.yan.android.anitime.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GraphiteBg = Color(0xFF111113)
val GraphiteSurface = Color(0xFF19191D)
val GraphiteSurfaceHigh = Color(0xFF212127)
val PreviewBackdrop = Color(0xFF141417)
val GraphiteStroke = Color(0xFF2A2A30)
val TextPrimary = Color(0xFFF4F4F5)
val TextSecondary = Color(0xFFA1A1AA)
val StatusSuccess = Color(0xFF6EE7B7)
val StatusError = Color(0xFFFCA5A5)

@Composable
fun AniTimeTheme(
    accentColor: Color = Color(0xFFBB86FC),
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF111113),
        primaryContainer = accentColor.copy(alpha = 0.16f),
        onPrimaryContainer = TextPrimary,
        secondary = accentColor,
        onSecondary = Color(0xFF111113),
        tertiary = accentColor,
        background = GraphiteBg,
        onBackground = TextPrimary,
        surface = GraphiteSurface,
        onSurface = TextPrimary,
        surfaceVariant = GraphiteSurfaceHigh,
        onSurfaceVariant = TextSecondary,
        outline = GraphiteStroke
    )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
