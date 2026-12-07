package com.elbadaernu.vr.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import kotlin.math.roundToInt

/**
 * 统一渲染应用图标（系统默认 / 私有自定义图片 / 内置预设），支持同步内存缓存命中与异步柔和淡入。
 */
@Composable
fun AppIconView(
    packageName: String,
    displayLabel: String,
    iconSource: IconSource,
    isLaunchable: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap? = { _, _, _ -> null },
    size: Dp = 64.dp,
    cornerRadius: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val contentAlpha = if (isLaunchable) 1f else 0.5f

    if (iconSource is IconSource.Preset) {
        PresetIconGlyph(
            presetId = iconSource.presetId,
            size = size,
            cornerRadius = cornerRadius,
            modifier = modifier.alpha(contentAlpha),
        )
        return
    }

    val targetPx = with(LocalDensity.current) { size.toPx().roundToInt().coerceAtLeast(64) }
    val cachedBitmap = remember(packageName, iconSource, targetPx) {
        getCachedIconBitmap(packageName, iconSource, targetPx)
    }
    val bitmap by produceState<Bitmap?>(initialValue = cachedBitmap, packageName, iconSource, targetPx) {
        if (value == null || value?.isRecycled == true) {
            value = loadIconBitmap(packageName, iconSource, targetPx)
        }
    }

    val currentBitmap = bitmap
    val isReady = currentBitmap != null && !currentBitmap.isRecycled
    val reducedMotion = rememberReducedMotion()
    val iconAlpha by animateFloatAsState(
        targetValue = if (isReady) contentAlpha else 0f,
        animationSpec = BackDeskMotion.fadeTween(
            durationMillis = BackDeskMotion.DURATION_SHORT_2,
            reducedMotion = reducedMotion,
        ),
        label = "app_icon_fade_in",
    )
    val iconShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(modifier = modifier.size(size)) {
        if (!isReady || iconAlpha < contentAlpha) {
            val fallbackChar = remember(displayLabel) {
                displayLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(iconShape)
                    .background(PicoTheme.colorScheme.fillLight)
                    .graphicsLayer { alpha = (contentAlpha - iconAlpha).coerceAtLeast(0f) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = fallbackChar,
                    style = PicoTheme.typography.titleLarge,
                    color = PicoTheme.colorScheme.labelSecondary,
                )
            }
        }
        if (isReady) {
            val imageBitmap = remember(currentBitmap) { currentBitmap!!.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = displayLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(iconShape)
                    .graphicsLayer { alpha = iconAlpha },
            )
        }
    }
}
