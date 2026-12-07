package com.elbadaernu.vr.backdesk.core.customization

import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationError
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationException
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.repository.CustomizationStorage
import com.elbadaernu.vr.backdesk.core.customization.repository.DefaultCustomizationRepository
import com.elbadaernu.vr.backdesk.core.model.IconSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryCustomizationStorage(
    var stored: LauncherStateSnapshot = LauncherStateSnapshot(),
) : CustomizationStorage {
    var saveCallCount: Int = 0
        private set

    override suspend fun load(): LauncherStateSnapshot = stored
    override suspend fun save(snapshot: LauncherStateSnapshot) {
        saveCallCount++
        stored = snapshot
    }
}

class DefaultCustomizationRepositoryTest {

    @Test
    fun `category crud validates blank and duplicate names and cascades deletion`() = runTest {
        var seq = 0
        val storage = InMemoryCustomizationStorage()
        val repo = DefaultCustomizationRepository(
            storage = storage,
            clockMs = { 1000L },
            idGenerator = { "cat-${++seq}" },
        )
        repo.initialize()

        // 空白校验
        val emptyResult = repo.createCategory("   ")
        assertEquals(
            CategoryMutationError.EMPTY_NAME,
            (emptyResult.exceptionOrNull() as CategoryMutationException).error,
        )

        val games = repo.createCategory("Games").getOrThrow()
        repo.createCategory("Utilities").getOrThrow()

        // 忽略大小写重名校验
        val dupResult = repo.createCategory("  games ")
        assertEquals(
            CategoryMutationError.DUPLICATE_NAME,
            (dupResult.exceptionOrNull() as CategoryMutationException).error,
        )

        // 重命名冲突与成功
        val renameDup = repo.renameCategory(games.id, "UTILITIES")
        assertEquals(
            CategoryMutationError.DUPLICATE_NAME,
            (renameDup.exceptionOrNull() as CategoryMutationException).error,
        )
        val renamed = repo.renameCategory(games.id, "VR Games").getOrThrow()
        assertEquals("VR Games", renamed.name)

        // 绑定多分类后删除分类应级联清理
        repo.setAppCategories("com.example.app", setOf(games.id, "cat-2"))
        assertEquals(setOf(games.id, "cat-2"), repo.state.value.overrides["com.example.app"]?.categoryIds)

        repo.deleteCategory(games.id).getOrThrow()
        assertEquals(setOf("cat-2"), repo.state.value.overrides["com.example.app"]?.categoryIds)
    }

    @Test
    fun `custom label icon launchActivity and reset work as expected`() = runTest {
        val storage = InMemoryCustomizationStorage()
        val repo = DefaultCustomizationRepository(storage = storage)
        repo.initialize()

        val pkg = "com.example.tool"
        repo.togglePinned(pkg)
        repo.setCustomLabel(pkg, "My Tool")
        repo.setCustomIcon(pkg, IconSource.Preset("preset_tool"))
        repo.setCustomLaunchActivity(pkg, "com.example.tool.HiddenActivity")
        repo.recordLaunch(pkg, 2500L)

        val updated = repo.state.value.overrides[pkg]!!
        assertTrue(updated.isPinned)
        assertEquals("My Tool", updated.customLabel)
        assertEquals(IconSource.Preset("preset_tool"), updated.iconSource)
        assertEquals("com.example.tool.HiddenActivity", updated.customLaunchActivity)
        assertEquals(2500L, updated.lastLaunchedAt)
        assertEquals(1, updated.launchCount)

        // 重置外观与启动入口但保留置顶和最近使用统计
        repo.resetAppCustomization(pkg)
        val afterReset = repo.state.value.overrides[pkg]!!
        assertNull(afterReset.customLabel)
        assertNull(afterReset.iconSource)
        assertNull(afterReset.customLaunchActivity)
        assertTrue(afterReset.isPinned)
        assertEquals(1, afterReset.launchCount)
    }

    @Test
    fun `updateAppCustomization persists label and icon in a single save`() = runTest {
        val storage = InMemoryCustomizationStorage()
        val repo = DefaultCustomizationRepository(storage = storage)
        repo.initialize()
        val savesBefore = storage.saveCallCount

        repo.updateAppCustomization(
            packageName = "com.example.singlewrite",
            customLabel = "  Quick Tool  ",
            iconSource = IconSource.Preset("preset_star"),
        )

        assertEquals(savesBefore + 1, storage.saveCallCount)
        val saved = repo.state.value.overrides["com.example.singlewrite"]!!
        assertEquals("Quick Tool", saved.customLabel)
        assertEquals(IconSource.Preset("preset_star"), saved.iconSource)
    }
}
