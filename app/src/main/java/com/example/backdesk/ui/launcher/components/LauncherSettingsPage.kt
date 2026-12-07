package com.example.backdesk.ui.launcher.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backdesk.R
import com.example.backdesk.core.customization.model.AppSortOrder
import com.example.backdesk.core.customization.model.LauncherPreferences
import com.example.backdesk.core.customization.model.LayoutMode
import com.pico.spatial.ui.design.HorizontalDivider
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SegmentControl
import com.pico.spatial.ui.design.SegmentControlDefaults
import com.pico.spatial.ui.design.SegmentItem
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TitleAlignment
import com.pico.spatial.ui.design.TitleBar
import com.pico.spatial.ui.design.containerCornerRadius
import com.pico.spatial.ui.design.itemContentPadding
import com.pico.spatial.ui.design.textStyle
import com.pico.spatial.ui.design.windows.Sheet

/** 分组卡片圆角：组内多行共用一张卡片，仅外层保留圆角。 */
private val SETTINGS_GROUP_RADIUS = 16.dp

/**
 * 高级设置页面：从侧边栏左下角设置按钮进入，占用右侧内容区完整高度。
 *
 * 用页面而非 Sheet，是因为 Sheet 的内容可视高度有限（本窗口中约 200dp），分组设置需要滚动才可见。
 * 版式对齐系统设置的习惯：**同一分组内的设置项贴合为一张卡片**，行间用细分割线区分；
 * 不同分组各有独立卡片与间距。所有开关与选项都映射到 [LauncherPreferences]，由 ViewModel 持久化。
 */
@Composable
fun LauncherSettingsPage(
    preferences: LauncherPreferences,
    packageCount: Int,
    hiddenPackageCount: Int,
    onToggleShowSystemAppsInAll: () -> Unit,
    onToggleShowPackageNames: () -> Unit,
    onToggleIncludeHiddenInAllPackages: () -> Unit,
    onLayoutModeChange: (LayoutMode) -> Unit,
    onSortOrderChange: (AppSortOrder) -> Unit,
    onRefreshCatalog: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    Column(modifier = modifier.fillMaxSize()) {
        TitleBar(
            modifier = Modifier.fillMaxWidth(),
            titleAlignment = TitleAlignment.Center,
            leadingActions = {
                // 返回放在 leading，符合系统设置「进入下一级页面」的习惯
                IconButton(
                    onClick = onBack,
                    size = IconButtonDefaults.Small,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PicoTheme.colorScheme.labelPrimary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_left),
                        contentDescription = stringResource(R.string.action_back),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            title = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.settings_page_title),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.settings_page_subtitle),
                        style = PicoTheme.typography.labelMedium,
                        color = PicoTheme.colorScheme.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SettingsSection(title = stringResource(R.string.settings_section_library)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.toggle_include_system_in_home),
                        supporting = stringResource(R.string.settings_show_system_apps_hint),
                        checked = preferences.showSystemAppsInAll,
                        onToggle = onToggleShowSystemAppsInAll,
                    )
                    SettingsRowDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_package_names),
                        supporting = stringResource(R.string.settings_show_package_names_hint),
                        checked = preferences.showPackageNames,
                        onToggle = onToggleShowPackageNames,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_view)) {
                    SettingsLayoutRow(
                        layoutMode = preferences.layoutMode,
                        onLayoutModeChange = onLayoutModeChange,
                    )
                    SettingsRowDivider()
                    SettingsOptionRow(
                        title = stringResource(R.string.sort_name_asc),
                        selected = preferences.sortOrder == AppSortOrder.NAME_ASC,
                        onClick = { onSortOrderChange(AppSortOrder.NAME_ASC) },
                    )
                    SettingsRowDivider()
                    SettingsOptionRow(
                        title = stringResource(R.string.sort_recent_used),
                        selected = preferences.sortOrder == AppSortOrder.RECENT_USED,
                        onClick = { onSortOrderChange(AppSortOrder.RECENT_USED) },
                    )
                    SettingsRowDivider()
                    SettingsOptionRow(
                        title = stringResource(R.string.sort_install_time),
                        selected = preferences.sortOrder == AppSortOrder.INSTALL_TIME,
                        onClick = { onSortOrderChange(AppSortOrder.INSTALL_TIME) },
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SettingsSection(title = stringResource(R.string.settings_section_developer)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.toggle_include_hidden_all_packages),
                        supporting = stringResource(R.string.settings_include_hidden_hint),
                        checked = preferences.includeHiddenInAllPackages,
                        onToggle = onToggleIncludeHiddenInAllPackages,
                    )
                    SettingsRowDivider()
                    SettingsActionRow(
                        title = stringResource(R.string.action_refresh_catalog),
                        onClick = onRefreshCatalog,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_about)) {
                    SettingsInfoRow(
                        title = stringResource(R.string.settings_catalog_stats_title),
                        value = stringResource(
                            R.string.settings_catalog_stats,
                            packageCount,
                            hiddenPackageCount,
                        ),
                    )
                    SettingsRowDivider()
                    SettingsInfoRow(
                        title = stringResource(R.string.settings_version),
                        value = versionName,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = PicoTheme.typography.labelMedium,
            color = PicoTheme.colorScheme.labelSecondary,
            modifier = Modifier.padding(start = 8.dp),
        )
        // 组内行贴合为一张卡片：只在外层裁剪圆角，行本身使用矩形形状，行间靠细分隔线区分
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SETTINGS_GROUP_RADIUS)),
            content = content,
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    supporting: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    // 整行可切换：VR 射线点击落在小尺寸开关本体上命中成本高，整行 toggleable 更稳
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onToggle() },
            ),
        shape = RectangleShape,
        headlineContent = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = supporting,
                style = PicoTheme.typography.bodySmall,
                color = PicoTheme.colorScheme.labelSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = null)
        },
    )
}

@Composable
private fun SettingsLayoutRow(
    layoutMode: LayoutMode,
    onLayoutModeChange: (LayoutMode) -> Unit,
) {
    val size = SegmentControlDefaults.Small
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        headlineContent = {
            Text(
                text = stringResource(R.string.settings_layout_mode),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SegmentControl(
                modifier = Modifier
                    .width(168.dp)
                    .height(size.height),
                cornerRadius = size.containerCornerRadius(),
            ) {
                SegmentItem(
                    selected = layoutMode == LayoutMode.GRID,
                    onClick = { onLayoutModeChange(LayoutMode.GRID) },
                    title = { Text(stringResource(R.string.layout_grid)) },
                    contentPadding = size.itemContentPadding(),
                    textStyle = size.textStyle(),
                )
                SegmentItem(
                    selected = layoutMode == LayoutMode.LIST,
                    onClick = { onLayoutModeChange(LayoutMode.LIST) },
                    title = { Text(stringResource(R.string.layout_list)) },
                    contentPadding = size.itemContentPadding(),
                    textStyle = size.textStyle(),
                )
            }
        },
    )
}

@Composable
private fun SettingsOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RectangleShape,
        headlineContent = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = if (selected) {
            {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RectangleShape,
        headlineContent = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = PicoTheme.colorScheme.labelSecondary,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
private fun SettingsInfoRow(
    title: String,
    value: String,
) {
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        headlineContent = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Text(
                text = value,
                style = PicoTheme.typography.labelMedium,
                color = PicoTheme.colorScheme.labelSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}
