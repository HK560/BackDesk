package com.example.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.backdesk.core.model.IconSource
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import kotlin.math.roundToInt

/**
 * 统一渲染应用图标（系统默认 / 私有自定义图片 / 内置预设），带圆角裁切与不可启动降不透明度提示。
 */
@Composable
fun AppIconView(
    packageName: String,
    displayLabel: String,
    iconSource: IconSource,
    isLaunchable: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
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
    val bitmap by produceState<Bitmap?>(initialValue = null, packageName, iconSource, targetPx) {
        value = loadIconBitmap(packageName, iconSource, targetPx)
    }

    val currentBitmap = bitmap
    if (currentBitmap != null && !currentBitmap.isRecycled) {
        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = displayLabel,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .alpha(contentAlpha),
        )
    } else {
        val fallbackChar = displayLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(PicoTheme.colorScheme.fillLight)
                .alpha(contentAlpha),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallbackChar,
                style = PicoTheme.typography.titleLarge,
                color = PicoTheme.colorScheme.labelSecondary,
            )
        }
    }
}
