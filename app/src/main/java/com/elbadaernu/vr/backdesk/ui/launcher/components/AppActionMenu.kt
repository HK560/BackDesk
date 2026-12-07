package com.elbadaernu.vr.backdesk.ui.launcher.components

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
                    leadingIcon = { Icon(painterResource(R.drawable.ic_media), null, Modifier.size(18.dp)) },
                    onClick = {
                        onDismiss()
                        onOpen()
                    },
                )
            }
            MenuItem(
                title = { Text(stringResource(R.string.action_components)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_components), null, Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onInspectComponents()
                },
            )
            MenuItem(
                title = {
                    Text(stringResource(if (item.isPinned) R.string.action_unpin else R.string.action_pin))
                },
                leadingIcon = { Icon(painterResource(R.drawable.ic_pin), null, Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onTogglePin()
                },
            )
            MenuItem(
                title = { Text(stringResource(R.string.action_categories)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onAssignCategories()
                },
            )
            MenuItem(
                title = { Text(stringResource(R.string.action_customize)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onCustomize()
                },
            )
            MenuItem(
                title = {
                    Text(stringResource(if (item.isHidden) R.string.action_unhide else R.string.action_hide))
                },
                leadingIcon = { Icon(painterResource(R.drawable.ic_eye_off), null, Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onToggleHidden()
                },
            )
            MenuItem(
                title = { Text(stringResource(R.string.action_app_info)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_info), null, Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onAppInfo()
                },
            )
            if (canUninstall) {
                MenuItem(
                    title = { Text(stringResource(R.string.action_uninstall)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(18.dp)) },
                    onClick = {
                        onDismiss()
                        onUninstall()
                    },
                )
            }
        }
    }
}
