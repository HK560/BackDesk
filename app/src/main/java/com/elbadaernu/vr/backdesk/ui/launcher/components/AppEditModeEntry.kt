package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import kotlin.math.absoluteValue

/** 编辑模式下图标摆动的单侧角度（度）。 */
private const val EDIT_FLOAT_ROTATION_DEGREES = 0.7f

/** 编辑模式下图标上下浮动的单侧位移（dp）。 */
private const val EDIT_FLOAT_TRANSLATION_DP = 1.5f

/** 摆动/漂浮一个完整往返的基准时长（毫秒）。 */
private const val EDIT_FLOAT_PERIOD_MILLIS = 1_800

/**
 * 编辑模式「放大浮动」动画的两条连续量。
 *
 * 以 [State] 暴露而非直接取值，调用方在 `graphicsLayer {}` 中读取即可只失效绘制层，
 * 避免逐帧重组整个应用条目。
 */
@Stable
class EditFloatMotion internal constructor(
    val rotationDegrees: State<Float>,
    val translationYDp: State<Float>,
)

/**
 * 编辑模式下的持续浮动效果：轻微旋转 + 上下漂浮，并按 [seed] 错开相位，避免所有条目同步摆动。
 *
 * 未进入编辑模式或系统开启「减弱动态效果」时返回恒定 0，不启动无限动画。
 */
@Composable
fun rememberEditFloatMotion(
    isEditing: Boolean,
    seed: Int,
): EditFloatMotion {
    val reducedMotion = rememberReducedMotion()
    val idleMotion = remember { EditFloatMotion(ConstantFloat(0f), ConstantFloat(0f)) }
    if (!isEditing || reducedMotion) {
        return idleMotion
    }

    val phaseMillis = remember(seed) { seed.absoluteValue % EDIT_FLOAT_PERIOD_MILLIS }
    val transition = rememberInfiniteTransition(label = "app_edit_float")
    val rotation = transition.animateFloat(
        initialValue = -EDIT_FLOAT_ROTATION_DEGREES,
        targetValue = EDIT_FLOAT_ROTATION_DEGREES,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = EDIT_FLOAT_PERIOD_MILLIS, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(phaseMillis),
        ),
        label = "app_edit_rotation",
    )
    val translationY = transition.animateFloat(
        initialValue = -EDIT_FLOAT_TRANSLATION_DP,
        targetValue = EDIT_FLOAT_TRANSLATION_DP,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = EDIT_FLOAT_PERIOD_MILLIS * 4 / 3, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(phaseMillis),
        ),
        label = "app_edit_translation",
    )
    return remember(rotation, translationY) {
        EditFloatMotion(rotationDegrees = rotation, translationYDp = translationY)
    }
}

private class ConstantFloat(override val value: Float) : State<Float>

/**
 * 编辑模式下应用图标右上角的三点操作入口：点击浮出应用快捷操作菜单。
 */
@Composable
fun AppEditMenuDots(
    displayLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PicoTheme.colorScheme.fillPrimary)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_more_horizontal),
            contentDescription = stringResource(R.string.cd_app_more_actions, displayLabel),
            modifier = Modifier.size(size * 0.58f),
            tint = PicoTheme.colorScheme.labelPrimaryLight,
        )
    }
}

/**
 * 编辑模式控件（三点入口、多选遮罩、底部批量浮窗）的统一显隐动画。
 *
 * 在无 ColumnScope/RowScope 接收者的顶层函数中调用 [AnimatedVisibility]，
 * 既避免作用域重载歧义，也让各调用点的出现动画保持一致。
 */
@Composable
fun AppEditAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition =
        fadeIn(tween(BackDeskMotion.DURATION_SHORT_2)) +
            scaleIn(
                initialScale = 0.6f,
                animationSpec = tween(BackDeskMotion.DURATION_SHORT_2),
            ),
    exit: ExitTransition = fadeOut(tween(BackDeskMotion.DURATION_SHORT_1)),
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit,
        content = { content() },
    )
}
