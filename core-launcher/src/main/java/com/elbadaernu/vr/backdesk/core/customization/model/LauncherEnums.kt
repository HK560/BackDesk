package com.elbadaernu.vr.backdesk.core.customization.model

enum class LayoutMode {
    GRID,
    LIST,
}

enum class AppSortOrder {
    NAME_ASC,
    RECENT_USED,
    INSTALL_TIME,
}

/**
 * 开发者视图 AllPackages 下的二次过滤条件。
 */
enum class AllPackagesFilter {
    ALL,
    LAUNCHABLE_ONLY,
    NON_LAUNCHER_ONLY,
    NO_UI_ONLY,
}

/**
 * 应用外观主题：AUTO 跟随系统深浅色，其余为固定模式。
 */
enum class ThemeMode {
    AUTO,
    LIGHT,
    DARK,
}
