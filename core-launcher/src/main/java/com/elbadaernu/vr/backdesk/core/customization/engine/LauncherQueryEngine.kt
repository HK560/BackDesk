package com.elbadaernu.vr.backdesk.core.customization.engine

import com.elbadaernu.vr.backdesk.core.customization.model.AllPackagesFilter
import com.elbadaernu.vr.backdesk.core.customization.model.AppSortOrder
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.model.NavCounts
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.core.model.AppType
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp

/**
 * 纯函数启动器查询、合成、筛选与排序引擎，无 Android Context 依赖。
 */
object LauncherQueryEngine {

    /** 预计算排序小写键的轻量包装，避免排序比较期间重复分配字符串。 */
    private class SortEntry(
        val item: ResolvedAppItem,
        val lowerLabel: String,
    )

    /**
     * 一次性将全部系统应用与个性化覆盖规则合成为 [ResolvedAppItem] 列表。
     */
    fun resolveAll(
        apps: List<InstalledApp>,
        snapshot: LauncherStateSnapshot,
    ): List<ResolvedAppItem> {
        val validCategoryIds = snapshot.categories.mapTo(HashSet(snapshot.categories.size)) { it.id }
        return apps.map { app -> resolveItem(app, snapshot, validCategoryIds) }
    }

    /**
     * 基于已解析的应用列表，执行目的地筛选、搜索关键字匹配与排序。
     */
    fun filterAndSortResolved(
        resolved: List<ResolvedAppItem>,
        snapshot: LauncherStateSnapshot,
        destination: NavDestination,
        query: String,
    ): List<ResolvedAppItem> {
        val normalizedQuery = query.trim()
        val preferences = snapshot.preferences
        val filtered = ArrayList<SortEntry>(resolved.size)

        for (item in resolved) {
            if (matchesDestination(item, destination, preferences) && matchesQuery(item, normalizedQuery)) {
                filtered.add(SortEntry(item = item, lowerLabel = item.displayLabel.lowercase()))
            }
        }

        if (filtered.size <= 1) {
            return filtered.map { it.item }
        }

        val comparator = buildSortComparator(
            sortOrder = preferences.sortOrder,
            destination = destination,
        )
        filtered.sortWith(comparator)
        return List(filtered.size) { index -> filtered[index].item }
    }

    /**
     * 基于已解析的应用列表统计各导航目的地的有效应用数量，用于侧边栏实时计数显示。
     */
    fun computeCountsFromResolved(
        resolved: List<ResolvedAppItem>,
        snapshot: LauncherStateSnapshot,
    ): NavCounts {
        val categoryCounts = HashMap<String, Int>(snapshot.categories.size)
        snapshot.categories.forEach { categoryCounts[it.id] = 0 }

        var allCount = 0
        var userCount = 0
        var systemCount = 0
        var pinnedCount = 0
        var recentCount = 0
        var allPackagesCount = 0
        var hiddenCount = 0

        val preferences = snapshot.preferences
        for (item in resolved) {
            if (matchesDestination(item, NavDestination.All, preferences)) allCount++
            if (matchesDestination(item, NavDestination.User, preferences)) userCount++
            if (matchesDestination(item, NavDestination.System, preferences)) systemCount++
            if (matchesDestination(item, NavDestination.Pinned, preferences)) pinnedCount++
            if (matchesDestination(item, NavDestination.Recent, preferences)) recentCount++
            if (matchesDestination(item, NavDestination.AllPackages, preferences)) allPackagesCount++
            if (matchesDestination(item, NavDestination.Hidden, preferences)) hiddenCount++

            if (!item.isHidden) {
                for (cid in item.categoryIds) {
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

    /**
     * 将系统应用快照与个性化配置合成，并按导航目标、子过滤条件、搜索关键字及排序规则输出最终列表。
     */
    fun resolveAndFilter(
        apps: List<InstalledApp>,
        snapshot: LauncherStateSnapshot,
        destination: NavDestination,
        query: String,
    ): List<ResolvedAppItem> {
        val resolved = resolveAll(apps, snapshot)
        return filterAndSortResolved(resolved, snapshot, destination, query)
    }

    /**
     * 统计各个导航目的地的有效应用数量，用于侧边栏实时计数显示。
     */
    fun computeCounts(
        apps: List<InstalledApp>,
        snapshot: LauncherStateSnapshot,
    ): NavCounts {
        val resolved = resolveAll(apps, snapshot)
        return computeCountsFromResolved(resolved, snapshot)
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

    private fun buildSortComparator(
        sortOrder: AppSortOrder,
        destination: NavDestination,
    ): Comparator<SortEntry> = Comparator { a, b ->
        if (destination == NavDestination.Recent) {
            val launchCmp = b.item.lastLaunchedAt.compareTo(a.item.lastLaunchedAt)
            if (launchCmp != 0) return@Comparator launchCmp
            val labelCmp = a.lowerLabel.compareTo(b.lowerLabel)
            if (labelCmp != 0) return@Comparator labelCmp
            return@Comparator a.item.installed.packageName.compareTo(b.item.installed.packageName)
        }
        if (a.item.isPinned != b.item.isPinned) {
            return@Comparator if (a.item.isPinned) -1 else 1
        }
        when (sortOrder) {
            AppSortOrder.NAME_ASC -> {
                val labelCmp = a.lowerLabel.compareTo(b.lowerLabel)
                if (labelCmp != 0) labelCmp else a.item.installed.packageName.compareTo(b.item.installed.packageName)
            }
            AppSortOrder.RECENT_USED -> {
                val launchCmp = b.item.lastLaunchedAt.compareTo(a.item.lastLaunchedAt)
                if (launchCmp != 0) return@Comparator launchCmp
                val labelCmp = a.lowerLabel.compareTo(b.lowerLabel)
                if (labelCmp != 0) labelCmp else a.item.installed.packageName.compareTo(b.item.installed.packageName)
            }
            AppSortOrder.INSTALL_TIME -> {
                val installCmp = b.item.installed.firstInstallTime.compareTo(a.item.installed.firstInstallTime)
                if (installCmp != 0) return@Comparator installCmp
                val labelCmp = a.lowerLabel.compareTo(b.lowerLabel)
                if (labelCmp != 0) labelCmp else a.item.installed.packageName.compareTo(b.item.installed.packageName)
            }
        }
    }
}
