package com.elbadaernu.vr.backdesk.ui.launcher.components

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.LibraryNavItem
import com.elbadaernu.vr.backdesk.core.customization.model.NavCounts
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.domain.model.LauncherCategorySummary
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SideNavigation
import com.pico.spatial.ui.design.SideNavigationItem
import com.pico.spatial.ui.design.SideNavigationSection
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.menu.Menu
import com.pico.spatial.ui.design.menu.MenuItem
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/** 进入「已隐藏应用」视图所需的标题连续点击次数。 */
private const val HIDDEN_SECTION_TAP_COUNT = 5

/** 相邻两次点击允许的最大间隔（毫秒），超过即视为新一轮点击重新计数。 */
private const val HIDDEN_SECTION_TAP_MAX_GAP_MILLIS = 1_500L

/**
 * 左侧 SpatialUI SideNavigation：组织应用库、自定义多分类及高级/开发者预设视图。
 *
 * 「已隐藏应用」不再作为常驻导航项展示，改为连续点击标题 [HIDDEN_SECTION_TAP_COUNT] 次进入，
 * 由 [onOpenHiddenApps] 承接跳转，避免普通用户误入隐藏区。
 * 底部固定一个设置图标按钮，进入高级设置列表。
 *
 * @param selectedDestination 当前导航项；为 null 表示右侧正在展示设置页，此时不高亮任何导航项。
 */
@Composable
fun LauncherSidebar(
    selectedDestination: NavDestination?,
    navCounts: NavCounts,
    categories: List<LauncherCategorySummary>,
    showAdvancedSection: Boolean,
    visibleNavItems: Set<LibraryNavItem>,
    onSelectDestination: (NavDestination) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateCategory: () -> Unit,
    onRenameCategory: (AppCategory) -> Unit,
    onDeleteCategory: (AppCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    Column(
        modifier = modifier
            .width(256.dp)
            .fillMaxHeight(),
    ) {
        SideNavigation(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            header = {
                // 隐藏入口手势状态需要跨重组保留，放在 header 内部 remember 即可（侧边栏切换视图时不会重建）
                val hiddenEntryTapDetector = remember {
                    RepeatedTapDetector(
                        requiredTaps = HIDDEN_SECTION_TAP_COUNT,
                        maxGapMillis = HIDDEN_SECTION_TAP_MAX_GAP_MILLIS,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        // 整个左上角标题区都可命中：VR 射线点击对纯文字区域容错较低，扩大范围可减少误失
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            // 使用 null indication：隐藏手势不应出现涟漪或按压缩放之类「可点击」暗示
                            indication = null,
                            onClick = {
                                if (hiddenEntryTapDetector.onTap(SystemClock.uptimeMillis())) {
                                    onOpenHiddenApps()
                                }
                            },
                        )
                        .padding(start = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = PicoTheme.typography.labelMedium,
                            color = PicoTheme.colorScheme.labelSecondary,
                            maxLines = 1,
                        )
                    }
                }
            },
        ) {
            SideNavigationSection(
                title = { Text(stringResource(R.string.sidebar_section_library)) },
                contentPadding = PaddingValues(top = 0.dp),
                titlePadding = PaddingValues(start = 16.dp, top = 0.dp, end = 8.dp, bottom = 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // 按枚举声明顺序渲染，并跳过设置页中关闭的入口
                    LibraryNavItem.entries.forEach { item ->
                        if (item in visibleNavItems) {
                            LibraryNavRow(
                                item = item,
                                navCounts = navCounts,
                                selectedDestination = selectedDestination,
                                onSelect = onSelectDestination,
                            )
                        }
                    }
                }
            }

            SideNavigationSection(
                // 新建入口收敛到分组标题右侧：既保留快捷入口，又不再占用一整行按钮
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.sidebar_section_categories),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .spatialHoverEffect()
                                .clickable(
                                    role = Role.Button,
                                    onClick = onCreateCategory,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_plus),
                                contentDescription = stringResource(R.string.action_new_category),
                                tint = PicoTheme.colorScheme.labelSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.forEach { summary ->
                        CategoryNavRow(
                            summary = summary,
                            selected = selectedDestination == NavDestination.Category(summary.category.id),
                            onSelect = { onSelectDestination(NavDestination.Category(summary.category.id)) },
                            onRename = { onRenameCategory(summary.category) },
                            onDelete = { onDeleteCategory(summary.category) },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showAdvancedSection,
                enter = if (reducedMotion) {
                    fadeIn(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing))
                } else {
                    fadeIn(tween(BackDeskMotion.DURATION_SHORT_2, easing = BackDeskMotion.DecelerateEasing)) +
                        expandVertically(animationSpec = BackDeskMotion.springSteady())
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing))
                } else {
                    fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.AccelerateEasing)) +
                        shrinkVertically(animationSpec = BackDeskMotion.springSteady())
                },
            ) {
                SideNavigationSection(
                    title = { Text(stringResource(R.string.sidebar_section_advanced)) },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SidebarNavRow(
                            label = stringResource(R.string.nav_all_packages),
                            iconRes = R.drawable.ic_packages,
                            count = navCounts.allPackages,
                            selected = selectedDestination == NavDestination.AllPackages,
                            onClick = { onSelectDestination(NavDestination.AllPackages) },
                        )
                    }
                }
            }
        }

        SidebarSettingsButton(onOpenSettings = onOpenSettings)
    }
}

/**
 * 「应用库」分组的单个导航行：标签、图标与计数由 [LibraryNavItem] 推导，
 * 保证新增入口时只需扩展枚举，而不是在侧边栏复制整段 UI。
 */
@Composable
private fun LibraryNavRow(
    item: LibraryNavItem,
    navCounts: NavCounts,
    selectedDestination: NavDestination?,
    onSelect: (NavDestination) -> Unit,
) {
    val labelRes: Int
    val iconRes: Int
    val count: Int
    when (item) {
        LibraryNavItem.ALL -> {
            labelRes = R.string.nav_all_apps
            iconRes = R.drawable.ic_apps
            count = navCounts.all
        }
        LibraryNavItem.USER -> {
            labelRes = R.string.nav_user_apps
            iconRes = R.drawable.ic_user_app
            count = navCounts.user
        }
        LibraryNavItem.SYSTEM -> {
            labelRes = R.string.nav_system_apps
            iconRes = R.drawable.ic_system_app
            count = navCounts.system
        }
        LibraryNavItem.PINNED -> {
            labelRes = R.string.nav_pinned
            iconRes = R.drawable.ic_pin
            count = navCounts.pinned
        }
        LibraryNavItem.RECENT -> {
            labelRes = R.string.nav_recent
            iconRes = R.drawable.ic_history
            count = navCounts.recent
        }
    }

    SidebarNavRow(
        label = stringResource(labelRes),
        iconRes = iconRes,
        count = count,
        selected = selectedDestination == item.destination,
        onClick = { onSelect(item.destination) },
    )
}

/**
 * 左下角设置入口：无底色的小图标按钮，仅保留齿轮本身，避免在侧栏形成抢眼的灰色按钮。
 *
 * Small 尺寸按钮宽 46dp，起始内边距 24dp 可让图标中线与导航图标列（48dp）大致对齐。
 */
@Composable
private fun SidebarSettingsButton(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onOpenSettings,
            size = IconButtonDefaults.Small,
            // 透明容器 + 次级文字色：设置是辅助入口，不应使用主按钮的填充底色
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color.Transparent,
                contentColor = PicoTheme.colorScheme.labelSecondary,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.cd_open_settings),
                tint = PicoTheme.colorScheme.labelSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SidebarNavRow(
    label: String,
    @DrawableRes iconRes: Int,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SideNavigationItem(
        selected = selected,
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        leading = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        trailing = {
            Text(
                text = count.toString(),
                style = PicoTheme.typography.labelSmall,
                color = PicoTheme.colorScheme.labelSecondary,
            )
        },
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryNavRow(
    summary: LauncherCategorySummary,
    selected: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    SideNavigationItem(
        selected = selected,
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onSelect),
        leading = {
            Icon(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = summary.appCount.toString(),
                    style = PicoTheme.typography.labelSmall,
                    color = PicoTheme.colorScheme.labelSecondary,
                )
                Box {
                    // 使用紧凑无底色图标触发器，避免侧边栏中默认 IconButton 过大且视觉过重
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .spatialHoverEffect()
                            .clickable(
                                role = Role.Button,
                                onClick = { menuOpen = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more),
                            contentDescription = stringResource(R.string.cd_category_actions),
                            tint = PicoTheme.colorScheme.labelSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (menuOpen) {
                        AppPopupTheme {
                            Menu(onDismissRequest = { menuOpen = false }) {
                                MenuItem(
                                    title = { Text(stringResource(R.string.action_rename)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_edit),
                                            contentDescription = null,
                                            tint = PicoTheme.colorScheme.labelPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onRename()
                                    },
                                )
                                MenuItem(
                                    title = { Text(stringResource(R.string.action_delete)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_delete),
                                            contentDescription = null,
                                            tint = PicoTheme.colorScheme.labelPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onDelete()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) {
        Text(
            text = summary.category.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
