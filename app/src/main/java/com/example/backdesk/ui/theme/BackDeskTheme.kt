package com.example.backdesk.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.backdesk.core.customization.model.ThemeMode
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.systemColorScheme

/** 深色模式下应用内容的自绘背景：系统材质只提供浅色底，需要盖住才能保证文字对比度。 */
private val DarkWindowBackground = Color(0xFF17171A)

/**
 * 应用级主题：在 PicoTheme 之上根据 [ThemeMode] 决定使用浅色或深色配色。
 *
 * SpatialUI 6.3 的 ColorScheme 只有一套浅色语义角色，深色模式通过覆盖中性填充与文字角色实现；
 * 菜单、对话框等系统材质浮层仍为白色，因此它们继续使用浅色配色（见 [AppPopupTheme]）。
 */
@Composable
fun BackDeskTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dark = when (mode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val lightScheme = systemColorScheme(context)
    val scheme = if (dark) {
        lightScheme.copy(
            // 强调填充保持深灰：与窗口暗底拉开层次，同时保证白色前景（按钮/开关）仍可读
            fillPrimary = Color(0xFF3A3A3E),
            fillSecondary = Color(0x1FFFFFFF),
            fillTertiary = Color(0x29FFFFFF),
            fillLight = Color(0x14FFFFFF),
            labelPrimary = Color(0xFFFFFFFF),
            labelSecondary = Color(0xB3FFFFFF),
            labelTertiary = Color(0x80FFFFFF),
            labelQuaternary = Color(0x59FFFFFF),
            lightenHover = Color(0x1FFFFFFF),
            lightenPressed = Color(0x33FFFFFF),
            dividerLine = Color(0x1FFFFFFF),
        )
    } else {
        lightScheme
    }

    PicoTheme(colorScheme = scheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (dark) DarkWindowBackground else Color.Transparent),
        ) {
            content()
        }
    }
}

/**
 * 浮层主题：菜单、对话框、Sheet 由系统白色材质承载，固定使用浅色配色避免浅底浅字。
 */
@Composable
fun AppPopupTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    PicoTheme(colorScheme = systemColorScheme(context)) {
        content()
    }
}
