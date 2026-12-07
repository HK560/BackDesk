package com.elbadaernu.vr.backdesk.core.customization.repository

import android.content.Context
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * 基于私有 JSON 文件的原子持久化存储：写入临时文件并 fsync 后原子替换，损坏时备份并安全回退。
 */
class FileCustomizationStorage(
    private val targetFile: File,
) : CustomizationStorage {

    constructor(context: Context) : this(File(context.filesDir, DEFAULT_FILE_NAME))

    override suspend fun load(): LauncherStateSnapshot = withContext(Dispatchers.IO) {
        if (!targetFile.exists() || !targetFile.isFile) {
            return@withContext LauncherStateSnapshot()
        }
        return@withContext runCatching {
            val content = targetFile.readText(StandardCharsets.UTF_8)
            if (content.isBlank()) {
                LauncherStateSnapshot()
            } else {
                LauncherStateJsonCodec.decode(content)
            }
        }.getOrElse {
            backupCorruptedFile()
            LauncherStateSnapshot()
        }
    }

    override suspend fun save(snapshot: LauncherStateSnapshot) {
        withContext(Dispatchers.IO) {
            val parent = targetFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val json = LauncherStateJsonCodec.encode(snapshot)
            val tempFile = File(parent, "${targetFile.name}.tmp")
            FileOutputStream(tempFile).use { stream ->
                stream.write(json.toByteArray(StandardCharsets.UTF_8))
                stream.fd.sync()
            }
            try {
                Files.move(
                    tempFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: IOException) {
                Files.move(
                    tempFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }
        }
    }

    private fun backupCorruptedFile() {
        val corruptFile = File(targetFile.parentFile, "${targetFile.name}.corrupt")
        runCatching {
            if (corruptFile.exists()) corruptFile.delete()
            targetFile.renameTo(corruptFile)
        }
    }

    companion object {
        const val DEFAULT_FILE_NAME = "backdesk_customization_v1.json"
    }
}
