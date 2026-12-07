package com.example.backdesk.core.customization.model

data class LauncherPreferences(
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val sortOrder: AppSortOrder = AppSortOrder.NAME_ASC,
    val showSystemAppsInAll: Boolean = false,
    val allPackagesFilter: AllPackagesFilter = AllPackagesFilter.ALL,
    val includeHiddenInAllPackages: Boolean = true,
)

data class LauncherStateSnapshot(
    val schemaVersion: Int = 1,
    val categories: List<AppCategory> = emptyList(),
    val overrides: Map<String, AppOverride> = emptyMap(),
    val preferences: LauncherPreferences = LauncherPreferences(),
)
