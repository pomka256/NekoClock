package com.yan.android.anitime.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import com.yan.android.anitime.data.CharacterTheme
import com.yan.android.anitime.data.ThemeSprites
import kotlinx.coroutines.delay

@Composable
fun PixelDrawable(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val resources = LocalContext.current.resources
    val bitmap = remember(resId) {
        ImageBitmap.imageResource(resources, resId)
    }
    val painter = remember(bitmap) {
        BitmapPainter(bitmap, filterQuality = FilterQuality.None)
    }
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}

@Composable
fun AnimatedDigitSprite(
    theme: CharacterTheme,
    digit: Int,
    intervalMs: Int,
    modifier: Modifier = Modifier
) {
    val frames = remember(theme, digit) {
        ThemeSprites.digitFrames(theme, digit)
    }
    var frameIndex by remember(theme, digit) { mutableIntStateOf(0) }

    LaunchedEffect(theme, digit, intervalMs) {
        frameIndex = 0
        if (frames.size > 1) {
            while (true) {
                delay(intervalMs.toLong())
                frameIndex = (frameIndex + 1) % frames.size
            }
        }
    }

    val currentRes = frames[frameIndex % frames.size]
    PixelDrawable(
        resId = currentRes,
        contentDescription = digit.toString(),
        modifier = modifier
    )
}
