package com.elbadaernu.vr.backdesk.ui.launcher

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elbadaernu.vr.backdesk.core.catalog.AppCatalogMerger
import com.elbadaernu.vr.backdesk.core.customization.engine.LauncherQueryEngine
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationError
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationException
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.model.LibraryNavItem
import com.elbadaernu.vr.backdesk.core.customization.model.NavCounts
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconImportException
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.data.repository.LauncherAppRepository
import com.elbadaernu.vr.backdesk.domain.model.LauncherCategorySummary
import com.elbadaernu.vr.backdesk.platform.AppLocaleController
import com.elbadaernu.vr.backdesk.platform.ImagePickOutcome
import com.elbadaernu.vr.backdesk.platform.ImagePickerBridge
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 空间应用启动器核心状态机，协调应用目录、个性化持久化、组件探测与弹窗草稿。
 */
class LauncherViewModel(
    private val repository: LauncherAppRepository,
    private val imagePickerBridge: ImagePickerBridge,
    private val localeController: AppLocaleController,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val packageChangeDebounceMs: Long = DEFAULT_PACKAGE_CHANGE_DEBOUNCE_MS,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            presetIcons = repository.listPresetIcons(),
            currentLanguageTag = localeController.getCurrentLanguageTag(),
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var cachedInstalledApps: List<InstalledApp> = emptyList()
    private var cachedResolvedApps: List<ResolvedAppItem> = emptyList()
    private var cachedNavCounts: NavCounts = NavCounts()
    private var cachedCategories: List<LauncherCategorySummary> = emptyList()
    private var lastAppliedSnapshot: LauncherStateSnapshot? = null

    init {
        viewModelScope.launch {
            coroutineScope {
                val initDeferred = async { repository.initialize() }
                val appsDeferred = async { repository.loadInstalledApps() }
                initDeferred.await()
                cachedInstalledApps = appsDeferred.await()
            }
            recomputeAll(repository.customizationState.value, clearLoading = true)
            repository.customizationState.collect { snapshot ->
                if (snapshot !== lastAppliedSnapshot && snapshot != lastAppliedSnapshot) {
                    recomputeAll(snapshot)
                }
            }
        }
        viewModelScope.launch {
            @OptIn(FlowPreview::class)
            val changes = if (packageChangeDebounceMs > 0L) {
                repository.observePackageChanges().debounce(packageChangeDebounceMs)
            } else {
                repository.observePackageChanges()
            }
            changes.collect {
                refreshInstalledApps()
            }
        }
    }

    fun getCachedIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? = repository.getCachedIconBitmap(packageName, source, targetSizePx)

    suspend fun loadIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? = repository.loadIconBitmap(packageName, source, targetSizePx)

    fun onEvent(event: Event) {
        when (event) {
            is Event.SelectDestination -> selectDestination(event.destination)
            is Event.UpdateSearchQuery -> updateSearchQuery(event.query)
            is Event.SetLayoutMode -> updatePrefs { it.copy(layoutMode = event.mode) }
            is Event.SetSortOrder -> updatePrefs { it.copy(sortOrder = event.order) }
            Event.ToggleShowSystemInAll -> updatePrefs { it.copy(showSystemAppsInAll = !it.showSystemAppsInAll) }
            is Event.SetAllPackagesFilter -> updatePrefs { it.copy(allPackagesFilter = event.filter) }
            Event.ToggleIncludeHiddenInAllPackages -> updatePrefs {
                it.copy(includeHiddenInAllPackages = !it.includeHiddenInAllPackages)
            }
            Event.ToggleShowPackageNames -> updatePrefs { it.copy(showPackageNames = !it.showPackageNames) }
            is Event.SetThemeMode -> updatePrefs { it.copy(themeMode = event.mode) }
            Event.ToggleShowAdvancedSection -> toggleShowAdvancedSection()
            is Event.ToggleLibraryNavItem -> toggleLibraryNavItem(event.item)
            Event.OpenSettings -> _uiState.update { it.copy(isSettingsOpen = true) }
            Event.DismissSettings -> _uiState.update { it.copy(isSettingsOpen = false) }
            Event.RefreshCatalog -> viewModelScope.launch { refreshInstalledApps() }
            is Event.SetLanguage -> applyLanguage(event.languageTag)

            is Event.LaunchApp -> handleLaunchApp(event.item)
            is Event.TogglePinned -> viewModelScope.launch { repository.togglePinned(event.packageName) }
            is Event.SetHidden -> handleSetHidden(event.packageName, event.displayLabel, event.hidden)
            is Event.HideApps -> hideApps(event.packageNames)
            is Event.MoveAppsToCategory -> moveAppsToCategory(event.packageNames, event.categoryId)
            is Event.UndoHide -> viewModelScope.launch { repository.setHidden(event.packageName, false) }
            is Event.OpenAppInfo -> repository.openAppDetails(event.packageName)
            is Event.RequestUninstall -> repository.requestUninstall(event.packageName)
            Event.ConsumeNotice -> _uiState.update { it.copy(pendingNotice = null) }

            Event.OpenCreateCategory -> _uiState.update {
                it.copy(categoryEditorDraft = CategoryEditorDraft(editingCategoryId = null, nameInput = ""))
            }
            is Event.OpenRenameCategory -> _uiState.update {
                it.copy(
                    categoryEditorDraft = CategoryEditorDraft(
                        editingCategoryId = event.category.id,
                        nameInput = event.category.name,
                    )
                )
            }
            is Event.UpdateCategoryNameInput -> _uiState.update { state ->
                state.copy(
                    categoryEditorDraft = state.categoryEditorDraft?.copy(
                        nameInput = event.input,
                        error = null,
                    )
                )
            }
            Event.SubmitCategoryEditor -> submitCategoryEditor()
            Event.DismissCategoryEditor -> _uiState.update { it.copy(categoryEditorDraft = null) }
            is Event.RequestDeleteCategory -> _uiState.update { it.copy(deleteCategoryConfirm = event.category) }
            Event.ConfirmDeleteCategory -> confirmDeleteCategory()
            Event.DismissDeleteCategory -> _uiState.update { it.copy(deleteCategoryConfirm = null) }

            is Event.OpenAssignCategories -> _uiState.update {
                it.copy(
                    assignCategoriesDraft = AssignCategoriesDraft(
                        packageName = event.item.installed.packageName,
                        displayLabel = event.item.displayLabel,
                        selectedCategoryIds = event.item.categoryIds,
                    )
                )
            }
            is Event.ToggleCategoryAssignment -> toggleCategoryAssignment(event.categoryId)
            is Event.UpdateQuickCategoryInput -> _uiState.update { state ->
                state.copy(
                    assignCategoriesDraft = state.assignCategoriesDraft?.copy(
                        quickCategoryInput = event.input,
                        quickCategoryError = null,
                    )
                )
            }
            Event.QuickAddAndSelectCategory -> quickAddAndSelectCategory()
            Event.SaveCategoryAssignments -> saveCategoryAssignments()
            Event.DismissAssignCategories -> _uiState.update { it.copy(assignCategoriesDraft = null) }

            is Event.OpenCustomizeApp -> _uiState.update {
                it.copy(
                    customizeAppDraft = CustomizeAppDraft(
                        packageName = event.item.installed.packageName,
                        defaultLabel = event.item.installed.defaultLabel,
                        customNameInput = event.item.displayLabel,
                        selectedIconSource = event.item.effectiveIcon,
                    )
                )
            }
            is Event.UpdateCustomNameInput -> _uiState.update { state ->
                state.copy(customizeAppDraft = state.customizeAppDraft?.copy(customNameInput = event.input))
            }
            Event.ResetCustomNameDraft -> _uiState.update { state ->
                val draft = state.customizeAppDraft ?: return@update state
                state.copy(customizeAppDraft = draft.copy(customNameInput = draft.defaultLabel))
            }
            Event.PickCustomImage -> pickCustomImageForDraft()
            is Event.SelectPresetIconDraft -> _uiState.update { state ->
                state.copy(
                    customizeAppDraft = state.customizeAppDraft?.copy(
                        selectedIconSource = IconSource.Preset(event.presetId),
                        pendingImageUriString = null,
                    )
                )
            }
            Event.ResetIconDraft -> _uiState.update { state ->
                state.copy(
                    customizeAppDraft = state.customizeAppDraft?.copy(
                        selectedIconSource = IconSource.SystemDefault,
                        pendingImageUriString = null,
                    )
                )
            }
            Event.ResetAllCustomizeDraft -> _uiState.update { state ->
                val draft = state.customizeAppDraft ?: return@update state
                state.copy(
                    customizeAppDraft = draft.copy(
                        customNameInput = draft.defaultLabel,
                        selectedIconSource = IconSource.SystemDefault,
                        pendingImageUriString = null,
                    )
                )
            }
            Event.SaveCustomizeApp -> saveCustomizeApp()
            Event.DismissCustomizeApp -> _uiState.update { it.copy(customizeAppDraft = null) }

            is Event.OpenComponentsSheet -> openComponentsSheet(event.item)
            is Event.SelectComponentsTab -> _uiState.update { state ->
                state.copy(componentsDialogState = state.componentsDialogState?.copy(activeTab = event.tab))
            }
            is Event.UpdateComponentSearch -> _uiState.update { state ->
                state.copy(componentsDialogState = state.componentsDialogState?.copy(searchQuery = event.query))
            }
            is Event.LaunchComponentActivity -> launchComponentActivity(event.packageName, event.activityClassName)
            is Event.SetDefaultLaunchActivity -> setDefaultLaunchActivity(event.packageName, event.activityClassName)
            is Event.StartComponentService -> startComponentService(
                event.packageName,
                event.serviceClassName,
                event.serviceSimpleName,
            )
            Event.DismissComponentsSheet -> _uiState.update { it.copy(componentsDialogState = null) }
        }
    }

    private suspend fun refreshInstalledApps() {
        cachedInstalledApps = repository.loadInstalledApps()
        recomputeAll(repository.customizationState.value, clearLoading = true)
    }

    /**
     * 当已安装列表或个性化快照变更时，一次性重算合并条目、导航计数与当前展示列表。
     */
    private fun recomputeAll(
        snapshot: LauncherStateSnapshot,
        clearLoading: Boolean = false,
    ) {
        val currentState = _uiState.value
        val activeDest = validateDestination(currentState.selectedDestination, snapshot)
        val resolved = LauncherQueryEngine.resolveAll(cachedInstalledApps, snapshot)
        val counts = LauncherQueryEngine.computeCountsFromResolved(resolved, snapshot)
        val filtered = LauncherQueryEngine.filterAndSortResolved(
            resolved = resolved,
            snapshot = snapshot,
            destination = activeDest,
            query = currentState.searchQuery,
        )
        val categorySummaries = snapshot.categories.map { cat ->
            LauncherCategorySummary(
                category = cat,
                appCount = counts.byCategory[cat.id] ?: 0,
            )
        }

        cachedResolvedApps = resolved
        cachedNavCounts = counts
        cachedCategories = categorySummaries
        lastAppliedSnapshot = snapshot

        val updatedComponentsDialog = currentState.componentsDialogState?.let { dialog ->
            val newDefault = snapshot.overrides[dialog.packageName]?.customLaunchActivity
            dialog.copy(customDefaultActivity = newDefault)
        }

        _uiState.update {
            it.copy(
                isLoading = if (clearLoading) false else it.isLoading,
                selectedDestination = activeDest,
                visibleApps = filtered,
                categories = categorySummaries,
                navCounts = counts,
                preferences = snapshot.preferences,
                componentsDialogState = updatedComponentsDialog,
            )
        }
    }

    /**
     * 仅目的地或搜索关键字变化时复用已解析列表与计数，避免重复解析与统计开销。
     */
    private fun recomputeVisibleAppsOnly(snapshot: LauncherStateSnapshot) {
        if (lastAppliedSnapshot == null || snapshot != lastAppliedSnapshot) {
            recomputeAll(snapshot)
            return
        }
        val currentState = _uiState.value
        val activeDest = validateDestination(currentState.selectedDestination, snapshot)
        val filtered = LauncherQueryEngine.filterAndSortResolved(
            resolved = cachedResolvedApps,
            snapshot = snapshot,
            destination = activeDest,
            query = currentState.searchQuery,
        )
        _uiState.update {
            it.copy(
                selectedDestination = activeDest,
                visibleApps = filtered,
            )
        }
    }

    private fun validateDestination(
        destination: NavDestination,
        snapshot: LauncherStateSnapshot,
    ): NavDestination {
        if (destination is NavDestination.Category &&
            snapshot.categories.none { it.id == destination.categoryId }
        ) {
            return fallbackLibraryDestination(snapshot)
        }
        // 关闭「显示更多应用」后，高级分组不可见，禁止停留在其下的「全部安装包」视图
        if (destination == NavDestination.AllPackages && !snapshot.preferences.showAdvancedSection) {
            return fallbackLibraryDestination(snapshot)
        }
        // 入口被设置页隐藏时回退到首个可见入口，避免右侧停留在侧边栏没有高亮项的视图
        val navItem = LibraryNavItem.fromDestination(destination)
        if (navItem != null && navItem !in snapshot.preferences.visibleLibraryNavItems) {
            return fallbackLibraryDestination(snapshot)
        }
        return destination
    }

    /** 首个可见的应用库入口；偏好异常为空集时兜底到「全部应用」。 */
    private fun fallbackLibraryDestination(snapshot: LauncherStateSnapshot): NavDestination =
        LibraryNavItem.entries
            .firstOrNull { it in snapshot.preferences.visibleLibraryNavItems }
            ?.destination
            ?: NavDestination.All

    /**
     * 切换侧边栏「应用库」入口可见性。
     *
     * 禁止隐藏最后一项：应用库分组整体消失后用户无法再从侧边栏恢复入口；
     * 当前选中的入口被隐藏时，由 [validateDestination] 自动回退。
     */
    private fun toggleLibraryNavItem(item: LibraryNavItem) {
        // 在仓储的串行 transform 内计算，连续快速点击也不会基于过期快照覆盖彼此
        updatePrefs { prefs ->
            val next = if (item in prefs.visibleLibraryNavItems) {
                prefs.visibleLibraryNavItems - item
            } else {
                prefs.visibleLibraryNavItems + item
            }
            // 最后一项不允许隐藏，否则应用库分组会整体消失且无法从侧边栏恢复
            if (next.isEmpty()) prefs else prefs.copy(visibleLibraryNavItems = next)
        }
    }

    private fun toggleShowAdvancedSection() {
        val nextVisible = !_uiState.value.preferences.showAdvancedSection
        if (!nextVisible && _uiState.value.selectedDestination == NavDestination.AllPackages) {
            _uiState.update { it.copy(selectedDestination = NavDestination.All) }
            recomputeVisibleAppsOnly(repository.customizationState.value)
        }
        updatePrefs { it.copy(showAdvancedSection = nextVisible) }
    }

    private fun selectDestination(destination: NavDestination) {
        // 从设置页返回应用库：任何导航选择都应关闭设置页，避免设置页与导航高亮状态并存
        _uiState.update { it.copy(selectedDestination = destination, isSettingsOpen = false) }
        recomputeVisibleAppsOnly(repository.customizationState.value)
    }

    private fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        recomputeVisibleAppsOnly(repository.customizationState.value)
    }

    private fun updatePrefs(
        transform: (com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences) -> com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences,
    ) {
        viewModelScope.launch {
            repository.updatePreferences(transform)
        }
    }

    private fun applyLanguage(languageTag: String?) {
        localeController.setLanguageTag(languageTag)
        _uiState.update { it.copy(currentLanguageTag = localeController.getCurrentLanguageTag() ?: languageTag) }
    }

    private fun handleLaunchApp(item: ResolvedAppItem) {
        if (!item.isEffectiveLaunchable) {
            // 无默认入口的包直接打开组件浏览器，方便高级用户查看/拉起内部组件
            openComponentsSheet(item)
            return
        }
        val result = repository.launchApp(item.installed, item.customLaunchActivity)
        if (result == LaunchResult.Success) {
            viewModelScope.launch {
                repository.recordLaunch(item.installed.packageName, clockMs())
            }
        } else {
            _uiState.update {
                it.copy(pendingNotice = UiNotice.LaunchFailed(item.displayLabel, result))
            }
        }
    }

    private fun handleSetHidden(packageName: String, displayLabel: String, hidden: Boolean) {
        viewModelScope.launch {
            repository.setHidden(packageName, hidden)
            if (hidden) {
                _uiState.update {
                    it.copy(pendingNotice = UiNotice.AppHidden(packageName, displayLabel))
                }
            }
        }
    }

    /** 批量隐藏：逐项落盘后给出一次汇总反馈，避免每个应用各弹一条提示。 */
    private fun hideApps(packageNames: Set<String>) {
        if (packageNames.isEmpty()) return
        viewModelScope.launch {
            packageNames.forEach { repository.setHidden(it, true) }
            _uiState.update { it.copy(pendingNotice = UiNotice.AppsHidden(packageNames.size)) }
        }
    }

    /**
     * 将选中应用加入指定分类（保留已有分类，避免批量操作意外移除原有归属）。
     */
    private fun moveAppsToCategory(packageNames: Set<String>, categoryId: String) {
        if (packageNames.isEmpty()) return
        viewModelScope.launch {
            val categoriesByPackage = cachedResolvedApps.associate { it.installed.packageName to it.categoryIds }
            packageNames.forEach { packageName ->
                val current = categoriesByPackage[packageName].orEmpty()
                repository.setAppCategories(packageName, current + categoryId)
            }
        }
    }

    private fun submitCategoryEditor() {
        val draft = _uiState.value.categoryEditorDraft ?: return
        viewModelScope.launch {
            val result = if (draft.editingCategoryId == null) {
                repository.createCategory(draft.nameInput)
            } else {
                repository.renameCategory(draft.editingCategoryId, draft.nameInput)
            }
            result.onSuccess {
                _uiState.update { it.copy(categoryEditorDraft = null) }
            }.onFailure { err ->
                val errorCode = (err as? CategoryMutationException)?.error
                    ?: CategoryMutationError.EMPTY_NAME
                _uiState.update { state ->
                    state.copy(categoryEditorDraft = state.categoryEditorDraft?.copy(error = errorCode))
                }
            }
        }
    }

    private fun confirmDeleteCategory() {
        val category = _uiState.value.deleteCategoryConfirm ?: return
        viewModelScope.launch {
            repository.deleteCategory(category.id)
            _uiState.update { state ->
                val nextDest = if (state.selectedDestination == NavDestination.Category(category.id)) {
                    NavDestination.All
                } else {
                    state.selectedDestination
                }
                state.copy(
                    deleteCategoryConfirm = null,
                    selectedDestination = nextDest,
                )
            }
        }
    }

    private fun toggleCategoryAssignment(categoryId: String) {
        _uiState.update { state ->
            val draft = state.assignCategoriesDraft ?: return@update state
            val nextIds = if (categoryId in draft.selectedCategoryIds) {
                draft.selectedCategoryIds - categoryId
            } else {
                draft.selectedCategoryIds + categoryId
            }
            state.copy(assignCategoriesDraft = draft.copy(selectedCategoryIds = nextIds))
        }
    }

    private fun quickAddAndSelectCategory() {
        val draft = _uiState.value.assignCategoriesDraft ?: return
        viewModelScope.launch {
            repository.createCategory(draft.quickCategoryInput)
                .onSuccess { created ->
                    _uiState.update { state ->
                        val cur = state.assignCategoriesDraft ?: return@update state
                        state.copy(
                            assignCategoriesDraft = cur.copy(
                                selectedCategoryIds = cur.selectedCategoryIds + created.id,
                                quickCategoryInput = "",
                                quickCategoryError = null,
                            )
                        )
                    }
                }
                .onFailure { err ->
                    val code = (err as? CategoryMutationException)?.error
                        ?: CategoryMutationError.EMPTY_NAME
                    _uiState.update { state ->
                        state.copy(
                            assignCategoriesDraft = state.assignCategoriesDraft?.copy(
                                quickCategoryError = code,
                            )
                        )
                    }
                }
        }
    }

    private fun saveCategoryAssignments() {
        val draft = _uiState.value.assignCategoriesDraft ?: return
        viewModelScope.launch {
            repository.setAppCategories(draft.packageName, draft.selectedCategoryIds)
            _uiState.update { it.copy(assignCategoriesDraft = null) }
        }
    }

    private fun pickCustomImageForDraft() {
        viewModelScope.launch {
            when (val outcome = imagePickerBridge.pickImage()) {
                is ImagePickOutcome.Selected -> _uiState.update { state ->
                    state.copy(
                        customizeAppDraft = state.customizeAppDraft?.copy(
                            pendingImageUriString = outcome.uriString,
                        )
                    )
                }
                ImagePickOutcome.PickerUnavailable -> _uiState.update {
                    it.copy(pendingNotice = UiNotice.ImagePickerUnavailable)
                }
                ImagePickOutcome.Cancelled -> Unit
            }
        }
    }

    private fun saveCustomizeApp() {
        val draft = _uiState.value.customizeAppDraft ?: return
        if (draft.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(customizeAppDraft = draft.copy(isSaving = true)) }

            val pendingUri = draft.pendingImageUriString
            var finalIconSource = draft.selectedIconSource

            if (pendingUri != null) {
                val importResult = repository.importCustomIcon(draft.packageName, pendingUri)
                if (importResult.isFailure) {
                    val errorCode = (importResult.exceptionOrNull() as? IconImportException)?.error
                        ?: IconImportError.IO_ERROR
                    _uiState.update {
                        it.copy(
                            customizeAppDraft = draft.copy(isSaving = false),
                            pendingNotice = UiNotice.IconImportFailed(errorCode),
                        )
                    }
                    return@launch
                }
                finalIconSource = IconSource.CustomFile(importResult.getOrThrow())
            } else if (finalIconSource !is IconSource.CustomFile) {
                // 若用户恢复默认或切换为内置预设，同步清理私有目录下的旧图片
                repository.deleteCustomIcon(draft.packageName)
            }

            val trimmedName = draft.customNameInput.trim()
            val labelToSave = if (trimmedName.isEmpty() || trimmedName == draft.defaultLabel) {
                null
            } else {
                trimmedName
            }
            repository.updateAppCustomization(
                packageName = draft.packageName,
                customLabel = labelToSave,
                iconSource = finalIconSource,
            )
            _uiState.update { it.copy(customizeAppDraft = null) }
        }
    }

    private fun openComponentsSheet(item: ResolvedAppItem) {
        val pkg = item.installed.packageName
        _uiState.update {
            it.copy(
                componentsDialogState = AppComponentsDialogState(
                    packageName = pkg,
                    displayLabel = item.displayLabel,
                    customDefaultActivity = item.customLaunchActivity,
                    isLoading = true,
                )
            )
        }
        viewModelScope.launch {
            val loaded = repository.loadPackageComponents(pkg)
            _uiState.update { state ->
                val current = state.componentsDialogState
                if (current != null && current.packageName == pkg) {
                    state.copy(
                        componentsDialogState = current.copy(
                            isLoading = false,
                            components = loaded,
                        )
                    )
                } else {
                    state
                }
            }
        }
    }

    private fun launchComponentActivity(packageName: String, activityClassName: String) {
        val result = repository.launchActivity(packageName, activityClassName)
        if (result == LaunchResult.Success) {
            viewModelScope.launch {
                repository.recordLaunch(packageName, clockMs())
            }
        } else {
            val simpleName = AppCatalogMerger.extractSimpleName(activityClassName)
            _uiState.update {
                it.copy(pendingNotice = UiNotice.LaunchFailed(simpleName, result))
            }
        }
    }

    private fun setDefaultLaunchActivity(packageName: String, activityClassName: String?) {
        viewModelScope.launch {
            repository.setCustomLaunchActivity(packageName, activityClassName)
            val simpleName = activityClassName?.let { AppCatalogMerger.extractSimpleName(it) }
            _uiState.update {
                it.copy(pendingNotice = UiNotice.DefaultActivityUpdated(simpleName))
            }
        }
    }

    private fun startComponentService(
        packageName: String,
        serviceClassName: String,
        serviceSimpleName: String,
    ) {
        val result = repository.startExportedService(packageName, serviceClassName)
        _uiState.update {
            it.copy(pendingNotice = UiNotice.ServiceFeedback(serviceSimpleName, result))
        }
    }

    private companion object {
        const val DEFAULT_PACKAGE_CHANGE_DEBOUNCE_MS = 350L
    }
}
