package com.elbadaernu.vr.backdesk.core.customization.model

data class LauncherPreferences(
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val sortOrder: AppSortOrder = AppSortOrder.NAME_ASC,
    // 默认在“全部应用”中同时展示用户应用与系统应用，避免与“用户应用”重复
    val showSystemAppsInAll: Boolean = true,
    val allPackagesFilter: AllPackagesFilter = AllPackagesFilter.ALL,
    val includeHiddenInAllPackages: Boolean = true,
    // 默认隐藏包名：普通使用场景下应用名称已足够，仅开发者排查时按需开启
    val showPackageNames: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    // 默认展示「高级与开发者」分组，关闭后侧边栏只保留日常视图
    val showAdvancedSection: Boolean = true,
    // 侧边栏「应用库」分组中可见的入口；至少保留一项，避免分组整体消失
    val visibleLibraryNavItems: Set<LibraryNavItem> = LibraryNavItem.DEFAULT_VISIBLE,
)

data class LauncherStateSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val categories: List<AppCategory> = emptyList(),
    val overrides: Map<String, AppOverride> = emptyMap(),
    val preferences: LauncherPreferences = LauncherPreferences(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 2
    }
}
