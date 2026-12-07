package com.example.backdesk.core.customization.engine

import com.example.backdesk.core.customization.model.AllPackagesFilter
import com.example.backdesk.core.customization.model.AppSortOrder
import com.example.backdesk.core.customization.model.LauncherPreferences
import com.example.backdesk.core.customization.model.LauncherStateSnapshot
import com.example.backdesk.core.customization.model.NavCounts
import com.example.backdesk.core.customization.model.NavDestination
import com.example.backdesk.core.customization.model.ResolvedAppItem
import com.example.backdesk.core.model.AppLaunchKind
import com.example.backdesk.core.model.AppType
import com.example.backdesk.core.model.IconSource
import com.example.backdesk.core.model.InstalledApp

/**
 * 纯函数启动器查询、合成、筛选与排序引擎，无 Android Context 依赖。
 */
object LauncherQueryEngine {

    /**
     * 将系统应用快照与个性化配置合成，并按导航目标、子过滤条件、搜索关键字及排序规则输出最终列表。
     */
    fun resolveAndFilter(
        apps: List<InstalledApp>,
        snapshot: LauncherStateSnapshot,
        destination: NavDestination,
        query: String,
    ): List<ResolvedAppItem> {
        val validCategoryIds = snapshot.categories.map { it.id }.toSet()
        val normalizedQuery = query.trim()

        return apps
            .asSequence()
            .map { app -> resolveItem(app, snapshot, validCategoryIds) }
            .filter { item -> matchesDestination(item, destination, snapshot.preferences) }
            .filter { item -> matchesQuery(item, normalizedQuery) }
            .sortedWith { a, b ->
                compareItems(
                    a = a,
                    b = b,
                    sortOrder = snapshot.preferences.sortOrder,
                    destination = destination,
                )
            }
            .toList()
    }

    /**
     * 统计各个导航目的地的有效应用数量，用于侧边栏实时计数显示。
     */
    fun computeCounts(
        apps: List<InstalledApp>,
        snapshot: LauncherStateSnapshot,
    ): NavCounts {
        val validCategoryIds = snapshot.categories.map { it.id }.toSet()
        val resolved = apps.map { resolveItem(it, snapshot, validCategoryIds) }

        val categoryCounts = mutableMapOf<String, Int>()
        snapshot.categories.forEach { categoryCounts[it.id] = 0 }

        var allCount = 0
        var userCount = 0
        var systemCount = 0
        var pinnedCount = 0
        var recentCount = 0
        var allPackagesCount = 0
        var hiddenCount = 0

        resolved.forEach { item ->
            if (matchesDestination(item, NavDestination.All, snapshot.preferences)) allCount++
            if (matchesDestination(item, NavDestination.User, snapshot.preferences)) userCount++
            if (matchesDestination(item, NavDestination.System, snapshot.preferences)) systemCount++
            if (matchesDestination(item, NavDestination.Pinned, snapshot.preferences)) pinnedCount++
            if (matchesDestination(item, NavDestination.Recent, snapshot.preferences)) recentCount++
            if (matchesDestination(item, NavDestination.AllPackages, snapshot.preferences)) allPackagesCount++
            if (matchesDestination(item, NavDestination.Hidden, snapshot.preferences)) hiddenCount++

            if (!item.isHidden) {
                item.categoryIds.forEach { cid ->
                    categoryCounts[cid] = (categoryCounts[cid] ?: 0) + 1
                }
            }
        }

        return NavCounts(
            all = allCount,
            user = userCount,
            system = systemCount,
            pinned = pinnedCount,
            recent = recentCount,
            allPackages = allPackagesCount,
            hidden = hiddenCount,
            byCategory = categoryCounts,
        )
    }

    private fun resolveItem(
        app: InstalledApp,
        snapshot: LauncherStateSnapshot,
        validCategoryIds: Set<String>,
    ): ResolvedAppItem {
        val override = snapshot.overrides[app.packageName]
        val customLabel = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
        val customActivity = override?.customLaunchActivity?.trim()?.takeIf { it.isNotEmpty() }
        val effectiveIcon = override?.iconSource ?: IconSource.SystemDefault
        val filteredCategories = override?.categoryIds
            ?.filter { it in validCategoryIds }
            ?.toSet()
            ?: emptySet()

        return ResolvedAppItem(
            installed = app,
            displayLabel = customLabel ?: app.defaultLabel,
            effectiveIcon = effectiveIcon,
            customLaunchActivity = customActivity,
            effectiveLaunchActivity = customActivity ?: app.launchActivityName,
            isEffectiveLaunchable = app.isLaunchable || customActivity != null,
            isPinned = override?.isPinned == true,
            isHidden = override?.isHidden == true,
            categoryIds = filteredCategories,
            lastLaunchedAt = override?.lastLaunchedAt ?: 0L,
            launchCount = override?.launchCount ?: 0,
            hasCustomName = customLabel != null,
            hasCustomIcon = effectiveIcon != IconSource.SystemDefault,
            hasCustomLaunchActivity = customActivity != null,
        )
    }

    private fun matchesDestination(
        item: ResolvedAppItem,
        destination: NavDestination,
        preferences: LauncherPreferences,
    ): Boolean {
        if (destination == NavDestination.Hidden) {
            return item.isHidden
        }
        if (destination == NavDestination.AllPackages) {
            if (!preferences.includeHiddenInAllPackages && item.isHidden) {
                return false
            }
            return when (preferences.allPackagesFilter) {
                AllPackagesFilter.ALL -> true
                AllPackagesFilter.LAUNCHABLE_ONLY -> item.isEffectiveLaunchable
                AllPackagesFilter.NON_LAUNCHER_ONLY ->
                    item.installed.launchKind != AppLaunchKind.STANDARD
                AllPackagesFilter.NO_UI_ONLY ->
                    item.installed.launchKind == AppLaunchKind.NONE && !item.hasCustomLaunchActivity
            }
        }

        // 日常视图严格隔离已隐藏的应用
        if (item.isHidden) return false

        return when (destination) {
            NavDestination.All -> {
                val allowedType = preferences.showSystemAppsInAll || item.installed.appType == AppType.USER
                allowedType && isLauncherVisible(item)
            }
            NavDestination.User ->
                item.installed.appType == AppType.USER && isLauncherVisible(item)
            NavDestination.System ->
                item.installed.appType == AppType.SYSTEM && isLauncherVisible(item)
            NavDestination.Pinned -> item.isPinned
            NavDestination.Recent -> item.lastLaunchedAt > 0L
            is NavDestination.Category -> destination.categoryId in item.categoryIds
            NavDestination.AllPackages,
            NavDestination.Hidden -> false
        }
    }

    private fun isLauncherVisible(item: ResolvedAppItem): Boolean {
        if (item.hasCustomLaunchActivity) return true
        return when (item.installed.appType) {
            // 用户侧载应用可能只有 VR/Leanback 或仅导出 Activity，保留可见性
            AppType.USER -> item.isEffectiveLaunchable
            // 系统应用仅展示声明了标准桌面入口 (ACTION_MAIN + CATEGORY_LAUNCHER) 的应用，与官方应用抽屉保持一致
            AppType.SYSTEM -> item.installed.launchKind == AppLaunchKind.STANDARD
        }
    }

    private fun matchesQuery(item: ResolvedAppItem, normalizedQuery: String): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return item.displayLabel.contains(normalizedQuery, ignoreCase = true) ||
            item.installed.defaultLabel.contains(normalizedQuery, ignoreCase = true) ||
            item.installed.packageName.contains(normalizedQuery, ignoreCase = true)
    }

    private fun compareItems(
        a: ResolvedAppItem,
        b: ResolvedAppItem,
        sortOrder: AppSortOrder,
        destination: NavDestination,
    ): Int {
        if (destination == NavDestination.Recent) {
            return compareValuesBy(
                a,
                b,
                { -it.lastLaunchedAt },
                { it.displayLabel.lowercase() },
                { it.installed.packageName },
            )
        }
        if (a.isPinned != b.isPinned) {
            return if (a.isPinned) -1 else 1
        }
        return when (sortOrder) {
            AppSortOrder.NAME_ASC -> compareValuesBy(
                a,
                b,
                { it.displayLabel.lowercase() },
                { it.installed.packageName },
            )
            AppSortOrder.RECENT_USED -> compareValuesBy(
                a,
                b,
                { -it.lastLaunchedAt },
                { it.displayLabel.lowercase() },
                { it.installed.packageName },
            )
            AppSortOrder.INSTALL_TIME -> compareValuesBy(
                a,
                b,
                { -it.installed.firstInstallTime },
                { it.displayLabel.lowercase() },
                { it.installed.packageName },
            )
        }
    }
}
