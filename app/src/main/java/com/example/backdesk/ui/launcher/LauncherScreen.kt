package com.example.backdesk.ui.launcher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.backdesk.R
import com.example.backdesk.core.customization.model.LayoutMode
import com.example.backdesk.core.customization.model.NavDestination
import com.example.backdesk.core.model.IconImportError
import com.example.backdesk.core.model.LaunchResult
import com.example.backdesk.core.model.ServiceStartResult
import com.example.backdesk.platform.LauncherContainer
import com.example.backdesk.ui.launcher.components.AppComponentsSheet
import com.example.backdesk.ui.launcher.components.AppGrid
import com.example.backdesk.ui.launcher.components.AppList
import com.example.backdesk.ui.launcher.components.AssignCategoriesSheet
import com.example.backdesk.ui.launcher.components.CategoryEditorDialog
import com.example.backdesk.ui.launcher.components.CustomizeAppSheet
import com.example.backdesk.ui.launcher.components.DeleteCategoryConfirmDialog
import com.example.backdesk.ui.launcher.components.EmptyStateView
import com.example.backdesk.ui.launcher.components.LauncherSidebar
import com.example.backdesk.ui.launcher.components.LauncherSettingsPage
import com.example.backdesk.ui.launcher.components.LauncherTopBar
import com.example.backdesk.ui.theme.AppPopupTheme
import com.example.backdesk.ui.theme.BackDeskTheme
import com.pico.spatial.ui.design.CircularProgressIndicator
import com.pico.spatial.ui.design.VerticalDivider
import com.pico.spatial.ui.design.windows.LocalSnackbarHostState
import com.pico.spatial.ui.design.windows.SnackbarHost
import com.pico.spatial.ui.design.windows.SnackbarResult

/**
 * Spatial 应用启动器主屏幕：通过 ViewModel 收集状态并调度全套 Planar 浏览与管理弹窗。
 */
@Composable
fun LauncherScreen() {
    val viewModel: LauncherViewModel = viewModel(factory = LauncherContainer.viewModelFactory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackDeskTheme(mode = state.preferences.themeMode) {
        SnackbarHost {
            LauncherNoticeObserver(
                pendingNotice = state.pendingNotice,
                onConsume = { viewModel.onEvent(Event.ConsumeNotice) },
                onUndoHide = { pkg -> viewModel.onEvent(Event.UndoHide(pkg)) },
            )

            LauncherContent(
                state = state,
                onEvent = viewModel::onEvent,
                loadIconBitmap = viewModel::loadIconBitmap,
            )
        }
    }
}

@Composable
private fun LauncherNoticeObserver(
    pendingNotice: UiNotice?,
    onConsume: () -> Unit,
    onUndoHide: (String) -> Unit,
) {
    val host = LocalSnackbarHostState.current
    val context = LocalContext.current

    LaunchedEffect(pendingNotice) {
        val notice = pendingNotice ?: return@LaunchedEffect
        val message = resolveNoticeMessage(context, notice)
        val actionLabel = if (notice is UiNotice.AppHidden) {
            context.getString(R.string.action_undo)
        } else {
            null
        }
        onConsume()
        val result = if (actionLabel != null) {
            host.show(message = message, action = actionLabel)
        } else {
            host.show(message = message)
        }
        if (notice is UiNotice.AppHidden && result == SnackbarResult.ActionPerformed) {
            onUndoHide(notice.packageName)
        }
    }
}

private fun resolveNoticeMessage(
    context: android.content.Context,
    notice: UiNotice,
): String = when (notice) {
    is UiNotice.AppHidden ->
        context.getString(R.string.notice_app_hidden, notice.displayLabel)
    is UiNotice.LaunchFailed -> when (notice.result) {
        LaunchResult.NotLaunchable ->
            context.getString(R.string.notice_launch_not_launchable, notice.displayLabel)
        is LaunchResult.PermissionDenied ->
            context.getString(R.string.notice_launch_permission_denied, notice.displayLabel)
        LaunchResult.ComponentNotFound ->
            context.getString(R.string.notice_launch_not_found, notice.displayLabel)
        is LaunchResult.Failed,
        LaunchResult.Success ->
            context.getString(R.string.notice_launch_failed, notice.displayLabel)
    }
    is UiNotice.ServiceFeedback -> when (notice.result) {
        ServiceStartResult.Started ->
            context.getString(R.string.notice_service_started, notice.serviceName)
        ServiceStartResult.BackgroundRestricted ->
            context.getString(R.string.notice_service_bg_restricted)
        is ServiceStartResult.PermissionDenied ->
            context.getString(R.string.notice_service_permission_denied, notice.serviceName)
        ServiceStartResult.ComponentNotFound,
        is ServiceStartResult.Failed ->
            context.getString(R.string.notice_service_failed, notice.serviceName)
    }
    is UiNotice.IconImportFailed -> when (notice.error) {
        IconImportError.FILE_TOO_LARGE -> context.getString(R.string.notice_icon_too_large)
        IconImportError.INVALID_IMAGE -> context.getString(R.string.notice_icon_invalid)
        IconImportError.IO_ERROR -> context.getString(R.string.notice_icon_io_error)
    }
    UiNotice.ImagePickerUnavailable ->
        context.getString(R.string.notice_image_picker_unavailable)
    is UiNotice.DefaultActivityUpdated -> if (notice.activitySimpleName != null) {
        context.getString(R.string.notice_default_activity_set, notice.activitySimpleName)
    } else {
        context.getString(R.string.notice_default_activity_reset)
    }
}

@Composable
private fun LauncherContent(
    state: LauncherUiState,
    onEvent: (Event) -> Unit,
    loadIconBitmap: suspend (String, com.example.backdesk.core.model.IconSource, Int) -> android.graphics.Bitmap?,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        LauncherSidebar(
            selectedDestination = if (state.isSettingsOpen) null else state.selectedDestination,
            navCounts = state.navCounts,
            categories = state.categories,
            showAdvancedSection = state.preferences.showAdvancedSection,
            onSelectDestination = { onEvent(Event.SelectDestination(it)) },
            onOpenHiddenApps = { onEvent(Event.SelectDestination(NavDestination.Hidden)) },
            onOpenSettings = { onEvent(Event.OpenSettings) },
            onCreateCategory = { onEvent(Event.OpenCreateCategory) },
            onRenameCategory = { onEvent(Event.OpenRenameCategory(it)) },
            onDeleteCategory = { onEvent(Event.RequestDeleteCategory(it)) },
        )

        VerticalDivider()

        if (state.isSettingsOpen) {
            LauncherSettingsPage(
                preferences = state.preferences,
                packageCount = state.navCounts.allPackages,
                hiddenPackageCount = state.navCounts.hidden,
                currentLanguageTag = state.currentLanguageTag,
                onToggleShowSystemAppsInAll = { onEvent(Event.ToggleShowSystemInAll) },
                onToggleShowPackageNames = { onEvent(Event.ToggleShowPackageNames) },
                onToggleIncludeHiddenInAllPackages = { onEvent(Event.ToggleIncludeHiddenInAllPackages) },
                onToggleShowAdvancedSection = { onEvent(Event.ToggleShowAdvancedSection) },
                onLayoutModeChange = { onEvent(Event.SetLayoutMode(it)) },
                onThemeModeChange = { onEvent(Event.SetThemeMode(it)) },
                onLanguageSelected = { onEvent(Event.SetLanguage(it)) },
                onRefreshCatalog = { onEvent(Event.RefreshCatalog) },
                onBack = { onEvent(Event.DismissSettings) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                LauncherTopBar(
                    destination = state.selectedDestination,
                    searchQuery = state.searchQuery,
                    preferences = state.preferences,
                    onSearchQueryChange = { onEvent(Event.UpdateSearchQuery(it)) },
                    onLayoutModeChange = { onEvent(Event.SetLayoutMode(it)) },
                    onSortOrderChange = { onEvent(Event.SetSortOrder(it)) },
                    onAllPackagesFilterChange = { onEvent(Event.SetAllPackagesFilter(it)) },
                    onToggleIncludeHiddenInAllPackages = { onEvent(Event.ToggleIncludeHiddenInAllPackages) },
                    onToggleShowSystemInHome = { onEvent(Event.ToggleShowSystemInAll) },
                    onRefreshCatalog = { onEvent(Event.RefreshCatalog) },
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                ) {
                    when {
                        state.isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        state.visibleApps.isEmpty() -> {
                            EmptyStateView(
                                destination = state.selectedDestination,
                                searchQuery = state.searchQuery,
                                onClearSearch = { onEvent(Event.UpdateSearchQuery("")) },
                            )
                        }
                        state.preferences.layoutMode == LayoutMode.GRID -> {
                            AppGrid(
                                apps = state.visibleApps,
                                showBadgeMeta = state.selectedDestination == NavDestination.AllPackages,
                                showPackageNames = state.preferences.showPackageNames,
                                loadIconBitmap = loadIconBitmap,
                                onAppClick = { onEvent(Event.LaunchApp(it)) },
                                onInspectComponents = { onEvent(Event.OpenComponentsSheet(it)) },
                                onTogglePin = { onEvent(Event.TogglePinned(it.installed.packageName)) },
                                onAssignCategories = { onEvent(Event.OpenAssignCategories(it)) },
                                onCustomize = { onEvent(Event.OpenCustomizeApp(it)) },
                                onToggleHidden = {
                                    onEvent(
                                        Event.SetHidden(
                                            packageName = it.installed.packageName,
                                            displayLabel = it.displayLabel,
                                            hidden = !it.isHidden,
                                        )
                                    )
                                },
                                onAppInfo = { onEvent(Event.OpenAppInfo(it.installed.packageName)) },
                                onUninstall = { onEvent(Event.RequestUninstall(it.installed.packageName)) },
                            )
                        }
                        else -> {
                            AppList(
                                apps = state.visibleApps,
                                showHiddenQuickUnhide = state.selectedDestination == NavDestination.Hidden,
                                loadIconBitmap = loadIconBitmap,
                                onAppClick = { onEvent(Event.LaunchApp(it)) },
                                onInspectComponents = { onEvent(Event.OpenComponentsSheet(it)) },
                                onTogglePin = { onEvent(Event.TogglePinned(it.installed.packageName)) },
                                onAssignCategories = { onEvent(Event.OpenAssignCategories(it)) },
                                onCustomize = { onEvent(Event.OpenCustomizeApp(it)) },
                                onToggleHidden = {
                                    onEvent(
                                        Event.SetHidden(
                                            packageName = it.installed.packageName,
                                            displayLabel = it.displayLabel,
                                            hidden = !it.isHidden,
                                        )
                                    )
                                },
                                onAppInfo = { onEvent(Event.OpenAppInfo(it.installed.packageName)) },
                                onUninstall = { onEvent(Event.RequestUninstall(it.installed.packageName)) },
                            )
                        }
                    }
                }
            }
        }
    }

    // 各类模态编辑与浏览器弹窗：系统材质为白色底，统一套用浅色浮层主题
    AppPopupTheme {
        CustomizeAppSheet(
            draft = state.customizeAppDraft,
            presets = state.presetIcons,
            loadIconBitmap = loadIconBitmap,
            onNameChange = { onEvent(Event.UpdateCustomNameInput(it)) },
            onResetName = { onEvent(Event.ResetCustomNameDraft) },
            onPickImage = { onEvent(Event.PickCustomImage) },
            onSelectPreset = { onEvent(Event.SelectPresetIconDraft(it)) },
            onResetIcon = { onEvent(Event.ResetIconDraft) },
            onResetAll = { onEvent(Event.ResetAllCustomizeDraft) },
            onSave = { onEvent(Event.SaveCustomizeApp) },
            onDismiss = { onEvent(Event.DismissCustomizeApp) },
        )

        AssignCategoriesSheet(
            draft = state.assignCategoriesDraft,
            categories = state.categories,
            onToggleCategory = { onEvent(Event.ToggleCategoryAssignment(it)) },
            onQuickInputChange = { onEvent(Event.UpdateQuickCategoryInput(it)) },
            onQuickAddCategory = { onEvent(Event.QuickAddAndSelectCategory) },
            onSave = { onEvent(Event.SaveCategoryAssignments) },
            onDismiss = { onEvent(Event.DismissAssignCategories) },
        )

        CategoryEditorDialog(
            draft = state.categoryEditorDraft,
            onNameChange = { onEvent(Event.UpdateCategoryNameInput(it)) },
            onSubmit = { onEvent(Event.SubmitCategoryEditor) },
            onDismiss = { onEvent(Event.DismissCategoryEditor) },
        )

        DeleteCategoryConfirmDialog(
            category = state.deleteCategoryConfirm,
            onConfirm = { onEvent(Event.ConfirmDeleteCategory) },
            onDismiss = { onEvent(Event.DismissDeleteCategory) },
        )

        AppComponentsSheet(
            state = state.componentsDialogState,
            onSelectTab = { onEvent(Event.SelectComponentsTab(it)) },
            onSearchChange = { onEvent(Event.UpdateComponentSearch(it)) },
            onLaunchActivity = { pkg, cls -> onEvent(Event.LaunchComponentActivity(pkg, cls)) },
            onSetDefaultActivity = { pkg, cls -> onEvent(Event.SetDefaultLaunchActivity(pkg, cls)) },
            onStartService = { pkg, cls, simple ->
                onEvent(Event.StartComponentService(pkg, cls, simple))
            },
            onDismiss = { onEvent(Event.DismissComponentsSheet) },
        )
    }
}
