package com.elbadaernu.vr.backdesk.ui.launcher

import com.elbadaernu.vr.backdesk.core.customization.model.AllPackagesFilter
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationError
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.LibraryNavItem
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.core.customization.model.ThemeMode
import com.elbadaernu.vr.backdesk.core.model.AppLaunchKind
import com.elbadaernu.vr.backdesk.core.model.AppType
import com.elbadaernu.vr.backdesk.core.model.ComponentEntry
import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconImportException
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult
import com.elbadaernu.vr.backdesk.data.repository.FakeLauncherAppRepository
import com.elbadaernu.vr.backdesk.platform.AppLocaleController
import com.elbadaernu.vr.backdesk.platform.ImagePickOutcome
import com.elbadaernu.vr.backdesk.platform.ImagePickerBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeImagePickerBridge : ImagePickerBridge {
    var nextOutcome: ImagePickOutcome = ImagePickOutcome.Cancelled
    override suspend fun pickImage(): ImagePickOutcome = nextOutcome
}

private class FakeLocaleController : AppLocaleController {
    var currentTag: String? = null
    override fun getCurrentLanguageTag(): String? = currentTag
    override fun setLanguageTag(tag: String?) {
        currentTag = tag
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val appBrowser = InstalledApp(
        packageName = "com.example.browser",
        launchActivityName = "com.example.browser.MainActivity",
        defaultLabel = "Spatial Browser",
        appType = AppType.USER,
        launchKind = AppLaunchKind.STANDARD,
        exportedActivityCount = 2,
        isLaunchable = true,
        versionName = "1.0",
        firstInstallTime = 100L,
        lastUpdateTime = 100L,
        isSelf = false,
    )

    private val appVrTool = InstalledApp(
        packageName = "com.vr.sideload",
        launchActivityName = "com.vr.sideload.VrPanelActivity",
        defaultLabel = "Sideload Panel",
        appType = AppType.USER,
        launchKind = AppLaunchKind.MAIN_NO_LAUNCHER,
        exportedActivityCount = 1,
        isLaunchable = true,
        versionName = "2.1",
        firstInstallTime = 200L,
        lastUpdateTime = 200L,
        isSelf = false,
    )

    private val appSystemService = InstalledApp(
        packageName = "com.pico.sysdaemon",
        launchActivityName = null,
        defaultLabel = "PICO Daemon",
        appType = AppType.SYSTEM,
        launchKind = AppLaunchKind.NONE,
        exportedActivityCount = 0,
        isLaunchable = false,
        versionName = "6.3",
        firstInstallTime = 50L,
        lastUpdateTime = 50L,
        isSelf = false,
    )

    private val daemonComponents = PackageComponents(
        packageName = appSystemService.packageName,
        activities = listOf(
            ComponentEntry(
                className = "com.pico.sysdaemon.DebugActivity",
                simpleName = "DebugActivity",
                label = "Debug",
                isExported = true,
                isEnabled = true,
                requiredPermission = null,
                hasMainAction = false,
                isLauncher = false,
            ),
            ComponentEntry(
                className = "com.pico.sysdaemon.InternalActivity",
                simpleName = "InternalActivity",
                label = "Internal",
                isExported = false,
                isEnabled = true,
                requiredPermission = null,
                hasMainAction = false,
                isLauncher = false,
            ),
        ),
        services = listOf(
            ComponentEntry(
                className = "com.pico.sysdaemon.TelemetryService",
                simpleName = "TelemetryService",
                label = "Telemetry",
                isExported = true,
                isEnabled = true,
                requiredPermission = null,
                hasMainAction = false,
                isLauncher = false,
            ),
        ),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        repo: FakeLauncherAppRepository = FakeLauncherAppRepository(
            initialApps = listOf(appBrowser, appVrTool, appSystemService),
            componentsByPackage = mapOf(appSystemService.packageName to daemonComponents),
        ),
        picker: FakeImagePickerBridge = FakeImagePickerBridge(),
        locale: FakeLocaleController = FakeLocaleController(),
    ): Triple<LauncherViewModel, FakeLauncherAppRepository, FakeImagePickerBridge> {
        val vm = LauncherViewModel(
            repository = repo,
            imagePickerBridge = picker,
            localeController = locale,
            clockMs = { 9000L },
        )
        return Triple(vm, repo, picker)
    }

    @Test
    fun `initial load filters home All and exposes AllPackages developer view`() = runTest {
        val (vm, _, _) = createViewModel()
        advanceUntilIdle()

        val homeState = vm.uiState.value
        assertFalse(homeState.isLoading)
        assertEquals(
            listOf(appVrTool.packageName, appBrowser.packageName),
            homeState.visibleApps.map { it.installed.packageName },
        )

        vm.onEvent(Event.SelectDestination(NavDestination.AllPackages))
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.visibleApps.size)

        vm.onEvent(Event.SetAllPackagesFilter(AllPackagesFilter.NO_UI_ONLY))
        advanceUntilIdle()
        assertEquals(
            listOf(appSystemService.packageName),
            vm.uiState.value.visibleApps.map { it.installed.packageName },
        )
    }

    @Test
    fun `hiding advanced section returns from AllPackages and applies theme mode`() = runTest {
        val (vm, _, _) = createViewModel()
        advanceUntilIdle()

        vm.onEvent(Event.SelectDestination(NavDestination.AllPackages))
        advanceUntilIdle()
        assertEquals(NavDestination.AllPackages, vm.uiState.value.selectedDestination)

        vm.onEvent(Event.ToggleShowAdvancedSection)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.preferences.showAdvancedSection)
        assertEquals(NavDestination.All, vm.uiState.value.selectedDestination)

        // 分组已隐藏时再次选择「全部安装包」也会被回退，避免停留于不可见视图
        vm.onEvent(Event.SelectDestination(NavDestination.AllPackages))
        advanceUntilIdle()
        assertEquals(NavDestination.All, vm.uiState.value.selectedDestination)

        vm.onEvent(Event.SetThemeMode(ThemeMode.DARK))
        advanceUntilIdle()
        assertEquals(ThemeMode.DARK, vm.uiState.value.preferences.themeMode)
    }

    @Test
    fun `category crud assignment and fallback on deleting active category`() = runTest {
        val (vm, _, _) = createViewModel()
        advanceUntilIdle()

        vm.onEvent(Event.OpenCreateCategory)
        vm.onEvent(Event.UpdateCategoryNameInput("   "))
        vm.onEvent(Event.SubmitCategoryEditor)
        advanceUntilIdle()
        assertEquals(CategoryMutationError.EMPTY_NAME, vm.uiState.value.categoryEditorDraft?.error)

        vm.onEvent(Event.UpdateCategoryNameInput("VR Utilities"))
        vm.onEvent(Event.SubmitCategoryEditor)
        advanceUntilIdle()
        assertNull(vm.uiState.value.categoryEditorDraft)
        assertEquals(1, vm.uiState.value.categories.size)
        val createdCat = vm.uiState.value.categories.first().category

        // 多分类分配
        val browserItem = vm.uiState.value.visibleApps.first { it.installed.packageName == appBrowser.packageName }
        vm.onEvent(Event.OpenAssignCategories(browserItem))
        vm.onEvent(Event.ToggleCategoryAssignment(createdCat.id))
        vm.onEvent(Event.SaveCategoryAssignments)
        advanceUntilIdle()

        vm.onEvent(Event.SelectDestination(NavDestination.Category(createdCat.id)))
        advanceUntilIdle()
        assertEquals(listOf(appBrowser.packageName), vm.uiState.value.visibleApps.map { it.installed.packageName })

        // 删除正在查看的分类应自动回到 All
        vm.onEvent(Event.RequestDeleteCategory(createdCat))
        vm.onEvent(Event.ConfirmDeleteCategory)
        advanceUntilIdle()
        assertEquals(NavDestination.All, vm.uiState.value.selectedDestination)
        assertTrue(vm.uiState.value.categories.isEmpty())
    }

    @Test
    fun `customize draft cancellation keeps repository clean and save updates name and icon`() = runTest {
        val (vm, repo, picker) = createViewModel()
        advanceUntilIdle()

        val item = vm.uiState.value.visibleApps.first { it.installed.packageName == appBrowser.packageName }
        vm.onEvent(Event.OpenCustomizeApp(item))
        vm.onEvent(Event.UpdateCustomNameInput("Renamed"))
        vm.onEvent(Event.SelectPresetIconDraft("preset_globe"))
        vm.onEvent(Event.DismissCustomizeApp)
        advanceUntilIdle()
        assertEquals("Spatial Browser", vm.uiState.value.visibleApps.first { it.installed.packageName == appBrowser.packageName }.displayLabel)

        // 导入自定义本地图片并保存
        picker.nextOutcome = ImagePickOutcome.Selected("content://media/external/images/1")
        repo.nextImportResult = Result.success("/files/custom_icons/browser.png")

        vm.onEvent(Event.OpenCustomizeApp(item))
        vm.onEvent(Event.UpdateCustomNameInput("My Browser"))
        vm.onEvent(Event.PickCustomImage)
        advanceUntilIdle()
        vm.onEvent(Event.SaveCustomizeApp)
        advanceUntilIdle()

        val updated = vm.uiState.value.visibleApps.first { it.installed.packageName == appBrowser.packageName }
        assertEquals("My Browser", updated.displayLabel)
        assertEquals(IconSource.CustomFile("/files/custom_icons/browser.png"), updated.effectiveIcon)

        // 导入失败应弹出强类型错误反馈
        repo.nextImportResult = Result.failure(IconImportException(IconImportError.FILE_TOO_LARGE))
        vm.onEvent(Event.OpenCustomizeApp(updated))
        vm.onEvent(Event.PickCustomImage)
        advanceUntilIdle()
        vm.onEvent(Event.SaveCustomizeApp)
        advanceUntilIdle()
        assertEquals(UiNotice.IconImportFailed(IconImportError.FILE_TOO_LARGE), vm.uiState.value.pendingNotice)
    }

    @Test
    fun `hide app emits undoable notice and components sheet launches activity and service`() = runTest {
        val (vm, repo, _) = createViewModel()
        advanceUntilIdle()

        val item = vm.uiState.value.visibleApps.first { it.installed.packageName == appBrowser.packageName }
        vm.onEvent(Event.SetHidden(item.installed.packageName, item.displayLabel, true))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.visibleApps.any { it.installed.packageName == appBrowser.packageName })
        assertEquals(
            UiNotice.AppHidden(appBrowser.packageName, "Spatial Browser"),
            vm.uiState.value.pendingNotice,
        )

        vm.onEvent(Event.UndoHide(appBrowser.packageName))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.visibleApps.any { it.installed.packageName == appBrowser.packageName })

        // 在 AllPackages 中点击无入口系统包应直接打开组件浏览器
        vm.onEvent(Event.SelectDestination(NavDestination.AllPackages))
        advanceUntilIdle()
        val daemonItem = vm.uiState.value.visibleApps.first { it.installed.packageName == appSystemService.packageName }
        vm.onEvent(Event.LaunchApp(daemonItem))
        advanceUntilIdle()

        val sheetState = vm.uiState.value.componentsDialogState!!
        assertFalse(sheetState.isLoading)
        assertEquals(2, sheetState.components?.activities?.size)
        assertEquals(1, sheetState.components?.services?.size)

        // 将可导出 DebugActivity 设为默认入口后，应用即变为可启动
        vm.onEvent(Event.SetDefaultLaunchActivity(appSystemService.packageName, "com.pico.sysdaemon.DebugActivity"))
        advanceUntilIdle()
        assertEquals(UiNotice.DefaultActivityUpdated("DebugActivity"), vm.uiState.value.pendingNotice)

        vm.onEvent(Event.DismissComponentsSheet)
        val promoted = vm.uiState.value.visibleApps.first { it.installed.packageName == appSystemService.packageName }
        assertTrue(promoted.isEffectiveLaunchable)
        vm.onEvent(Event.LaunchApp(promoted))
        advanceUntilIdle()
        assertTrue((appSystemService.packageName to "com.pico.sysdaemon.DebugActivity") in repo.launchedActivities)

        // Service 启动受限反馈
        repo.nextServiceResult = ServiceStartResult.BackgroundRestricted
        vm.onEvent(
            Event.StartComponentService(
                appSystemService.packageName,
                "com.pico.sysdaemon.TelemetryService",
                "TelemetryService",
            )
        )
        advanceUntilIdle()
        assertEquals(
            UiNotice.ServiceFeedback("TelemetryService", ServiceStartResult.BackgroundRestricted),
            vm.uiState.value.pendingNotice,
        )
    }

    @Test
    fun `bulk hide selected apps emits one summary notice`() = runTest {
        val (vm, repo, _) = createViewModel()
        advanceUntilIdle()

        vm.onEvent(Event.HideApps(setOf(appBrowser.packageName, appVrTool.packageName)))
        advanceUntilIdle()

        val overrides = repo.customizationState.value.overrides
        assertTrue(overrides[appBrowser.packageName]?.isHidden == true)
        assertTrue(overrides[appVrTool.packageName]?.isHidden == true)
        assertEquals(UiNotice.AppsHidden(2), vm.uiState.value.pendingNotice)
        assertFalse(vm.uiState.value.visibleApps.any { it.installed.packageName == appBrowser.packageName })
    }

    @Test
    fun `bulk move to category preserves existing memberships`() = runTest {
        val (vm, repo, _) = createViewModel()
        advanceUntilIdle()

        vm.onEvent(Event.OpenCreateCategory)
        vm.onEvent(Event.UpdateCategoryNameInput("Existing"))
        vm.onEvent(Event.SubmitCategoryEditor)
        advanceUntilIdle()
        val existingCategory = vm.uiState.value.categories.single().category

        // 先让浏览器应用归属已有分类，用于验证批量移动不会覆盖原有分类
        val browserItem = vm.uiState.value.visibleApps.first { it.installed.packageName == appBrowser.packageName }
        vm.onEvent(Event.OpenAssignCategories(browserItem))
        vm.onEvent(Event.ToggleCategoryAssignment(existingCategory.id))
        vm.onEvent(Event.SaveCategoryAssignments)
        advanceUntilIdle()

        vm.onEvent(Event.OpenCreateCategory)
        vm.onEvent(Event.UpdateCategoryNameInput("Target"))
        vm.onEvent(Event.SubmitCategoryEditor)
        advanceUntilIdle()
        val targetCategory = vm.uiState.value.categories.first { it.category.name == "Target" }.category

        vm.onEvent(
            Event.MoveAppsToCategory(
                packageNames = setOf(appBrowser.packageName, appVrTool.packageName),
                categoryId = targetCategory.id,
            )
        )
        advanceUntilIdle()

        val overrides = repo.customizationState.value.overrides
        assertEquals(
            setOf(existingCategory.id, targetCategory.id),
            overrides[appBrowser.packageName]?.categoryIds,
        )
        assertEquals(setOf(targetCategory.id), overrides[appVrTool.packageName]?.categoryIds)

        vm.onEvent(Event.SelectDestination(NavDestination.Category(targetCategory.id)))
        advanceUntilIdle()
        assertEquals(
            setOf(appBrowser.packageName, appVrTool.packageName),
            vm.uiState.value.visibleApps.map { it.installed.packageName }.toSet(),
        )
    }

    @Test
    fun `language switch and layout preference update state`() = runTest {
        val locale = FakeLocaleController()
        val vm = LauncherViewModel(
            repository = FakeLauncherAppRepository(initialApps = listOf(appBrowser)),
            imagePickerBridge = FakeImagePickerBridge(),
            localeController = locale,
        )
        advanceUntilIdle()

        vm.onEvent(Event.SetLanguage("zh-CN"))
        assertEquals("zh-CN", vm.uiState.value.currentLanguageTag)
        assertEquals("zh-CN", locale.currentTag)

        vm.onEvent(Event.SetLayoutMode(LayoutMode.LIST))
        advanceUntilIdle()
        assertEquals(LayoutMode.LIST, vm.uiState.value.preferences.layoutMode)
    }

    @Test
    fun `settings sheet opens and toggles package name preference`() = runTest {
        val vm = LauncherViewModel(
            repository = FakeLauncherAppRepository(initialApps = listOf(appBrowser)),
            imagePickerBridge = FakeImagePickerBridge(),
            localeController = FakeLocaleController(),
        )
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSettingsOpen)
        assertFalse(vm.uiState.value.preferences.showPackageNames)

        vm.onEvent(Event.OpenSettings)
        assertTrue(vm.uiState.value.isSettingsOpen)

        vm.onEvent(Event.ToggleShowPackageNames)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.preferences.showPackageNames)

        // 任意侧栏导航选择都应关闭设置页并切换到对应视图
        vm.onEvent(Event.SelectDestination(NavDestination.User))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSettingsOpen)
        assertEquals(NavDestination.User, vm.uiState.value.selectedDestination)

        vm.onEvent(Event.DismissSettings)
        assertFalse(vm.uiState.value.isSettingsOpen)
    }

    @Test
    fun `hiding the active library entry falls back to the first visible entry`() = runTest {
        val vm = LauncherViewModel(
            repository = FakeLauncherAppRepository(initialApps = listOf(appBrowser)),
            imagePickerBridge = FakeImagePickerBridge(),
            localeController = FakeLocaleController(),
        )
        advanceUntilIdle()

        vm.onEvent(Event.SelectDestination(NavDestination.User))
        advanceUntilIdle()
        assertEquals(NavDestination.User, vm.uiState.value.selectedDestination)

        vm.onEvent(Event.ToggleLibraryNavItem(LibraryNavItem.USER))
        advanceUntilIdle()
        assertFalse(LibraryNavItem.USER in vm.uiState.value.preferences.visibleLibraryNavItems)
        assertEquals(NavDestination.All, vm.uiState.value.selectedDestination)
    }

    @Test
    fun `the last visible library entry cannot be hidden`() = runTest {
        val vm = LauncherViewModel(
            repository = FakeLauncherAppRepository(initialApps = listOf(appBrowser)),
            imagePickerBridge = FakeImagePickerBridge(),
            localeController = FakeLocaleController(),
        )
        advanceUntilIdle()

        listOf(
            LibraryNavItem.USER,
            LibraryNavItem.SYSTEM,
            LibraryNavItem.PINNED,
            LibraryNavItem.RECENT,
        ).forEach { item ->
            vm.onEvent(Event.ToggleLibraryNavItem(item))
            advanceUntilIdle()
        }
        assertEquals(setOf(LibraryNavItem.ALL), vm.uiState.value.preferences.visibleLibraryNavItems)

        vm.onEvent(Event.ToggleLibraryNavItem(LibraryNavItem.ALL))
        advanceUntilIdle()
        assertEquals(setOf(LibraryNavItem.ALL), vm.uiState.value.preferences.visibleLibraryNavItems)
        assertEquals(NavDestination.All, vm.uiState.value.selectedDestination)
    }

    @Test
    fun `packageChangeFlow burst is debounced into a single catalog refresh`() = runTest {
        val (vm, repo, _) = createViewModel()
        advanceUntilIdle()
        assertEquals(1, repo.loadInstalledAppsCount)

        // 连续快速触发 4 次系统包变化事件（每次间隔 100ms，均在 350ms 防抖窗口内）
        repeat(4) {
            repo.packageChangeFlow.tryEmit(Unit)
            advanceTimeBy(100)
        }
        // 仍在防抖窗口内，尚未触发刷新
        assertEquals(1, repo.loadInstalledAppsCount)

        advanceUntilIdle()
        // 窗口结束后合并为单次刷新
        assertEquals(2, repo.loadInstalledAppsCount)
        assertFalse(vm.uiState.value.isLoading)
    }
}
