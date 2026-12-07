package com.elbadaernu.vr.backdesk.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * SpatialUI 动效令牌（对齐 design-reference/motion.json）。
 * 位置与尺寸变换采用无回弹临界阻尼弹簧，透明度与色彩过渡采用标准贝塞尔曲线。
 */
object BackDeskMotion {
    const val DURATION_SHORT_1 = 120
    const val DURATION_SHORT_2 = 180
    const val DURATION_SHORT_3 = 240
    const val DURATION_MEDIUM_1 = 300

    val StandardEasing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f)
    val DecelerateEasing = CubicBezierEasing(0.1f, 0.8f, 0.5f, 1f)
    val AccelerateEasing = CubicBezierEasing(0.15f, 0f, 0.5f, 0.2f)

    fun <T> springSteady(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 1f, stiffness = 450f)

    fun <T> springRapid(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 1f, stiffness = 850f)

    fun <T> springInstant(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 1f, stiffness = 2500f)

    fun <T> fadeTween(
        durationMillis: Int = DURATION_SHORT_2,
        reducedMotion: Boolean = false,
    ): FiniteAnimationSpec<T> = tween(
        durationMillis = if (reducedMotion) DURATION_SHORT_1 else durationMillis,
        easing = StandardEasing,
    )
}

/**
 * 读取系统「减弱动态效果」配置；ANIMATOR_DURATION_SCALE 为 0 时自动退化为极简淡入淡出。
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}
