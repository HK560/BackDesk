package com.elbadaernu.vr.backdesk.core.customization.repository

import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.AppOverride
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationError
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationException
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.model.IconSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * 线程安全的个性化仓储默认实现，通过 Mutex 串行化状态变更与持久化写入。
 */
class DefaultCustomizationRepository(
    private val storage: CustomizationStorage,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) : CustomizationRepository {

    private val mutex = Mutex()
    private val _state = MutableStateFlow(LauncherStateSnapshot())
    override val state: StateFlow<LauncherStateSnapshot> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    override suspend fun initialize() {
        if (initialized) return
        mutex.withLock {
            if (initialized) return
            _state.value = storage.load()
            initialized = true
        }
    }

    override suspend fun createCategory(name: String): Result<AppCategory> = mutex.withLock {
        val normalized = name.trim()
        if (normalized.isEmpty()) {
            return Result.failure(CategoryMutationException(CategoryMutationError.EMPTY_NAME))
        }
        val current = _state.value
        if (current.categories.any { it.name.equals(normalized, ignoreCase = true) }) {
            return Result.failure(CategoryMutationException(CategoryMutationError.DUPLICATE_NAME))
        }

        val nextOrder = (current.categories.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val created = AppCategory(
            id = idGenerator(),
            name = normalized,
            sortOrder = nextOrder,
            createdAt = clockMs(),
        )
        val updated = current.copy(categories = current.categories + created)
        persistAndEmit(updated)
        Result.success(created)
    }

    override suspend fun renameCategory(
        categoryId: String,
        newName: String,
    ): Result<AppCategory> = mutex.withLock {
        val normalized = newName.trim()
        if (normalized.isEmpty()) {
            return Result.failure(CategoryMutationException(CategoryMutationError.EMPTY_NAME))
        }
        val current = _state.value
        val existing = current.categories.firstOrNull { it.id == categoryId }
            ?: return Result.failure(CategoryMutationException(CategoryMutationError.NOT_FOUND))

        val duplicate = current.categories.any {
            it.id != categoryId && it.name.equals(normalized, ignoreCase = true)
        }
        if (duplicate) {
            return Result.failure(CategoryMutationException(CategoryMutationError.DUPLICATE_NAME))
        }

        val renamed = existing.copy(name = normalized)
        val updatedCategories = current.categories.map { if (it.id == categoryId) renamed else it }
        persistAndEmit(current.copy(categories = updatedCategories))
        Result.success(renamed)
    }

    override suspend fun deleteCategory(categoryId: String): Result<Unit> = mutex.withLock {
        val current = _state.value
        if (current.categories.none { it.id == categoryId }) {
            return Result.failure(CategoryMutationException(CategoryMutationError.NOT_FOUND))
        }

        val updatedCategories = current.categories.filterNot { it.id == categoryId }
        // 级联清理所有应用下对该分类的引用
        val updatedOverrides = LinkedHashMap<String, AppOverride>()
        current.overrides.forEach { (pkg, override) ->
            val cleaned = if (categoryId in override.categoryIds) {
                override.copy(categoryIds = override.categoryIds - categoryId)
            } else {
                override
            }
            if (!cleaned.isEmptyDefault()) {
                updatedOverrides[pkg] = cleaned
            }
        }
        persistAndEmit(current.copy(categories = updatedCategories, overrides = updatedOverrides))
        Result.success(Unit)
    }

    override suspend fun setAppCategories(packageName: String, categoryIds: Set<String>) {
        mutateOverride(packageName) { current, validIds ->
            current.copy(categoryIds = categoryIds.filter { it in validIds }.toSet())
        }
    }

    override suspend fun togglePinned(packageName: String) {
        mutateOverride(packageName) { current, _ ->
            current.copy(isPinned = !current.isPinned)
        }
    }

    override suspend fun setHidden(packageName: String, hidden: Boolean) {
        mutateOverride(packageName) { current, _ ->
            current.copy(isHidden = hidden)
        }
    }

    override suspend fun setCustomLabel(packageName: String, customLabel: String?) {
        val normalized = customLabel?.trim()?.takeIf { it.isNotEmpty() }
        mutateOverride(packageName) { current, _ ->
            current.copy(customLabel = normalized)
        }
    }

    override suspend fun setCustomIcon(packageName: String, iconSource: IconSource?) {
        val normalized = if (iconSource == IconSource.SystemDefault) null else iconSource
        mutateOverride(packageName) { current, _ ->
            current.copy(iconSource = normalized)
        }
    }

    override suspend fun updateAppCustomization(
        packageName: String,
        customLabel: String?,
        iconSource: IconSource?,
    ) {
        val normalizedLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedIcon = if (iconSource == IconSource.SystemDefault) null else iconSource
        mutateOverride(packageName) { current, _ ->
            current.copy(
                customLabel = normalizedLabel,
                iconSource = normalizedIcon,
            )
        }
    }

    override suspend fun setCustomLaunchActivity(
        packageName: String,
        activityClassName: String?,
    ) {
        val normalized = activityClassName?.trim()?.takeIf { it.isNotEmpty() }
        mutateOverride(packageName) { current, _ ->
            current.copy(customLaunchActivity = normalized)
        }
    }

    override suspend fun resetAppCustomization(packageName: String) {
        mutateOverride(packageName) { current, _ ->
            current.copy(
                customLabel = null,
                iconSource = null,
                customLaunchActivity = null,
            )
        }
    }

    override suspend fun recordLaunch(packageName: String, timestampMs: Long) {
        mutateOverride(packageName) { current, _ ->
            current.copy(
                lastLaunchedAt = maxOf(current.lastLaunchedAt, timestampMs),
                launchCount = current.launchCount + 1,
            )
        }
    }

    override suspend fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences) {
        mutex.withLock {
            val current = _state.value
            val updatedPrefs = transform(current.preferences)
            if (updatedPrefs != current.preferences) {
                persistAndEmit(current.copy(preferences = updatedPrefs))
            }
        }
    }

    private suspend fun mutateOverride(
        packageName: String,
        transform: (current: AppOverride, validCategoryIds: Set<String>) -> AppOverride,
    ) {
        if (packageName.isBlank()) return
        mutex.withLock {
            val current = _state.value
            val validIds = current.categories.map { it.id }.toSet()
            val existing = current.overrides[packageName] ?: AppOverride(packageName = packageName)
            val updated = transform(existing, validIds)
            val nextOverrides = LinkedHashMap(current.overrides)
            if (updated.isEmptyDefault()) {
                nextOverrides.remove(packageName)
            } else {
                nextOverrides[packageName] = updated
            }
            persistAndEmit(current.copy(overrides = nextOverrides))
        }
    }

    private suspend fun persistAndEmit(next: LauncherStateSnapshot) {
        storage.save(next)
        _state.value = next
    }
}
