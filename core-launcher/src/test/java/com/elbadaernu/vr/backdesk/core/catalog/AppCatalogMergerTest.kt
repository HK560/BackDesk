package com.elbadaernu.vr.backdesk.core.catalog

import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.core.model.AppType
import com.elbadaernu.vr.backdesk.core.model.ComponentEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCatalogMergerTest {

    @Test
    fun `resolveAppType detects system and updated system apps`() {
        assertEquals(AppType.USER, AppCatalogMerger.resolveAppType(isSystemFlag = false, isUpdatedSystemFlag = false))
        assertEquals(AppType.SYSTEM, AppCatalogMerger.resolveAppType(isSystemFlag = true, isUpdatedSystemFlag = false))
        assertEquals(AppType.SYSTEM, AppCatalogMerger.resolveAppType(isSystemFlag = false, isUpdatedSystemFlag = true))
    }

    @Test
    fun `pickBestCandidate respects VR and standard launch priority`() {
        val pkg = "com.example.vrgame"
        val exportedOnly = LaunchCandidate(pkg, "com.example.vrgame.SubActivity", AppLaunchKind.EXPORTED_ACTIVITY_ONLY)
        val mainOnly = LaunchCandidate(pkg, "com.example.vrgame.MainActivity", AppLaunchKind.MAIN_NO_LAUNCHER)
        val vrEntry = LaunchCandidate(pkg, "com.example.vrgame.VrActivity", AppLaunchKind.LEANBACK_OR_VR)
        val standard = LaunchCandidate(pkg, "com.example.vrgame.LauncherActivity", AppLaunchKind.STANDARD)

        var chosen = AppCatalogMerger.pickBestCandidate(null, exportedOnly)
        assertEquals(AppLaunchKind.EXPORTED_ACTIVITY_ONLY, chosen.launchKind)

        chosen = AppCatalogMerger.pickBestCandidate(chosen, mainOnly)
        assertEquals(AppLaunchKind.MAIN_NO_LAUNCHER, chosen.launchKind)

        chosen = AppCatalogMerger.pickBestCandidate(chosen, vrEntry)
        assertEquals(AppLaunchKind.LEANBACK_OR_VR, chosen.launchKind)

        // 已有更高优先级入口时，低优先级不应覆盖
        chosen = AppCatalogMerger.pickBestCandidate(chosen, mainOnly)
        assertEquals(AppLaunchKind.LEANBACK_OR_VR, chosen.launchKind)

        chosen = AppCatalogMerger.pickBestCandidate(chosen, standard)
        assertEquals(AppLaunchKind.STANDARD, chosen.launchKind)
    }

    @Test
    fun `sortComponents places directly invocable entries first`() {
        val privateAct = ComponentEntry(
            className = "com.example.PrivateActivity",
            simpleName = "PrivateActivity",
            label = "Private",
            isExported = false,
            isEnabled = true,
            requiredPermission = null,
            hasMainAction = false,
            isLauncher = false,
        )
        val permProtected = ComponentEntry(
            className = "com.example.PermActivity",
            simpleName = "PermActivity",
            label = "Protected",
            isExported = true,
            isEnabled = true,
            requiredPermission = "android.permission.WRITE_SECURE_SETTINGS",
            hasMainAction = false,
            isLauncher = false,
        )
        val invocableSub = ComponentEntry(
            className = "com.example.ZetaActivity",
            simpleName = "ZetaActivity",
            label = "Zeta",
            isExported = true,
            isEnabled = true,
            requiredPermission = null,
            hasMainAction = false,
            isLauncher = false,
        )
        val launcherEntry = ComponentEntry(
            className = "com.example.MainActivity",
            simpleName = "MainActivity",
            label = "Main",
            isExported = true,
            isEnabled = true,
            requiredPermission = null,
            hasMainAction = true,
            isLauncher = true,
        )

        val sorted = AppCatalogMerger.sortComponents(
            listOf(privateAct, permProtected, invocableSub, launcherEntry)
        )

        assertEquals(
            listOf("MainActivity", "ZetaActivity", "PermActivity", "PrivateActivity"),
            sorted.map { it.simpleName },
        )
    }
}
