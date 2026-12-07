package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.icon.PresetIconRegistry
import com.pico.spatial.ui.design.Icon

/**
 * 渲染内置矢量预设图标（纯矢量符号 + 柔和配色底板）。
 */
@Composable
fun PresetIconGlyph(
    presetId: String,
    size: Dp,
    cornerRadius: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val definition = PresetIconRegistry.findById(presetId) ?: PresetIconRegistry.all().first()
    val drawableRes = presetDrawableRes(definition.symbolKey)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(definition.accentHex)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(drawableRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@DrawableRes
fun presetDrawableRes(symbolKey: String): Int = when (symbolKey) {
    "terminal" -> R.drawable.ic_terminal
    "gamepad" -> R.drawable.ic_gamepad
    "globe" -> R.drawable.ic_language
    "folder" -> R.drawable.ic_folder
    "media" -> R.drawable.ic_media
    "settings" -> R.drawable.ic_settings
    "tool" -> R.drawable.ic_tool
    "book" -> R.drawable.ic_book
    "star" -> R.drawable.ic_star
    "shield" -> R.drawable.ic_shield
    "camera" -> R.drawable.ic_camera
    "music" -> R.drawable.ic_music
    else -> R.drawable.ic_apps
}

@StringRes
fun presetLabelRes(labelKey: String): Int = when (labelKey) {
    "preset_label_terminal" -> R.string.preset_label_terminal
    "preset_label_gamepad" -> R.string.preset_label_gamepad
    "preset_label_globe" -> R.string.preset_label_globe
    "preset_label_folder" -> R.string.preset_label_folder
    "preset_label_media" -> R.string.preset_label_media
    "preset_label_settings" -> R.string.preset_label_settings
    "preset_label_tool" -> R.string.preset_label_tool
    "preset_label_book" -> R.string.preset_label_book
    "preset_label_star" -> R.string.preset_label_star
    "preset_label_shield" -> R.string.preset_label_shield
    "preset_label_camera" -> R.string.preset_label_camera
    "preset_label_music" -> R.string.preset_label_music
    else -> R.string.preset_label_tool
}
