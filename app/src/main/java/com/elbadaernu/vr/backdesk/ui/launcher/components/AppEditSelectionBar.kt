package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.domain.model.LauncherCategorySummary
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.menu.Menu
import com.pico.spatial.ui.design.menu.MenuItem
import com.pico.spatial.ui.design.menu.rememberMenuPositionProvider
import com.pico.spatial.ui.design.windows.popup.HorizontalPlacement
import com.pico.spatial.ui.design.windows.popup.VerticalPlacement
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

private val SelectionBarShape = RoundedCornerShape(28.dp)
private val SelectionBarActionShape = RoundedCornerShape(16.dp)

/**
 * 编辑模式下的底部批量操作浮窗：展示已选数量，并提供「移动到分组」与「隐藏」入口。
 *
 * [canHide] 由调用方根据当前视图与选中应用状态判断，不可用时隐藏该入口。
 */
@Composable
fun AppEditSelectionBar(
    selectedCount: Int,
    categories: List<LauncherCategorySummary>,
    canHide: Boolean,
    onMoveToCategory: (String) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var groupMenuExpanded by remember { mutableStateOf(false) }

    // 外层 Box 作为分组菜单的锚点，使菜单稳定出现在整条浮窗上方而不是小按钮上方
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(SelectionBarShape)
                .background(PicoTheme.colorScheme.fillPrimary)
                // 吞掉浮窗空白处的点击，避免穿透到内容区触发的「点击空白退出编辑」逻辑
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_selected_count, selectedCount),
                style = PicoTheme.typography.bodyMedium,
                color = PicoTheme.colorScheme.labelPrimaryLight,
            )

            EditBarAction(
                iconRes = R.drawable.ic_folder,
                label = stringResource(R.string.edit_move_to_group),
                onClick = { groupMenuExpanded = true },
            )

            if (canHide) {
                EditBarAction(
                    iconRes = R.drawable.ic_eye_off,
                    label = stringResource(R.string.edit_hide_selected),
                    onClick = onHide,
                )
            }
        }

        if (groupMenuExpanded) {
            AppPopupTheme {
                Menu(
                    onDismissRequest = { groupMenuExpanded = false },
                    positionProvider = rememberMenuPositionProvider(
                        horizontalPlacement = HorizontalPlacement.center(),
                        verticalPlacement = VerticalPlacement.above(offset = 8.dp),
                    ),
                ) {
                    if (categories.isEmpty()) {
                        MenuItem(title = { Text(stringResource(R.string.edit_no_groups)) })
                    } else {
                        categories.forEach { summary ->
                            MenuItem(
                                title = { Text(summary.category.name) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_folder),
                                        contentDescription = null,
                                        tint = PicoTheme.colorScheme.labelPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    groupMenuExpanded = false
                                    onMoveToCategory(summary.category.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 底部浮窗中的文字图标动作，保持无重容器，仅通过间距与图标区分。 */
@Composable
private fun EditBarAction(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(SelectionBarActionShape)
            .spatialHoverEffect()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = PicoTheme.colorScheme.labelPrimaryLight,
        )
        Text(
            text = label,
            style = PicoTheme.typography.bodyMedium,
            color = PicoTheme.colorScheme.labelPrimaryLight,
        )
    }
}
