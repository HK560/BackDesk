package com.elbadaernu.vr.backdesk.core.customization

import com.elbadaernu.vr.backdesk.core.customization.model.AllPackagesFilter
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.AppOverride
import com.elbadaernu.vr.backdesk.core.customization.model.AppSortOrder
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.LibraryNavItem
import com.elbadaernu.vr.backdesk.core.customization.model.ThemeMode
import com.elbadaernu.vr.backdesk.core.customization.repository.FileCustomizationStorage
import com.elbadaernu.vr.backdesk.core.customization.repository.LauncherStateJsonCodec
import com.elbadaernu.vr.backdesk.core.model.IconSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LauncherStateJsonCodecTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `encode and decode preserves full snapshot round trip`() {
        val snapshot = LauncherStateSnapshot(
            schemaVersion = LauncherStateSnapshot.CURRENT_SCHEMA_VERSION,
            categories = listOf(
                AppCategory("c1", "Games", 0, 100L),
                AppCategory("c2", "Tools", 1, 200L),
            ),
            overrides = mapOf(
                "com.example.a" to AppOverride(
                    packageName = "com.example.a",
                    customLabel = "Custom A",
                    iconSource = IconSource.CustomFile("/data/user/0/app/files/custom_icons/a.png"),
                    customLaunchActivity = "com.example.a.AltActivity",
                    isPinned = true,
                    isHidden = false,
                    categoryIds = setOf("c1", "c2"),
                    lastLaunchedAt = 5000L,
                    launchCount = 4,
                ),
                "com.example.b" to AppOverride(
                    packageName = "com.example.b",
                    iconSource = IconSource.Preset("preset_terminal"),
                    isHidden = true,
                ),
            ),
            preferences = LauncherPreferences(
                layoutMode = LayoutMode.LIST,
                sortOrder = AppSortOrder.INSTALL_TIME,
                showSystemAppsInAll = true,
                allPackagesFilter = AllPackagesFilter.NON_LAUNCHER_ONLY,
                includeHiddenInAllPackages = false,
                showPackageNames = true,
                themeMode = ThemeMode.DARK,
                showAdvancedSection = false,
                visibleLibraryNavItems = setOf(LibraryNavItem.ALL, LibraryNavItem.PINNED),
            ),
        )

        val json = LauncherStateJsonCodec.encode(snapshot)
        val restored = LauncherStateJsonCodec.decode(json)

        assertEquals(snapshot, restored)
    }

    @Test
    fun `file storage recovers safely from corrupted json`() = runTest {
        val dir = tempFolder.newFolder("storage")
        val target = File(dir, FileCustomizationStorage.DEFAULT_FILE_NAME)
        target.writeText("{not-valid-json!!!")

        val storage = FileCustomizationStorage(target)
        val loaded = storage.load()

        assertEquals(LauncherStateSnapshot(), loaded)
        assertTrue(File(dir, "${FileCustomizationStorage.DEFAULT_FILE_NAME}.corrupt").exists())

        val next = LauncherStateSnapshot(categories = listOf(AppCategory("id-1", "VR", 0, 1L)))
        storage.save(next)
        assertEquals(next, storage.load())
    }

    @Test
    fun `v1 snapshot migrates showSystemAppsInAll to true`() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "categories": [],
              "overrides": [],
              "preferences": {
                "layoutMode": "GRID",
                "sortOrder": "NAME_ASC",
                "showSystemAppsInAll": false
              }
            }
        """.trimIndent()

        val restored = LauncherStateJsonCodec.decode(v1Json)
        assertEquals(LauncherStateSnapshot.CURRENT_SCHEMA_VERSION, restored.schemaVersion)
        assertTrue(restored.preferences.showSystemAppsInAll)
    }

    @Test
    fun `snapshot without sidebar visibility key shows every library entry`() {
        val legacyJson = """
            {
              "schemaVersion": 2,
              "categories": [],
              "overrides": [],
              "preferences": {
                "layoutMode": "GRID"
              }
            }
        """.trimIndent()

        val restored = LauncherStateJsonCodec.decode(legacyJson)

        assertEquals(LibraryNavItem.DEFAULT_VISIBLE, restored.preferences.visibleLibraryNavItems)
    }
}
