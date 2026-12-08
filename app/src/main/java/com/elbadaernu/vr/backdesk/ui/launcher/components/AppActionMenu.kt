package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.launcher.AndroidAppLauncherController
import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.menu.Menu
import com.pico.spatial.ui.design.menu.MenuItem

/**
 * 构建应用轻量状态标签文案，避免网格与列表视图重复条件判断。
 */
@Composable
fun resolveAppBadgeSummary(
    item: ResolvedAppItem,
    showPackageNameHint: Boolean = false,
): String {
    val parts = buildList {
        if (item.hasCustomLaunchActivity) {
            add(stringResource(R.string.tag_custom_entry))
        } else {
            when (item.installed.launchKind) {
                AppLaunchKind.LEANBACK_OR_VR,
                AppLaunchKind.MAIN_NO_LAUNCHER -> add(stringResource(R.string.tag_vr_entry))
                AppLaunchKind.EXPORTED_ACTIVITY_ONLY -> add(stringResource(R.string.tag_exported_entry))
                AppLaunchKind.NONE -> add(stringResource(R.string.tag_no_ui))
                AppLaunchKind.STANDARD -> Unit
            }
        }
        if (item.isPinned) add(stringResource(R.string.tag_pinned))
        if (item.isHidden) add(stringResource(R.string.tag_hidden))
        if (item.installed.appType == com.elbadaernu.vr.backdesk.core.model.AppType.SYSTEM) {
            add(stringResource(R.string.tag_system))
        }
        if (showPackageNameHint) {
            add(item.installed.packageName)
        }
    }
    return parts.joinToString(" · ")
}

/**
 * 锚定在触发按钮旁的应用快捷操作菜单（支持启动、深层组件查看、置顶、多分类、改名换图、隐藏、详情与卸载）。
 */
@Composable
fun AppActionMenu(
    expanded: Boolean,
    item: ResolvedAppItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onInspectComponents: () -> Unit,
    onTogglePin: () -> Unit,
    onAssignCategories: () -> Unit,
    onCustomize: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    if (!expanded) return

    val canUninstall = AndroidAppLauncherController.canRequestUninstall(
        packageName = item.installed.packageName,
        selfPackageName = if (item.installed.isSelf) item.installed.packageName else "",
        appType = item.installed.appType,
    )

    AppPopupTheme {
        Menu(onDismissRequest = onDismiss) {
            if (item.isEffectiveLaunchable) {
                MenuItem(
                    title = { Text(stringResource(R.string.action_open)) },
                    leadingIcon = { MenuLeadingIcon(R.drawable.ic_media) },
                    onClick = {
                        onDismiss()
                        onOpen()
                    },
                )
            }
            MenuItem(
                title = { Text(stringResource(R.string.action_components)) },
                leadingIcon = { MenuLeadingIcon(R.drawable.ic_components) },
                onClick = {
                    onDismiss()
                    onInspectComponents()
                },
            )
            MenuItem(
                title = {
                    Text(stringResource(if (item.isPinned) R.string.action_unpin else R.string.action_pin))
                },
                leadingIcon = { MenuLeadingIcon(R.drawable.ic_pin) },
                onClick = {
                    onDismiss()
                    onTogglePin()
                },
            )
            MenuItem(
                title = { Text(stringResource(R.string.action_categories)) },
                leadingIcon = { MenuLeadingIcon(R.drawable.ic_folder) },
                onClick = {
                    onDismiss()
                    onAssignCategories()
                },
            )
            MenuItem(
                title = { Text(stringResource(R.string.action_customize)) },
                leadingIcon = { MenuLeadingIcon(R.drawable.ic_edit) },
                onClick = {
                    onDismiss()
                    onCustomize()
                },
            )
            MenuItem(
                title = {
                    Text(stringResource(if (item.isHidden) R.string.action_unhide else R.string.action_hide))
                },
                leadingIcon = { MenuLeadingIcon(R.drawable.ic_eye_off) },
                onClick = {
                    onDismiss()
                    onToggleHidden()
                },
            )
            MenuItem(
                title = { Text(stringResource(R.string.action_app_info)) },
                leadingIcon = { MenuLeadingIcon(R.drawable.ic_info) },
                onClick = {
                    onDismiss()
                    onAppInfo()
                },
            )
            if (canUninstall) {
                MenuItem(
                    title = { Text(stringResource(R.string.action_uninstall)) },
                    leadingIcon = { MenuLeadingIcon(R.drawable.ic_delete) },
                    onClick = {
                        onDismiss()
                        onUninstall()
                    },
                )
            }
        }
    }
}

/**
 * 菜单行前置图标。
 *
 * 菜单承载在系统白色材质上，但组合局部的内容色会沿用应用主题（深色模式为白色），
 * 导致白色矢量图标在浅底上不可见；这里显式使用浮层主题的主文字色。
 */
@Composable
private fun MenuLeadingIcon(@DrawableRes iconRes: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = PicoTheme.colorScheme.labelPrimary,
        modifier = Modifier.size(18.dp),
    )
}
