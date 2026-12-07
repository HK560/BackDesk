package com.example.backdesk.ui.launcher.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backdesk.R
import com.example.backdesk.core.customization.model.AllPackagesFilter
import com.example.backdesk.core.customization.model.AppSortOrder
import com.example.backdesk.core.customization.model.LauncherPreferences
import com.example.backdesk.core.customization.model.LayoutMode
import com.example.backdesk.core.customization.model.NavDestination
import com.example.backdesk.domain.model.LauncherCategorySummary
import com.example.backdesk.platform.AndroidAppLocaleController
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

/**
 * 右侧顶部栏：当前视图标题、实时搜索、Grid/List 切换、排序、开发者包过滤与多语言工具菜单。
 */
@Composable
fun LauncherTopBar(
    destination: NavDestination,
    categories: List<LauncherCategorySummary>,
    itemCount: Int,
    searchQuery: String,
    preferences: LauncherPreferences,
    currentLanguageTag: String?,
    onSearchQueryChange: (String) -> Unit,
    onLayoutModeChange: (LayoutMode) -> Unit,
    onSortOrderChange: (AppSortOrder) -> Unit,
    onAllPackagesFilterChange: (AllPackagesFilter) -> Unit,
    onToggleIncludeHiddenInAllPackages: () -> Unit,
    onToggleShowSystemInHome: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onLanguageSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val destinationTitle = resolveDestinationTitle(destination, categories)
    val countText = if (itemCount == 1) {
        stringResource(R.string.title_apps_count_one)
    } else {
        stringResource(R.string.title_apps_count_many, itemCount)
    }

    TitleBar(
        modifier = modifier.fillMaxWidth(),
        titleAlignment = TitleAlignment.Center,
        trailingGap = 8.dp,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = destinationTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = countText,
                        style = PicoTheme.typography.labelMedium,
                        color = PicoTheme.colorScheme.labelSecondary,
                        maxLines = 1,
                    )
                }
                SearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    onSearch = onSearchQueryChange,
                    modifier = Modifier.width(230.dp),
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
            LayoutModeSegments(
                layoutMode = preferences.layoutMode,
                onSelect = onLayoutModeChange,
            )
            SortMenuButton(
                currentOrder = preferences.sortOrder,
                onSelectOrder = onSortOrderChange,
            )
            if (destination == NavDestination.AllPackages) {
                AllPackagesFilterMenuButton(
                    currentFilter = preferences.allPackagesFilter,
                    includeHidden = preferences.includeHiddenInAllPackages,
                    onSelectFilter = onAllPackagesFilterChange,
                    onToggleIncludeHidden = onToggleIncludeHiddenInAllPackages,
                )
            }
            ToolsAndLanguageMenuButton(
                showSystemInHome = preferences.showSystemAppsInAll,
                currentLanguageTag = currentLanguageTag,
                onToggleShowSystemInHome = onToggleShowSystemInHome,
                onRefreshCatalog = onRefreshCatalog,
                onLanguageSelected = onLanguageSelected,
            )
        },
    )
}

@Composable
private fun resolveDestinationTitle(
    destination: NavDestination,
    categories: List<LauncherCategorySummary>,
): String = when (destination) {
    NavDestination.All -> stringResource(R.string.nav_all_apps)
    NavDestination.User -> stringResource(R.string.nav_user_apps)
    NavDestination.System -> stringResource(R.string.nav_system_apps)
    NavDestination.Pinned -> stringResource(R.string.nav_pinned)
    NavDestination.Recent -> stringResource(R.string.nav_recent)
    NavDestination.AllPackages -> stringResource(R.string.nav_all_packages)
    NavDestination.Hidden -> stringResource(R.string.nav_hidden_apps)
    is NavDestination.Category -> categories
        .firstOrNull { it.category.id == destination.categoryId }
        ?.category
        ?.name
        ?: stringResource(R.string.nav_all_apps)
}

@Composable
private fun LayoutModeSegments(
    layoutMode: LayoutMode,
    onSelect: (LayoutMode) -> Unit,
) {
    val size = SegmentControlDefaults.Small
    SegmentControl(
        modifier = Modifier.height(size.height),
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

@Composable
private fun SortMenuButton(
    currentOrder: AppSortOrder,
    onSelectOrder: (AppSortOrder) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, size = IconButtonDefaults.Small) {
            Icon(
                painter = painterResource(R.drawable.ic_sort),
                contentDescription = stringResource(R.string.cd_sort_menu),
                modifier = Modifier.size(18.dp),
            )
        }
        if (open) {
            Menu(onDismissRequest = { open = false }) {
                val options = listOf(
                    AppSortOrder.NAME_ASC to R.string.sort_name_asc,
                    AppSortOrder.RECENT_USED to R.string.sort_recent_used,
                    AppSortOrder.INSTALL_TIME to R.string.sort_install_time,
                )
                options.forEach { (order, labelRes) ->
                    MenuItem(
                        title = { Text(stringResource(labelRes)) },
                        trailingIcon = if (currentOrder == order) {
                            { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                        onClick = {
                            onSelectOrder(order)
                            open = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AllPackagesFilterMenuButton(
    currentFilter: AllPackagesFilter,
    includeHidden: Boolean,
    onSelectFilter: (AllPackagesFilter) -> Unit,
    onToggleIncludeHidden: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, size = IconButtonDefaults.Small) {
            Icon(
                painter = painterResource(R.drawable.ic_filter),
                contentDescription = stringResource(R.string.cd_filter_menu),
                modifier = Modifier.size(18.dp),
            )
        }
        if (open) {
            Menu(onDismissRequest = { open = false }) {
                val options = listOf(
                    AllPackagesFilter.ALL to R.string.filter_all_packages,
                    AllPackagesFilter.LAUNCHABLE_ONLY to R.string.filter_launchable_only,
                    AllPackagesFilter.NON_LAUNCHER_ONLY to R.string.filter_non_launcher_only,
                    AllPackagesFilter.NO_UI_ONLY to R.string.filter_no_ui_only,
                )
                options.forEach { (filter, labelRes) ->
                    MenuItem(
                        title = { Text(stringResource(labelRes)) },
                        trailingIcon = if (currentFilter == filter) {
                            { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                        onClick = {
                            onSelectFilter(filter)
                            open = false
                        },
                    )
                }
                MenuItem(
                    title = { Text(stringResource(R.string.toggle_include_hidden_all_packages)) },
                    trailingIcon = if (includeHidden) {
                        { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    onClick = {
                        onToggleIncludeHidden()
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ToolsAndLanguageMenuButton(
    showSystemInHome: Boolean,
    currentLanguageTag: String?,
    onToggleShowSystemInHome: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onLanguageSelected: (String?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var languageOpen by remember { mutableStateOf(false) }
    fun closeAll() {
        languageOpen = false
        open = false
    }

    Box {
        IconButton(onClick = { open = true }, size = IconButtonDefaults.Small) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.cd_tools_menu),
                modifier = Modifier.size(18.dp),
            )
        }
        if (open) {
            Menu(onDismissRequest = ::closeAll) {
                MenuItem(
                    title = { Text(stringResource(R.string.toggle_include_system_in_home)) },
                    trailingIcon = if (showSystemInHome) {
                        { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    onClick = {
                        onToggleShowSystemInHome()
                        closeAll()
                    },
                )
                MenuItem(
                    title = { Text(stringResource(R.string.action_refresh_catalog)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp)) },
                    onClick = {
                        onRefreshCatalog()
                        closeAll()
                    },
                )
                MenuItem(
                    title = { Text(stringResource(R.string.menu_language)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_language), null, Modifier.size(18.dp)) },
                    trailingIcon = { Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(18.dp)) },
                    onClick = { languageOpen = !languageOpen },
                    subMenu = {
                        if (languageOpen) {
                            SubMenu(
                                onDismissRequest = { languageOpen = false },
                                positionProvider = rememberSubMenuPositionProvider(
                                    HorizontalPlacement.toEndOf(offset = 8.dp)
                                ),
                            ) {
                                val languages = listOf(
                                    null to R.string.lang_system,
                                    AndroidAppLocaleController.TAG_ENGLISH to R.string.lang_english,
                                    AndroidAppLocaleController.TAG_CHINESE to R.string.lang_chinese,
                                )
                                languages.forEach { (tag, labelRes) ->
                                    MenuItem(
                                        title = { Text(stringResource(labelRes)) },
                                        trailingIcon = if (currentLanguageTag == tag) {
                                            { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp)) }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            onLanguageSelected(tag)
                                            closeAll()
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}
