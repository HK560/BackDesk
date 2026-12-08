package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.AllPackagesFilter
import com.elbadaernu.vr.backdesk.core.customization.model.AppSortOrder
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.HorizontalDivider
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SearchField
import com.pico.spatial.ui.design.SegmentControl
import com.pico.spatial.ui.design.SegmentControlDefaults
import com.pico.spatial.ui.design.SegmentItem
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TitleAlignment
import com.pico.spatial.ui.design.TitleBar
import com.pico.spatial.ui.design.containerCornerRadius
import com.pico.spatial.ui.design.itemContentPadding
import com.pico.spatial.ui.design.menu.Menu
import com.pico.spatial.ui.design.menu.MenuItem
import com.pico.spatial.ui.design.menu.SubMenu
import com.pico.spatial.ui.design.menu.rememberSubMenuPositionProvider
import com.pico.spatial.ui.design.textStyle
import com.pico.spatial.ui.design.windows.popup.HorizontalPlacement

/** 视图切换段的固定宽度：不约束时 SegmentControl 会撑满顶部栏剩余空间，把搜索栏挤没。 */
private val LAYOUT_SEGMENT_WIDTH = 168.dp

private val SORT_OPTIONS = listOf(
    AppSortOrder.NAME_ASC to R.string.sort_name_asc,
    AppSortOrder.RECENT_USED to R.string.sort_recent_used,
    AppSortOrder.INSTALL_TIME to R.string.sort_install_time,
)

private val FILTER_OPTIONS = listOf(
    AllPackagesFilter.ALL to R.string.filter_all_packages,
    AllPackagesFilter.LAUNCHABLE_ONLY to R.string.filter_launchable_only,
    AllPackagesFilter.NON_LAUNCHER_ONLY to R.string.filter_non_launcher_only,
    AllPackagesFilter.NO_UI_ONLY to R.string.filter_no_ui_only,
)

/** 「更多」浮窗中可展开的下一级菜单；同一时间只允许展开一个。 */
private enum class MoreSubMenu {
    SORT,
    PACKAGE_FILTER,
}

/**
 * 右侧顶部栏：搜索框占据标题区域，Grid/List 切换与「更多」入口固定在右侧。
 *
 * 排序、系统应用过滤、包类型筛选与刷新统一收进「更多」浮窗及其二级菜单，
 * 避免顶部同时堆叠排序、过滤、工具三组独立图标而造成干扰。
 */
@Composable
fun LauncherTopBar(
    destination: NavDestination,
    searchQuery: String,
    preferences: LauncherPreferences,
    isEditing: Boolean,
    onExitEditing: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLayoutModeChange: (LayoutMode) -> Unit,
    onSortOrderChange: (AppSortOrder) -> Unit,
    onAllPackagesFilterChange: (AllPackagesFilter) -> Unit,
    onToggleIncludeHiddenInAllPackages: () -> Unit,
    onToggleShowSystemInHome: () -> Unit,
    onRefreshCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TitleBar(
        modifier = modifier.fillMaxWidth(),
        titleAlignment = TitleAlignment.Center,
        trailingGap = 8.dp,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    onSearch = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        },
        trailingActions = {
            if (isEditing) {
                // 编辑模式下收起布局切换与「更多」入口，只保留退出编辑的明确出口
                Button(
                    onClick = onExitEditing,
                    size = ButtonDefaults.Small,
                ) {
                    Text(stringResource(R.string.action_done))
                }
            } else {
                LayoutModeSegments(
                    layoutMode = preferences.layoutMode,
                    onSelect = onLayoutModeChange,
                )
                MoreMenuButton(
                    destination = destination,
                    preferences = preferences,
                    onSortOrderChange = onSortOrderChange,
                    onAllPackagesFilterChange = onAllPackagesFilterChange,
                    onToggleIncludeHiddenInAllPackages = onToggleIncludeHiddenInAllPackages,
                    onToggleShowSystemInHome = onToggleShowSystemInHome,
                    onRefreshCatalog = onRefreshCatalog,
                )
            }
        },
    )
}

@Composable
private fun LayoutModeSegments(
    layoutMode: LayoutMode,
    onSelect: (LayoutMode) -> Unit,
) {
    val size = SegmentControlDefaults.Small
    SegmentControl(
        modifier = Modifier
            .width(LAYOUT_SEGMENT_WIDTH)
            .height(size.height),
        cornerRadius = size.containerCornerRadius(),
    ) {
        SegmentItem(
            selected = layoutMode == LayoutMode.GRID,
            onClick = { onSelect(LayoutMode.GRID) },
            title = { Text(stringResource(R.string.layout_grid)) },
            contentPadding = size.itemContentPadding(),
            textStyle = size.textStyle(),
        )
        SegmentItem(
            selected = layoutMode == LayoutMode.LIST,
            onClick = { onSelect(LayoutMode.LIST) },
            title = { Text(stringResource(R.string.layout_list)) },
            contentPadding = size.itemContentPadding(),
            textStyle = size.textStyle(),
        )
    }
}

/**
 * 单个「更多」按钮：排序、过滤等选项在此浮窗及其二级菜单中完成选择。
 */
@Composable
private fun MoreMenuButton(
    destination: NavDestination,
    preferences: LauncherPreferences,
    onSortOrderChange: (AppSortOrder) -> Unit,
    onAllPackagesFilterChange: (AllPackagesFilter) -> Unit,
    onToggleIncludeHiddenInAllPackages: () -> Unit,
    onToggleShowSystemInHome: () -> Unit,
    onRefreshCatalog: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var activeSubMenu by remember { mutableStateOf<MoreSubMenu?>(null) }
    fun closeAll() {
        activeSubMenu = null
        open = false
    }
    fun toggleSubMenu(menu: MoreSubMenu) {
        activeSubMenu = if (activeSubMenu == menu) null else menu
    }

    val currentSortLabel = remember(preferences.sortOrder) {
        SORT_OPTIONS.first { it.first == preferences.sortOrder }.second
    }
    val currentFilterLabel = remember(preferences.allPackagesFilter) {
        FILTER_OPTIONS.first { it.first == preferences.allPackagesFilter }.second
    }

    Box {
        IconButton(
            onClick = { open = true },
            size = IconButtonDefaults.Small,
            // 透明容器：更多入口是辅助操作，避免与搜索栏争夺视觉焦点
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color.Transparent,
                contentColor = PicoTheme.colorScheme.labelPrimary,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = stringResource(R.string.cd_more_menu),
                modifier = Modifier.size(18.dp),
            )
        }
        if (open) {
            AppPopupTheme {
                Menu(onDismissRequest = ::closeAll) {
                    MoreSubMenuRow(
                        title = stringResource(R.string.menu_section_sort),
                        subtitle = stringResource(currentSortLabel),
                        leadingIconRes = R.drawable.ic_sort,
                        expanded = activeSubMenu == MoreSubMenu.SORT,
                        onToggle = { toggleSubMenu(MoreSubMenu.SORT) },
                        onDismissSubMenu = { activeSubMenu = null },
                    ) {
                        SORT_OPTIONS.forEach { (order, labelRes) ->
                            CheckableMenuItem(
                                label = stringResource(labelRes),
                                selected = preferences.sortOrder == order,
                                onClick = {
                                    onSortOrderChange(order)
                                    closeAll()
                                },
                            )
                        }
                    }

                    if (destination == NavDestination.All) {
                        MenuDivider()
                        MenuItem(
                            title = { Text(stringResource(R.string.toggle_include_system_in_home)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_system_app),
                                    contentDescription = null,
                                    tint = PicoTheme.colorScheme.labelPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = if (preferences.showSystemAppsInAll) {
                                { Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = PicoTheme.colorScheme.labelPrimary,
                                modifier = Modifier.size(18.dp),
                            ) }
                            } else {
                                null
                            },
                            onClick = {
                                onToggleShowSystemInHome()
                                closeAll()
                            },
                        )
                    }

                    if (destination == NavDestination.AllPackages) {
                        MenuDivider()
                        MoreSubMenuRow(
                            title = stringResource(R.string.menu_filter_packages),
                            subtitle = stringResource(currentFilterLabel),
                            leadingIconRes = R.drawable.ic_filter,
                            expanded = activeSubMenu == MoreSubMenu.PACKAGE_FILTER,
                            onToggle = { toggleSubMenu(MoreSubMenu.PACKAGE_FILTER) },
                            onDismissSubMenu = { activeSubMenu = null },
                        ) {
                            FILTER_OPTIONS.forEach { (filter, labelRes) ->
                                CheckableMenuItem(
                                    label = stringResource(labelRes),
                                    selected = preferences.allPackagesFilter == filter,
                                    onClick = {
                                        onAllPackagesFilterChange(filter)
                                        closeAll()
                                    },
                                )
                            }
                        }
                        MenuItem(
                            title = { Text(stringResource(R.string.toggle_include_hidden_all_packages)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_eye_off),
                                    contentDescription = null,
                                    tint = PicoTheme.colorScheme.labelPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = if (preferences.includeHiddenInAllPackages) {
                                { Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = PicoTheme.colorScheme.labelPrimary,
                                modifier = Modifier.size(18.dp),
                            ) }
                            } else {
                                null
                            },
                            onClick = {
                                onToggleIncludeHiddenInAllPackages()
                                closeAll()
                            },
                        )
                    }

                    MenuDivider()
                    MenuItem(
                        title = { Text(stringResource(R.string.action_refresh_catalog)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = null,
                                tint = PicoTheme.colorScheme.labelPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            onRefreshCatalog()
                            closeAll()
                        },
                    )
                }
            }
        }
    }
}

/**
 * 带当前值副标题的二级菜单入口：点击在右侧展开子菜单，子菜单收起时主菜单保持打开。
 */
@Composable
private fun MoreSubMenuRow(
    title: String,
    subtitle: String,
    @DrawableRes leadingIconRes: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismissSubMenu: () -> Unit,
    subMenuContent: @Composable ColumnScope.() -> Unit,
) {
    MenuItem(
        title = { Text(title) },
        subtitle = {
            Text(
                text = subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(leadingIconRes),
                contentDescription = null,
                tint = PicoTheme.colorScheme.labelPrimary,
                modifier = Modifier.size(18.dp),
            )
        },
        trailingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = PicoTheme.colorScheme.labelSecondary,
                modifier = Modifier.size(18.dp),
            )
        },
        onClick = onToggle,
        subMenu = {
            if (expanded) {
                SubMenu(
                    onDismissRequest = onDismissSubMenu,
                    // 顶栏「更多」固定在窗口右上角，子菜单一律向左展开，避免飞出可视区域
                    positionProvider = rememberSubMenuPositionProvider(
                        HorizontalPlacement.toStartOf(offset = 8.dp)
                    ),
                ) {
                    subMenuContent()
                }
            }
        },
    )
}

@Composable
private fun CheckableMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    MenuItem(
        title = { Text(label) },
        trailingIcon = if (selected) {
            { Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = PicoTheme.colorScheme.labelPrimary,
                modifier = Modifier.size(18.dp),
            ) }
        } else {
            null
        },
        onClick = onClick,
    )
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
}
