package com.example.backdesk.core.customization

import com.example.backdesk.core.customization.engine.LauncherQueryEngine
import com.example.backdesk.core.customization.model.AllPackagesFilter
import com.example.backdesk.core.customization.model.AppCategory
import com.example.backdesk.core.customization.model.AppOverride
import com.example.backdesk.core.customization.model.AppSortOrder
import com.example.backdesk.core.customization.model.LauncherPreferences
import com.example.backdesk.core.customization.model.LauncherStateSnapshot
import com.example.backdesk.core.customization.model.NavDestination
import com.example.backdesk.core.model.AppLaunchKind
import com.example.backdesk.core.model.AppType
import com.example.backdesk.core.model.IconSource
import com.example.backdesk.core.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherQueryEngineTest {

    private val userStandard = InstalledApp(
        packageName = "com.example.alpha",
        launchActivityName = "com.example.alpha.Main",
        defaultLabel = "Alpha Browser",
        appType = AppType.USER,
        launchKind = AppLaunchKind.STANDARD,
        exportedActivityCount = 1,
        isLaunchable = true,
        versionName = "1.0",
        firstInstallTime = 100L,
        lastUpdateTime = 100L,
        isSelf = false,
    )

    private val vrSideload = InstalledApp(
        packageName = "com.vr.hiddenentry",
        launchActivityName = "com.vr.hiddenentry.VrMain",
        defaultLabel = "VR Player",
        appType = AppType.USER,
        launchKind = AppLaunchKind.MAIN_NO_LAUNCHER,
        exportedActivityCount = 2,
        isLaunchable = true,
        versionName = "2.0",
        firstInstallTime = 300L,
        lastUpdateTime = 300L,
        isSelf = false,
    )

    private val systemLaunchable = InstalledApp(
        packageName = "com.android.settings",
        launchActivityName = "com.android.settings.Settings",
        defaultLabel = "Settings",
        appType = AppType.SYSTEM,
        launchKind = AppLaunchKind.STANDARD,
        exportedActivityCount = 5,
        isLaunchable = true,
        versionName = "15",
        firstInstallTime = 50L,
        lastUpdateTime = 50L,
        isSelf = false,
    )

    private val systemNoUi = InstalledApp(
        packageName = "com.pico.backgroundservice",
        launchActivityName = null,
        defaultLabel = "PICO Service",
        appType = AppType.SYSTEM,
        launchKind = AppLaunchKind.NONE,
        exportedActivityCount = 0,
        isLaunchable = false,
        versionName = "6.3",
        firstInstallTime = 10L,
        lastUpdateTime = 10L,
        isSelf = false,
    )

    private val allApps = listOf(userStandard, vrSideload, systemLaunchable, systemNoUi)

    @Test
    fun `home All view includes VR sideload entries and excludes no-UI system services`() {
        val snapshot = LauncherStateSnapshot(
            preferences = LauncherPreferences(showSystemAppsInAll = false),
        )
        val result = LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.All, "")
        assertEquals(listOf("com.example.alpha", "com.vr.hiddenentry"), result.map { it.installed.packageName })

        val withSystem = snapshot.copy(
            preferences = snapshot.preferences.copy(showSystemAppsInAll = true),
        )
        val resultWithSystem = LauncherQueryEngine.resolveAndFilter(allApps, withSystem, NavDestination.All, "")
        assertEquals(
            listOf("com.example.alpha", "com.android.settings", "com.vr.hiddenentry"),
            resultWithSystem.map { it.installed.packageName },
        )
    }

    @Test
    fun `AllPackages view shows every package and applies secondary filters`() {
        val snapshot = LauncherStateSnapshot(
            overrides = mapOf(
                userStandard.packageName to AppOverride(userStandard.packageName, isHidden = true),
            ),
            preferences = LauncherPreferences(
                allPackagesFilter = AllPackagesFilter.ALL,
                includeHiddenInAllPackages = true,
            ),
        )
        val all = LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.AllPackages, "")
        assertEquals(4, all.size)

        val nonLauncher = LauncherQueryEngine.resolveAndFilter(
            allApps,
            snapshot.copy(preferences = snapshot.preferences.copy(allPackagesFilter = AllPackagesFilter.NON_LAUNCHER_ONLY)),
            NavDestination.AllPackages,
            "",
        )
        assertEquals(listOf("com.pico.backgroundservice", "com.vr.hiddenentry"), nonLauncher.map { it.installed.packageName })

        val noUi = LauncherQueryEngine.resolveAndFilter(
            allApps,
            snapshot.copy(preferences = snapshot.preferences.copy(allPackagesFilter = AllPackagesFilter.NO_UI_ONLY)),
            NavDestination.AllPackages,
            "",
        )
        assertEquals(listOf("com.pico.backgroundservice"), noUi.map { it.installed.packageName })

        val excludeHidden = LauncherQueryEngine.resolveAndFilter(
            allApps,
            snapshot.copy(preferences = snapshot.preferences.copy(includeHiddenInAllPackages = false)),
            NavDestination.AllPackages,
            "",
        )
        assertFalse(excludeHidden.any { it.installed.packageName == userStandard.packageName })
    }

    @Test
    fun `hidden apps are isolated from regular views and shown only in Hidden`() {
        val snapshot = LauncherStateSnapshot(
            categories = listOf(AppCategory("cat-1", "Games", 0, 1L)),
            overrides = mapOf(
                vrSideload.packageName to AppOverride(
                    packageName = vrSideload.packageName,
                    isHidden = true,
                    isPinned = true,
                    categoryIds = setOf("cat-1"),
                    lastLaunchedAt = 500L,
                ),
            ),
        )

        assertTrue(LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.Pinned, "").isEmpty())
        assertTrue(LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.Category("cat-1"), "").isEmpty())
        // 隐藏应用同样不参与常规视图的搜索命中
        assertTrue(
            LauncherQueryEngine.resolveAndFilter(
                allApps,
                snapshot,
                NavDestination.All,
                vrSideload.defaultLabel,
            ).isEmpty()
        )
        val hidden = LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.Hidden, "")
        assertEquals(listOf(vrSideload.packageName), hidden.map { it.installed.packageName })
    }

    @Test
    fun `customLaunchActivity promotes NONE package to launchable and custom search matches package or custom name`() {
        val snapshot = LauncherStateSnapshot(
            overrides = mapOf(
                systemNoUi.packageName to AppOverride(
                    packageName = systemNoUi.packageName,
                    customLabel = "Debug Daemon",
                    iconSource = IconSource.Preset("preset_terminal"),
                    customLaunchActivity = "com.pico.backgroundservice.HiddenDebugActivity",
                ),
            ),
            preferences = LauncherPreferences(showSystemAppsInAll = true),
        )

        val result = LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.All, "daemon")
        assertEquals(1, result.size)
        val item = result.first()
        assertTrue(item.isEffectiveLaunchable)
        assertEquals("Debug Daemon", item.displayLabel)
        assertEquals("com.pico.backgroundservice.HiddenDebugActivity", item.effectiveLaunchActivity)

        // 搜索系统包名也可命中
        val byPkg = LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.All, "backgroundservice")
        assertEquals(1, byPkg.size)
    }

    @Test
    fun `pinned items sort ahead of unpinned items across sort orders`() {
        val snapshot = LauncherStateSnapshot(
            overrides = mapOf(
                vrSideload.packageName to AppOverride(
                    packageName = vrSideload.packageName,
                    isPinned = true,
                    lastLaunchedAt = 10L,
                ),
                userStandard.packageName to AppOverride(
                    packageName = userStandard.packageName,
                    isPinned = false,
                    lastLaunchedAt = 999L,
                ),
            ),
            preferences = LauncherPreferences(
                sortOrder = AppSortOrder.RECENT_USED,
                showSystemAppsInAll = false,
            ),
        )

        val result = LauncherQueryEngine.resolveAndFilter(allApps, snapshot, NavDestination.All, "")
        assertEquals(listOf(vrSideload.packageName, userStandard.packageName), result.map { it.installed.packageName })
    }

    @Test
    fun `system apps without standard launcher entry are excluded from All and System views`() {
        val systemInternalExported = InstalledApp(
            packageName = "com.android.systemui",
            launchActivityName = "com.android.systemui.InternalActivity",
            defaultLabel = "System UI",
            appType = AppType.SYSTEM,
            launchKind = AppLaunchKind.EXPORTED_ACTIVITY_ONLY,
            exportedActivityCount = 1,
            isLaunchable = true,
            versionName = "15",
            firstInstallTime = 10L,
            lastUpdateTime = 10L,
            isSelf = false,
        )
        val apps = allApps + systemInternalExported
        val snapshot = LauncherStateSnapshot(
            preferences = LauncherPreferences(showSystemAppsInAll = true),
        )

        val allResult = LauncherQueryEngine.resolveAndFilter(apps, snapshot, NavDestination.All, "")
        assertFalse(allResult.any { it.installed.packageName == systemInternalExported.packageName })

        val systemResult = LauncherQueryEngine.resolveAndFilter(apps, snapshot, NavDestination.System, "")
        assertEquals(listOf(systemLaunchable.packageName), systemResult.map { it.installed.packageName })

        val packagesResult = LauncherQueryEngine.resolveAndFilter(apps, snapshot, NavDestination.AllPackages, "")
        assertTrue(packagesResult.any { it.installed.packageName == systemInternalExported.packageName })
    }
}
