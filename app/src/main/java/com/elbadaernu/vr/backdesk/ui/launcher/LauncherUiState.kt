package com.elbadaernu.vr.backdesk.ui.launcher

import com.elbadaernu.vr.backdesk.core.customization.model.AllPackagesFilter
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.AppSortOrder
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationError
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.LibraryNavItem
import com.elbadaernu.vr.backdesk.core.customization.model.NavCounts
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.customization.model.ThemeMode
import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.core.model.LaunchResult
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import com.elbadaernu.vr.backdesk.core.model.ServiceStartResult
import com.elbadaernu.vr.backdesk.domain.model.LauncherCategorySummary

/**
 * 强类型界面反馈事件，UI 层负责按当前语言映射到 strings.xml 资源。
 */
sealed interface UiNotice {
    data class AppHidden(val packageName: String, val displayLabel: String) : UiNotice
    data class AppsHidden(val count: Int) : UiNotice
    data class LaunchFailed(val displayLabel: String, val result: LaunchResult) : UiNotice
    data class ServiceFeedback(val serviceName: String, val result: ServiceStartResult) : UiNotice
    data class IconImportFailed(val error: IconImportError) : UiNotice
    data object ImagePickerUnavailable : UiNotice
    data class DefaultActivityUpdated(val activitySimpleName: String?) : UiNotice
}

data class CustomizeAppDraft(
    val packageName: String,
    val defaultLabel: String,
    val customNameInput: String,
    val selectedIconSource: IconSource,
    val pendingImageUriString: String? = null,
    val isSaving: Boolean = false,
)

data class AssignCategoriesDraft(
    val packageName: String,
    val displayLabel: String,
    val selectedCategoryIds: Set<String>,
    val quickCategoryInput: String = "",
    val quickCategoryError: CategoryMutationError? = null,
)

data class CategoryEditorDraft(
    val editingCategoryId: String?,
    val nameInput: String,
    val error: CategoryMutationError? = null,
)

enum class ComponentsTab {
    ACTIVITIES,
    SERVICES,
}

data class AppComponentsDialogState(
    val packageName: String,
    val displayLabel: String,
    val customDefaultActivity: String?,
    val isLoading: Boolean = true,
    val components: PackageComponents? = null,
    val activeTab: ComponentsTab = ComponentsTab.ACTIVITIES,
    val searchQuery: String = "",
)

/**
 * 启动器主界面的完整不可变状态快照。
 */
data class LauncherUiState(
    val isLoading: Boolean = true,
    val selectedDestination: NavDestination = NavDestination.All,
    val searchQuery: String = "",
    val visibleApps: List<ResolvedAppItem> = emptyList(),
    val categories: List<LauncherCategorySummary> = emptyList(),
    val navCounts: NavCounts = NavCounts(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val presetIcons: List<PresetIconDefinition> = emptyList(),
    val currentLanguageTag: String? = null,
    val customizeAppDraft: CustomizeAppDraft? = null,
    val assignCategoriesDraft: AssignCategoriesDraft? = null,
    val categoryEditorDraft: CategoryEditorDraft? = null,
    val deleteCategoryConfirm: AppCategory? = null,
    val componentsDialogState: AppComponentsDialogState? = null,
    val isSettingsOpen: Boolean = false,
    val pendingNotice: UiNotice? = null,
)

/**
 * 全部用户交互动作意图定义。
 */
sealed interface Event {
    data class SelectDestination(val destination: NavDestination) : Event
    data class UpdateSearchQuery(val query: String) : Event
    data class SetLayoutMode(val mode: LayoutMode) : Event
    data class SetSortOrder(val order: AppSortOrder) : Event
    data object ToggleShowSystemInAll : Event
    data class SetAllPackagesFilter(val filter: AllPackagesFilter) : Event
    data object ToggleIncludeHiddenInAllPackages : Event
    data object ToggleShowPackageNames : Event
    data class SetThemeMode(val mode: ThemeMode) : Event
    data object ToggleShowAdvancedSection : Event
    data class ToggleLibraryNavItem(val item: LibraryNavItem) : Event
    data object OpenSettings : Event
    data object DismissSettings : Event
    data object RefreshCatalog : Event
    data class SetLanguage(val languageTag: String?) : Event

    data class LaunchApp(val item: ResolvedAppItem) : Event
    data class TogglePinned(val packageName: String) : Event
    data class SetHidden(val packageName: String, val displayLabel: String, val hidden: Boolean) : Event
    data class HideApps(val packageNames: Set<String>) : Event
    data class MoveAppsToCategory(val packageNames: Set<String>, val categoryId: String) : Event
    data class UndoHide(val packageName: String) : Event
    data class OpenAppInfo(val packageName: String) : Event
    data class RequestUninstall(val packageName: String) : Event
    data object ConsumeNotice : Event

    data object OpenCreateCategory : Event
    data class OpenRenameCategory(val category: AppCategory) : Event
    data class UpdateCategoryNameInput(val input: String) : Event
    data object SubmitCategoryEditor : Event
    data object DismissCategoryEditor : Event
    data class RequestDeleteCategory(val category: AppCategory) : Event
    data object ConfirmDeleteCategory : Event
    data object DismissDeleteCategory : Event

    data class OpenAssignCategories(val item: ResolvedAppItem) : Event
    data class ToggleCategoryAssignment(val categoryId: String) : Event
    data class UpdateQuickCategoryInput(val input: String) : Event
    data object QuickAddAndSelectCategory : Event
    data object SaveCategoryAssignments : Event
    data object DismissAssignCategories : Event

    data class OpenCustomizeApp(val item: ResolvedAppItem) : Event
    data class UpdateCustomNameInput(val input: String) : Event
    data object ResetCustomNameDraft : Event
    data object PickCustomImage : Event
    data class SelectPresetIconDraft(val presetId: String) : Event
    data object ResetIconDraft : Event
    data object ResetAllCustomizeDraft : Event
    data object SaveCustomizeApp : Event
    data object DismissCustomizeApp : Event

    data class OpenComponentsSheet(val item: ResolvedAppItem) : Event
    data class SelectComponentsTab(val tab: ComponentsTab) : Event
    data class UpdateComponentSearch(val query: String) : Event
    data class LaunchComponentActivity(val packageName: String, val activityClassName: String) : Event
    data class SetDefaultLaunchActivity(val packageName: String, val activityClassName: String?) : Event
    data class StartComponentService(
        val packageName: String,
        val serviceClassName: String,
        val serviceSimpleName: String,
    ) : Event
    data object DismissComponentsSheet : Event
}
