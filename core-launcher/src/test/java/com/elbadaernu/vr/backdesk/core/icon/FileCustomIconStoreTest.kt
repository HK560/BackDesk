package com.elbadaernu.vr.backdesk.core.icon

import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconImportException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File

class FileCustomIconStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `sanitizePackageFileName neutralizes path traversal`() {
        val sanitized = FileCustomIconStore.sanitizePackageFileName("../../etc/passwd")
        assertFalse(sanitized.contains(".."))
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains("\\"))
    }

    @Test
    fun `importIcon saves valid transcoded png and deletes cleanly`() = runTest {
        val iconsDir = tempFolder.newFolder("custom_icons")
        val fakePng = byteArrayOf(1, 2, 3, 4)
        val store = FileCustomIconStore(iconsDir) { input ->
            if (input.contentEquals(byteArrayOf(9, 9, 9))) fakePng else null
        }

        val result = store.importIcon("com.example.vr", ByteArrayInputStream(byteArrayOf(9, 9, 9)))
        assertTrue(result.isSuccess)
        val savedFile = File(result.getOrThrow())
        assertTrue(savedFile.exists())
        assertEquals(iconsDir.canonicalPath, savedFile.parentFile?.canonicalPath)
        assertTrue(savedFile.readBytes().contentEquals(fakePng))

        store.deleteCustomIcon("com.example.vr")
        assertFalse(savedFile.exists())
    }

    @Test
    fun `importIcon rejects oversized streams`() = runTest {
        val iconsDir = tempFolder.newFolder("custom_icons")
        val store = FileCustomIconStore(iconsDir) { it }
        val oversized = ByteArray(FileCustomIconStore.MAX_INPUT_BYTES + 1)

        val result = store.importIcon("com.example.big", ByteArrayInputStream(oversized))
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as IconImportException).error
        assertEquals(IconImportError.FILE_TOO_LARGE, error)
    }

    @Test
    fun `importIcon rejects invalid image bytes`() = runTest {
        val iconsDir = tempFolder.newFolder("custom_icons")
        val store = FileCustomIconStore(iconsDir) { null }

        val result = store.importIcon("com.example.bad", ByteArrayInputStream(byteArrayOf(42, 43)))
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as IconImportException).error
        assertEquals(IconImportError.INVALID_IMAGE, error)
    }

    @Test
    fun `listPresetIcons returns twelve unique presets`() {
        val iconsDir = tempFolder.newFolder("custom_icons")
        val store = FileCustomIconStore(iconsDir) { null }
        val presets = store.listPresetIcons()
        assertEquals(12, presets.size)
        assertEquals(12, presets.map { it.id }.toSet().size)
    }
}
