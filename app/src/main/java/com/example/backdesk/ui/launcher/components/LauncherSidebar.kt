package com.example.backdesk.ui.launcher.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backdesk.R
import com.example.backdesk.core.customization.model.AppCategory
import com.example.backdesk.core.customization.model.NavCounts
import com.example.backdesk.core.customization.model.NavDestination
import com.example.backdesk.domain.model.LauncherCategorySummary
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SideNavigation
import com.pico.spatial.ui.design.SideNavigationItem
import com.pico.spatial.ui.design.SideNavigationSection
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.menu.Menu
import com.pico.spatial.ui.design.menu.MenuItem
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * 左侧 SpatialUI SideNavigation：组织应用库、自定义多分类及高级/开发者预设视图。
 */
@Composable
fun LauncherSidebar(
    selectedDestination: NavDestination,
    navCounts: NavCounts,
    categories: List<LauncherCategorySummary>,
    onSelectDestination: (NavDestination) -> Unit,
    onCreateCategory: () -> Unit,
    onRenameCategory: (AppCategory) -> Unit,
    onDeleteCategory: (AppCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    SideNavigation(
        modifier = modifier
            .width(256.dp)
            .fillMaxHeight(),
        header = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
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
                SidebarNavRow(
                    label = stringResource(R.string.nav_all_apps),
                    iconRes = R.drawable.ic_apps,
                    count = navCounts.all,
                    selected = selectedDestination == NavDestination.All,
                    onClick = { onSelectDestination(NavDestination.All) },
                )
                SidebarNavRow(
                    label = stringResource(R.string.nav_user_apps),
                    iconRes = R.drawable.ic_user_app,
                    count = navCounts.user,
                    selected = selectedDestination == NavDestination.User,
                    onClick = { onSelectDestination(NavDestination.User) },
                )
                SidebarNavRow(
                    label = stringResource(R.string.nav_system_apps),
                    iconRes = R.drawable.ic_system_app,
                    count = navCounts.system,
                    selected = selectedDestination == NavDestination.System,
                    onClick = { onSelectDestination(NavDestination.System) },
                )
                SidebarNavRow(
                    label = stringResource(R.string.nav_pinned),
                    iconRes = R.drawable.ic_pin,
                    count = navCounts.pinned,
                    selected = selectedDestination == NavDestination.Pinned,
                    onClick = { onSelectDestination(NavDestination.Pinned) },
                )
                SidebarNavRow(
                    label = stringResource(R.string.nav_recent),
                    iconRes = R.drawable.ic_history,
                    count = navCounts.recent,
                    selected = selectedDestination == NavDestination.Recent,
                    onClick = { onSelectDestination(NavDestination.Recent) },
                )
            }
        }

        SideNavigationSection(
            title = { Text(stringResource(R.string.sidebar_section_categories)) },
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
                Button(
                    onClick = onCreateCategory,
                    size = ButtonDefaults.Small,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_plus),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.action_new_category), maxLines = 1)
                }
            }
        }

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
                SidebarNavRow(
                    label = stringResource(R.string.nav_hidden_apps),
                    iconRes = R.drawable.ic_eye_off,
                    count = navCounts.hidden,
                    selected = selectedDestination == NavDestination.Hidden,
                    onClick = { onSelectDestination(NavDestination.Hidden) },
                )
            }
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
                        Menu(onDismissRequest = { menuOpen = false }) {
                            MenuItem(
                                title = { Text(stringResource(R.string.action_rename)) },
                                leadingIcon = {
                                    Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(18.dp))
                                },
                                onClick = {
                                    menuOpen = false
                                    onRename()
                                },
                            )
                            MenuItem(
                                title = { Text(stringResource(R.string.action_delete)) },
                                leadingIcon = {
                                    Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(18.dp))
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
        },
    ) {
        Text(
            text = summary.category.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
