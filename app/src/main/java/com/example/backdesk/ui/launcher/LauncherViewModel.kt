package com.example.backdesk.ui.launcher

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backdesk.core.catalog.AppCatalogMerger
import com.example.backdesk.core.customization.engine.LauncherQueryEngine
import com.example.backdesk.core.customization.model.CategoryMutationError
import com.example.backdesk.core.customization.model.CategoryMutationException
import com.example.backdesk.core.customization.model.LauncherStateSnapshot
import com.example.backdesk.core.customization.model.NavDestination
import com.example.backdesk.core.customization.model.ResolvedAppItem
import com.example.backdesk.core.model.IconImportError
import com.example.backdesk.core.model.IconImportException
import com.example.backdesk.core.model.IconSource
import com.example.backdesk.core.model.InstalledApp
import com.example.backdesk.core.model.LaunchResult
import com.example.backdesk.data.repository.LauncherAppRepository
import com.example.backdesk.domain.model.LauncherCategorySummary
import com.example.backdesk.platform.AppLocaleController
import com.example.backdesk.platform.ImagePickOutcome
import com.example.backdesk.platform.ImagePickerBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            presetIcons = repository.listPresetIcons(),
            currentLanguageTag = localeController.getCurrentLanguageTag(),
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var cachedInstalledApps: List<InstalledApp> = emptyList()

    init {
        viewModelScope.launch {
            repository.initialize()
            refreshInstalledApps()
        }
        viewModelScope.launch {
            repository.customizationState.collect { snapshot ->
                recomputeUiState(snapshot)
            }
        }
        viewModelScope.launch {
            repository.observePackageChanges().collect {
                refreshInstalledApps()
            }
        }
    }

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
            Event.OpenSettings -> _uiState.update { it.copy(isSettingsOpen = true) }
            Event.DismissSettings -> _uiState.update { it.copy(isSettingsOpen = false) }
            Event.RefreshCatalog -> viewModelScope.launch { refreshInstalledApps() }
            is Event.SetLanguage -> applyLanguage(event.languageTag)

            is Event.LaunchApp -> handleLaunchApp(event.item)
            is Event.TogglePinned -> viewModelScope.launch { repository.togglePinned(event.packageName) }
            is Event.SetHidden -> handleSetHidden(event.packageName, event.displayLabel, event.hidden)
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
        _uiState.update { it.copy(isLoading = false) }
        recomputeUiState(repository.customizationState.value)
    }

    private fun recomputeUiState(snapshot: LauncherStateSnapshot) {
        val currentState = _uiState.value
        val activeDest = validateDestination(currentState.selectedDestination, snapshot)
        val counts = LauncherQueryEngine.computeCounts(cachedInstalledApps, snapshot)
        val filtered = LauncherQueryEngine.resolveAndFilter(
            apps = cachedInstalledApps,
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
        val updatedComponentsDialog = currentState.componentsDialogState?.let { dialog ->
            val newDefault = snapshot.overrides[dialog.packageName]?.customLaunchActivity
            dialog.copy(customDefaultActivity = newDefault)
        }

        _uiState.update {
            it.copy(
                selectedDestination = activeDest,
                visibleApps = filtered,
                categories = categorySummaries,
                navCounts = counts,
                preferences = snapshot.preferences,
                componentsDialogState = updatedComponentsDialog,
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
            return NavDestination.All
        }
        // 关闭「显示更多应用」后，高级分组不可见，禁止停留在其下的「全部安装包」视图
        if (destination == NavDestination.AllPackages && !snapshot.preferences.showAdvancedSection) {
            return NavDestination.All
        }
        return destination
    }

    private fun toggleShowAdvancedSection() {
        val nextVisible = !_uiState.value.preferences.showAdvancedSection
        if (!nextVisible && _uiState.value.selectedDestination == NavDestination.AllPackages) {
            _uiState.update { it.copy(selectedDestination = NavDestination.All) }
            recomputeUiState(repository.customizationState.value)
        }
        updatePrefs { it.copy(showAdvancedSection = nextVisible) }
    }

    private fun selectDestination(destination: NavDestination) {
        // 从设置页返回应用库：任何导航选择都应关闭设置页，避免设置页与导航高亮状态并存
        _uiState.update { it.copy(selectedDestination = destination, isSettingsOpen = false) }
        recomputeUiState(repository.customizationState.value)
    }

    private fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        recomputeUiState(repository.customizationState.value)
    }

    private fun updatePrefs(
        transform: (com.example.backdesk.core.customization.model.LauncherPreferences) -> com.example.backdesk.core.customization.model.LauncherPreferences,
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
            repository.setCustomLabel(draft.packageName, labelToSave)
            repository.setCustomIcon(draft.packageName, finalIconSource)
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
}
