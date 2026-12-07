package com.elbadaernu.vr.backdesk.core.launcher

import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.core.model.AppType
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAppLauncherControllerTest {

    @Test
    fun `resolveTargetActivityName prefers user custom override over default`() {
        val app = InstalledApp(
            packageName = "com.example.settings",
            launchActivityName = "com.example.settings.DefaultActivity",
            defaultLabel = "Settings",
            appType = AppType.SYSTEM,
            launchKind = AppLaunchKind.STANDARD,
            exportedActivityCount = 3,
            isLaunchable = true,
            versionName = "1.0",
            firstInstallTime = 1L,
            lastUpdateTime = 1L,
            isSelf = false,
        )

        assertEquals(
            "com.example.settings.DefaultActivity",
            AndroidAppLauncherController.resolveTargetActivityName(app, null),
        )
        assertEquals(
            "com.example.settings.HiddenPanelActivity",
            AndroidAppLauncherController.resolveTargetActivityName(
                app,
                " com.example.settings.HiddenPanelActivity ",
            ),
        )
    }

    @Test
    fun `resolveTargetActivityName enables launch for NONE app when override is set`() {
        val noUiApp = InstalledApp(
            packageName = "com.example.service",
            launchActivityName = null,
            defaultLabel = "ServicePkg",
            appType = AppType.SYSTEM,
            launchKind = AppLaunchKind.NONE,
            exportedActivityCount = 0,
            isLaunchable = false,
            versionName = "1.0",
            firstInstallTime = 1L,
            lastUpdateTime = 1L,
            isSelf = false,
        )

        assertNull(AndroidAppLauncherController.resolveTargetActivityName(noUiApp, "   "))
        assertEquals(
            "com.example.service.DebugActivity",
            AndroidAppLauncherController.resolveTargetActivityName(noUiApp, "com.example.service.DebugActivity"),
        )
    }

    @Test
    fun `canRequestUninstall blocks self and system apps`() {
        val self = "com.elbadaernu.vr.backdesk"
        assertFalse(AndroidAppLauncherController.canRequestUninstall(self, self, AppType.USER))
        assertFalse(AndroidAppLauncherController.canRequestUninstall("", self, AppType.USER))
        assertFalse(AndroidAppLauncherController.canRequestUninstall("com.android.settings", self, AppType.SYSTEM))
        assertTrue(AndroidAppLauncherController.canRequestUninstall("com.example.game", self, AppType.USER))
    }
}
