package com.example.backdesk.core.customization.model

data class LauncherPreferences(
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val sortOrder: AppSortOrder = AppSortOrder.NAME_ASC,
    // 默认在“全部应用”中同时展示用户应用与系统应用，避免与“用户应用”重复
    val showSystemAppsInAll: Boolean = true,
    val allPackagesFilter: AllPackagesFilter = AllPackagesFilter.ALL,
    val includeHiddenInAllPackages: Boolean = true,
    // 默认隐藏包名：普通使用场景下应用名称已足够，仅开发者排查时按需开启
    val showPackageNames: Boolean = false,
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
