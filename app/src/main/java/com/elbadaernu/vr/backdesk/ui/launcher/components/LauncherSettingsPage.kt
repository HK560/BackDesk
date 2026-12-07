package com.elbadaernu.vr.backdesk.ui.launcher.components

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.ThemeMode
import com.elbadaernu.vr.backdesk.platform.AndroidAppLocaleController
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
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
import com.pico.spatial.ui.design.windows.AlertDialog
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/** 分组卡片圆角：组内多行共用一张卡片，仅外层保留圆角。 */
private val SETTINGS_GROUP_RADIUS = 16.dp

private val LANGUAGE_OPTIONS = listOf(
    null to R.string.lang_system,
    AndroidAppLocaleController.TAG_ENGLISH to R.string.lang_english,
    AndroidAppLocaleController.TAG_CHINESE to R.string.lang_chinese,
)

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
    currentLanguageTag: String?,
    onToggleShowSystemAppsInAll: () -> Unit,
    onToggleShowPackageNames: () -> Unit,
    onToggleIncludeHiddenInAllPackages: () -> Unit,
    onToggleShowAdvancedSection: () -> Unit,
    onLayoutModeChange: (LayoutMode) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageSelected: (String?) -> Unit,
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
                    SettingsRowDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_more_apps),
                        supporting = stringResource(R.string.settings_show_more_apps_hint),
                        checked = preferences.showAdvancedSection,
                        onToggle = onToggleShowAdvancedSection,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_view)) {
                    SettingsLayoutRow(
                        layoutMode = preferences.layoutMode,
                        onLayoutModeChange = onLayoutModeChange,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                    SettingsThemeRow(
                        themeMode = preferences.themeMode,
                        onThemeModeChange = onThemeModeChange,
                    )
                    SettingsRowDivider()
                    SettingsLanguageRow(
                        currentLanguageTag = currentLanguageTag,
                        onLanguageSelected = onLanguageSelected,
                    )
                }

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
private fun SettingsThemeRow(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    var dialogOpen by remember { mutableStateOf(false) }
    val labelRes = when (themeMode) {
        ThemeMode.AUTO -> R.string.theme_auto
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

    SettingsChoiceRow(
        title = stringResource(R.string.settings_theme_mode),
        currentLabel = stringResource(labelRes),
        onClick = { dialogOpen = true },
    )

    if (dialogOpen) {
        SettingsChoiceDialog(
            title = stringResource(R.string.settings_theme_mode),
            options = ThemeMode.values().map { mode ->
                SettingsChoice(
                    label = stringResource(
                        when (mode) {
                            ThemeMode.AUTO -> R.string.theme_auto
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        }
                    ),
                    selected = themeMode == mode,
                    onSelect = {
                        onThemeModeChange(mode)
                        dialogOpen = false
                    },
                )
            },
            onDismiss = { dialogOpen = false },
        )
    }
}

@Composable
private fun SettingsLanguageRow(
    currentLanguageTag: String?,
    onLanguageSelected: (String?) -> Unit,
) {
    var dialogOpen by remember { mutableStateOf(false) }
    val currentLabelRes = remember(currentLanguageTag) {
        LANGUAGE_OPTIONS.firstOrNull { it.first == currentLanguageTag }?.second ?: R.string.lang_system
    }

    SettingsChoiceRow(
        title = stringResource(R.string.menu_language),
        currentLabel = stringResource(currentLabelRes),
        onClick = { dialogOpen = true },
    )

    if (dialogOpen) {
        SettingsChoiceDialog(
            title = stringResource(R.string.menu_language),
            options = LANGUAGE_OPTIONS.map { (tag, labelRes) ->
                SettingsChoice(
                    label = stringResource(labelRes),
                    selected = currentLanguageTag == tag,
                    onSelect = {
                        onLanguageSelected(tag)
                        dialogOpen = false
                    },
                )
            },
            onDismiss = { dialogOpen = false },
        )
    }
}

/** 单选项行：行尾展示当前值，点击后由调用方弹出独立选择对话框。 */
@Composable
private fun SettingsChoiceRow(
    title: String,
    currentLabel: String,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = currentLabel,
                    style = PicoTheme.typography.labelMedium,
                    color = PicoTheme.colorScheme.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = PicoTheme.colorScheme.labelSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
    )
}

private data class SettingsChoice(
    val label: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)

@Composable
private fun SettingsChoiceDialog(
    title: String,
    options: List<SettingsChoice>,
    onDismiss: () -> Unit,
) {
    // 系统材质弹窗固定为白色底，继续用浅色主题保证文字与勾选图标可读
    AppPopupTheme {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { option ->
                        SettingsChoiceDialogRow(
                            label = option.label,
                            selected = option.selected,
                            onClick = option.onSelect,
                        )
                    }
                }
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(onClick = onDismiss, size = ButtonDefaults.Small) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            },
        )
    }
}

@Composable
private fun SettingsChoiceDialogRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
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
