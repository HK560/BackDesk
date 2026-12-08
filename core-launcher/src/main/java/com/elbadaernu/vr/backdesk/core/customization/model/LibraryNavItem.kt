package com.elbadaernu.vr.backdesk.core.customization.model

/**
 * 侧边栏「应用库」分组中的预设导航入口。
 *
 * 设置页允许逐项开关这些入口的可见性，因此需要独立的可持久化标识；
 * 持久化时仅保存枚举名，避免直接序列化 [NavDestination] 密封层级。
 * 枚举声明顺序即侧边栏展示顺序。
 */
enum class LibraryNavItem(val destination: NavDestination) {
    ALL(NavDestination.All),
    USER(NavDestination.User),
    SYSTEM(NavDestination.System),
    PINNED(NavDestination.Pinned),
    RECENT(NavDestination.Recent),
    ;

    companion object {
        /** 默认全部展示，与引入该偏好前的既有行为保持一致。 */
        val DEFAULT_VISIBLE: Set<LibraryNavItem> = entries.toSet()

        fun fromDestination(destination: NavDestination): LibraryNavItem? =
            entries.firstOrNull { it.destination == destination }
    }
}
