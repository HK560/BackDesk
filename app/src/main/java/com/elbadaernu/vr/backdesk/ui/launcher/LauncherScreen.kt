package com.elbadaernu.vr.backdesk.ui.launcher

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.NavCounts
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult
import com.elbadaernu.vr.backdesk.domain.model.LauncherCategorySummary
import com.elbadaernu.vr.backdesk.platform.LauncherContainer
import com.elbadaernu.vr.backdesk.ui.launcher.components.AppComponentsSheet
import com.elbadaernu.vr.backdesk.ui.launcher.components.AppEditAnimatedVisibility
import com.elbadaernu.vr.backdesk.ui.launcher.components.AppEditSelectionBar
import com.elbadaernu.vr.backdesk.ui.launcher.components.AppGrid
import com.elbadaernu.vr.backdesk.ui.launcher.components.AppList
import com.elbadaernu.vr.backdesk.ui.launcher.components.AssignCategoriesSheet
import com.elbadaernu.vr.backdesk.ui.launcher.components.CategoryEditorDialog
import com.elbadaernu.vr.backdesk.ui.launcher.components.CustomizeAppSheet
import com.elbadaernu.vr.backdesk.ui.launcher.components.DeleteCategoryConfirmDialog
import com.elbadaernu.vr.backdesk.ui.launcher.components.EmptyStateView
import com.elbadaernu.vr.backdesk.ui.launcher.components.LauncherSettingsPage
import com.elbadaernu.vr.backdesk.ui.launcher.components.LauncherSidebar
import com.elbadaernu.vr.backdesk.ui.launcher.components.LauncherTopBar
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskTheme
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.CircularProgressIndicator
import com.pico.spatial.ui.design.VerticalDivider
import com.pico.spatial.ui.design.windows.LocalSnackbarHostState
import com.pico.spatial.ui.design.windows.SnackbarHost
import com.pico.spatial.ui.design.windows.SnackbarResult

private enum class ContentBodyState {
    LOADING,
    EMPTY,
    GRID,
    LIST,
}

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

            LauncherMainWorkspace(
                isLoading = state.isLoading,
                selectedDestination = state.selectedDestination,
                searchQuery = state.searchQuery,
                visibleApps = state.visibleApps,
                categories = state.categories,
                navCounts = state.navCounts,
                preferences = state.preferences,
                currentLanguageTag = state.currentLanguageTag,
                isSettingsOpen = state.isSettingsOpen,
                onEvent = viewModel::onEvent,
                loadIconBitmap = viewModel::loadIconBitmap,
                getCachedIconBitmap = viewModel::getCachedIconBitmap,
            )

            LauncherDialogsHost(
                presetIcons = state.presetIcons,
                categories = state.categories,
                customizeAppDraft = state.customizeAppDraft,
                assignCategoriesDraft = state.assignCategoriesDraft,
                categoryEditorDraft = state.categoryEditorDraft,
                deleteCategoryConfirm = state.deleteCategoryConfirm,
                componentsDialogState = state.componentsDialogState,
                onEvent = viewModel::onEvent,
                loadIconBitmap = viewModel::loadIconBitmap,
                getCachedIconBitmap = viewModel::getCachedIconBitmap,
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
    is UiNotice.AppsHidden ->
        context.getString(R.string.notice_apps_hidden, notice.count)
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

/**
 * 启动器主工作区：与模态弹窗草稿状态隔离，避免编辑弹窗输入引起应用列表/网格重绘。
 */
@Composable
private fun LauncherMainWorkspace(
    isLoading: Boolean,
    selectedDestination: NavDestination,
    searchQuery: String,
    visibleApps: List<ResolvedAppItem>,
    categories: List<LauncherCategorySummary>,
    navCounts: NavCounts,
    preferences: LauncherPreferences,
    currentLanguageTag: String?,
    isSettingsOpen: Boolean,
    onEvent: (Event) -> Unit,
    loadIconBitmap: suspend (String, IconSource, Int) -> Bitmap?,
    getCachedIconBitmap: (String, IconSource, Int) -> Bitmap?,
) {
    val reducedMotion = rememberReducedMotion()
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    // 编辑模式为纯界面态：进入长按触发，退出时清空多选，避免选择集与可见列表不一致
    var isEditing by remember { mutableStateOf(false) }
    var selectedPackageNames by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun exitEditMode() {
        isEditing = false
        selectedPackageNames = emptySet()
    }

    LaunchedEffect(selectedDestination, preferences.layoutMode, isSettingsOpen) {
        if (isEditing) {
            isEditing = false
            selectedPackageNames = emptySet()
        }
    }

    // 切换导航目的地时复位列表顶部，避免停留在前一视图的滚动偏移位置
    LaunchedEffect(selectedDestination) {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.scrollToItem(0)
        }
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    val onAppClick = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.LaunchApp(item)) } }
    val onInspectComponents = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.OpenComponentsSheet(item)) } }
    val onTogglePin = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.TogglePinned(item.installed.packageName)) } }
    val onAssignCategories = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.OpenAssignCategories(item)) } }
    val onCustomize = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.OpenCustomizeApp(item)) } }
    val onToggleHidden = remember(onEvent) {
        { item: ResolvedAppItem ->
            onEvent(
                Event.SetHidden(
                    packageName = item.installed.packageName,
                    displayLabel = item.displayLabel,
                    hidden = !item.isHidden,
                )
            )
        }
    }
    val onAppInfo = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.OpenAppInfo(item.installed.packageName)) } }
    val onUninstall = remember(onEvent) { { item: ResolvedAppItem -> onEvent(Event.RequestUninstall(item.installed.packageName)) } }

    val onEnterEditMode: () -> Unit = {
        // 编辑模式内再次长按不应重置已有多选
        if (!isEditing) {
            isEditing = true
            selectedPackageNames = emptySet()
        }
    }
    val onToggleSelection: (ResolvedAppItem) -> Unit = { item ->
        val packageName = item.installed.packageName
        selectedPackageNames = if (packageName in selectedPackageNames) {
            selectedPackageNames - packageName
        } else {
            selectedPackageNames + packageName
        }
    }
    val selectedApps = visibleApps.filter { it.installed.packageName in selectedPackageNames }
    val selectionBarVisible = isEditing && selectedApps.isNotEmpty()
    // 隐藏入口仅在存在可隐藏应用且当前不处于「已隐藏应用」视图时提供
    val canHideSelected = selectedDestination != NavDestination.Hidden && selectedApps.any { !it.isHidden }
    val onHideSelectedApps: () -> Unit = {
        val targets = selectedApps.filter { !it.isHidden }
            .map { it.installed.packageName }
            .toSet()
        if (targets.isNotEmpty()) {
            onEvent(Event.HideApps(targets))
        }
        selectedPackageNames = emptySet()
    }
    val onMoveSelectedToCategory: (String) -> Unit = { categoryId ->
        val targets = selectedApps.map { it.installed.packageName }.toSet()
        if (targets.isNotEmpty()) {
            onEvent(Event.MoveAppsToCategory(targets, categoryId))
        }
        selectedPackageNames = emptySet()
    }

    Row(modifier = Modifier.fillMaxSize()) {
        LauncherSidebar(
            selectedDestination = if (isSettingsOpen) null else selectedDestination,
            navCounts = navCounts,
            categories = categories,
            showAdvancedSection = preferences.showAdvancedSection,
            visibleNavItems = preferences.visibleLibraryNavItems,
            onSelectDestination = { onEvent(Event.SelectDestination(it)) },
            onOpenHiddenApps = { onEvent(Event.SelectDestination(NavDestination.Hidden)) },
            onOpenSettings = { onEvent(Event.OpenSettings) },
            onCreateCategory = { onEvent(Event.OpenCreateCategory) },
            onRenameCategory = { onEvent(Event.OpenRenameCategory(it)) },
            onDeleteCategory = { onEvent(Event.RequestDeleteCategory(it)) },
        )

        VerticalDivider()

        AnimatedContent(
            targetState = isSettingsOpen,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing)) togetherWith
                        fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing))
                } else if (targetState) {
                    // 进入设置页：右侧轻幅滑入并淡入
                    (fadeIn(tween(BackDeskMotion.DURATION_SHORT_2, easing = BackDeskMotion.DecelerateEasing)) +
                        slideInHorizontally(animationSpec = BackDeskMotion.springSteady()) { it / 16 }) togetherWith
                        (fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.AccelerateEasing)) +
                            slideOutHorizontally(
                                tween(BackDeskMotion.DURATION_SHORT_2, easing = BackDeskMotion.AccelerateEasing)
                            ) { -it / 24 })
                } else {
                    // 返回应用库：左侧轻幅回位并淡入
                    (fadeIn(tween(BackDeskMotion.DURATION_SHORT_2, easing = BackDeskMotion.DecelerateEasing)) +
                        slideInHorizontally(animationSpec = BackDeskMotion.springSteady()) { -it / 16 }) togetherWith
                        (fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.AccelerateEasing)) +
                            slideOutHorizontally(
                                tween(BackDeskMotion.DURATION_SHORT_2, easing = BackDeskMotion.AccelerateEasing)
                            ) { it / 24 })
                }
            },
            label = "workspace_pane_transition",
        ) { settingsOpen ->
            if (settingsOpen) {
                LauncherSettingsPage(
                    preferences = preferences,
                    currentLanguageTag = currentLanguageTag,
                    onToggleShowSystemAppsInAll = { onEvent(Event.ToggleShowSystemInAll) },
                    onToggleShowPackageNames = { onEvent(Event.ToggleShowPackageNames) },
                    onToggleIncludeHiddenInAllPackages = { onEvent(Event.ToggleIncludeHiddenInAllPackages) },
                    onToggleShowAdvancedSection = { onEvent(Event.ToggleShowAdvancedSection) },
                    onToggleLibraryNavItem = { onEvent(Event.ToggleLibraryNavItem(it)) },
                    onLayoutModeChange = { onEvent(Event.SetLayoutMode(it)) },
                    onThemeModeChange = { onEvent(Event.SetThemeMode(it)) },
                    onLanguageSelected = { onEvent(Event.SetLanguage(it)) },
                    onRefreshCatalog = { onEvent(Event.RefreshCatalog) },
                    onBack = { onEvent(Event.DismissSettings) },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    LauncherTopBar(
                        destination = selectedDestination,
                        searchQuery = searchQuery,
                        preferences = preferences,
                        isEditing = isEditing,
                        onExitEditing = { exitEditMode() },
                        onSearchQueryChange = { onEvent(Event.UpdateSearchQuery(it)) },
                        onLayoutModeChange = { onEvent(Event.SetLayoutMode(it)) },
                        onSortOrderChange = { onEvent(Event.SetSortOrder(it)) },
                        onAllPackagesFilterChange = { onEvent(Event.SetAllPackagesFilter(it)) },
                        onToggleIncludeHiddenInAllPackages = { onEvent(Event.ToggleIncludeHiddenInAllPackages) },
                        onToggleShowSystemInHome = { onEvent(Event.ToggleShowSystemInAll) },
                        onRefreshCatalog = { onEvent(Event.RefreshCatalog) },
                    )

                    val bodyState = when {
                        isLoading -> ContentBodyState.LOADING
                        visibleApps.isEmpty() -> ContentBodyState.EMPTY
                        preferences.layoutMode == LayoutMode.GRID -> ContentBodyState.GRID
                        else -> ContentBodyState.LIST
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            // 编辑模式下点击内容区空白处退出；用 pointerInput 只吞点击、不产生多余无障碍节点
                            .pointerInput(isEditing) {
                                if (!isEditing) return@pointerInput
                                detectTapGestures { exitEditMode() }
                            },
                    ) {
                        AnimatedContent(
                            targetState = bodyState,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing)) togetherWith
                                        fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing))
                                } else {
                                    (fadeIn(tween(BackDeskMotion.DURATION_SHORT_2, easing = BackDeskMotion.DecelerateEasing)) +
                                        scaleIn(
                                            initialScale = 0.985f,
                                            animationSpec = tween(
                                                BackDeskMotion.DURATION_SHORT_2,
                                                easing = BackDeskMotion.DecelerateEasing,
                                            ),
                                        )) togetherWith
                                        fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.AccelerateEasing))
                                }
                            },
                            label = "content_body_transition",
                        ) { target ->
                            when (target) {
                                ContentBodyState.LOADING -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                                ContentBodyState.EMPTY -> {
                                    EmptyStateView(
                                        destination = selectedDestination,
                                        searchQuery = searchQuery,
                                        onClearSearch = { onEvent(Event.UpdateSearchQuery("")) },
                                    )
                                }
                                ContentBodyState.GRID -> {
                                    AppGrid(
                                        apps = visibleApps,
                                        showBadgeMeta = selectedDestination == NavDestination.AllPackages,
                                        showPackageNames = preferences.showPackageNames,
                                        isEditing = isEditing,
                                        selectedPackageNames = selectedPackageNames,
                                        loadIconBitmap = loadIconBitmap,
                                        getCachedIconBitmap = getCachedIconBitmap,
                                        onAppClick = onAppClick,
                                        onEnterEditMode = onEnterEditMode,
                                        onToggleSelection = onToggleSelection,
                                        onInspectComponents = onInspectComponents,
                                        onTogglePin = onTogglePin,
                                        onAssignCategories = onAssignCategories,
                                        onCustomize = onCustomize,
                                        onToggleHidden = onToggleHidden,
                                        onAppInfo = onAppInfo,
                                        onUninstall = onUninstall,
                                        gridState = gridState,
                                        bottomInset = if (selectionBarVisible) 64.dp else 0.dp,
                                    )
                                }
                                ContentBodyState.LIST -> {
                                    AppList(
                                        apps = visibleApps,
                                        showHiddenQuickUnhide = selectedDestination == NavDestination.Hidden,
                                        isEditing = isEditing,
                                        selectedPackageNames = selectedPackageNames,
                                        loadIconBitmap = loadIconBitmap,
                                        getCachedIconBitmap = getCachedIconBitmap,
                                        onAppClick = onAppClick,
                                        onEnterEditMode = onEnterEditMode,
                                        onToggleSelection = onToggleSelection,
                                        onInspectComponents = onInspectComponents,
                                        onTogglePin = onTogglePin,
                                        onAssignCategories = onAssignCategories,
                                        onCustomize = onCustomize,
                                        onToggleHidden = onToggleHidden,
                                        onAppInfo = onAppInfo,
                                        onUninstall = onUninstall,
                                        listState = listState,
                                        bottomInset = if (selectionBarVisible) 64.dp else 0.dp,
                                    )
                                }
                            }
                        }

                        AppEditAnimatedVisibility(
                            visible = selectionBarVisible,
                            enter = if (reducedMotion) {
                                fadeIn(tween(BackDeskMotion.DURATION_SHORT_1))
                            } else {
                                fadeIn(tween(BackDeskMotion.DURATION_SHORT_2)) +
                                    slideInVertically(animationSpec = BackDeskMotion.springSteady()) { it / 3 }
                            },
                            exit = fadeOut(tween(BackDeskMotion.DURATION_SHORT_1)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp),
                        ) {
                            AppEditSelectionBar(
                                selectedCount = selectedApps.size,
                                categories = categories,
                                canHide = canHideSelected,
                                onMoveToCategory = onMoveSelectedToCategory,
                                onHide = onHideSelectedApps,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 各类模态编辑与浏览器弹窗宿主：系统材质为白色底，统一套用浅色浮层主题。
 */
@Composable
private fun LauncherDialogsHost(
    presetIcons: List<PresetIconDefinition>,
    categories: List<LauncherCategorySummary>,
    customizeAppDraft: CustomizeAppDraft?,
    assignCategoriesDraft: AssignCategoriesDraft?,
    categoryEditorDraft: CategoryEditorDraft?,
    deleteCategoryConfirm: AppCategory?,
    componentsDialogState: AppComponentsDialogState?,
    onEvent: (Event) -> Unit,
    loadIconBitmap: suspend (String, IconSource, Int) -> Bitmap?,
    getCachedIconBitmap: (String, IconSource, Int) -> Bitmap?,
) {
    AppPopupTheme {
        CustomizeAppSheet(
            draft = customizeAppDraft,
            presets = presetIcons,
            loadIconBitmap = loadIconBitmap,
            getCachedIconBitmap = getCachedIconBitmap,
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
            draft = assignCategoriesDraft,
            categories = categories,
            onToggleCategory = { onEvent(Event.ToggleCategoryAssignment(it)) },
            onQuickInputChange = { onEvent(Event.UpdateQuickCategoryInput(it)) },
            onQuickAddCategory = { onEvent(Event.QuickAddAndSelectCategory) },
            onSave = { onEvent(Event.SaveCategoryAssignments) },
            onDismiss = { onEvent(Event.DismissAssignCategories) },
        )

        CategoryEditorDialog(
            draft = categoryEditorDraft,
            onNameChange = { onEvent(Event.UpdateCategoryNameInput(it)) },
            onSubmit = { onEvent(Event.SubmitCategoryEditor) },
            onDismiss = { onEvent(Event.DismissCategoryEditor) },
        )

        DeleteCategoryConfirmDialog(
            category = deleteCategoryConfirm,
            onConfirm = { onEvent(Event.ConfirmDeleteCategory) },
            onDismiss = { onEvent(Event.DismissDeleteCategory) },
        )

        AppComponentsSheet(
            state = componentsDialogState,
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
