package com.elbadaernu.vr.backdesk.core.icon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.elbadaernu.vr.backdesk.core.model.IconImportError
import com.elbadaernu.vr.backdesk.core.model.IconImportException
import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.math.min

/**
 * 将用户导入的自定义应用图标标准化裁切为最大 256x256 PNG 并原子写入私有目录。
 */
class FileCustomIconStore(
    private val iconsDir: File,
    private val imageTranscoder: (ByteArray) -> ByteArray? = ::transcodeToSquarePng,
) : CustomIconStore {

    constructor(context: Context) : this(File(context.filesDir, "custom_icons"))

    override suspend fun importIcon(
        packageName: String,
        inputStream: InputStream,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = readBoundedBytes(inputStream, MAX_INPUT_BYTES)
            val pngBytes = imageTranscoder(rawBytes)
                ?: throw IconImportException(IconImportError.INVALID_IMAGE)

            if (!iconsDir.exists() && !iconsDir.mkdirs()) {
                throw IconImportException(IconImportError.IO_ERROR)
            }

            val safeName = sanitizePackageFileName(packageName)
            val targetFile = File(iconsDir, "$safeName.png")
            val tempFile = File(iconsDir, "$safeName.png.tmp")

            try {
                tempFile.writeBytes(pngBytes)
                Files.move(
                    tempFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: IOException) {
                // 部分文件系统不支持 ATOMIC_MOVE 时退化为普通覆盖
                runCatching {
                    Files.move(
                        tempFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                }.getOrElse {
                    tempFile.delete()
                    throw IconImportException(IconImportError.IO_ERROR)
                }
            }

            targetFile.absolutePath
        }
    }

    override suspend fun deleteCustomIcon(packageName: String) {
        withContext(Dispatchers.IO) {
            val safeName = sanitizePackageFileName(packageName)
            val targetFile = File(iconsDir, "$safeName.png")
            if (targetFile.exists()) {
                targetFile.delete()
            }
        }
    }

    override fun listPresetIcons(): List<PresetIconDefinition> = PresetIconRegistry.all()

    companion object {
        const val MAX_INPUT_BYTES = 5 * 1024 * 1024
        const val TARGET_MAX_DIMENSION_PX = 256

        /**
         * 清洗包名作为安全文件名，彻底消除路径穿越风险。
         */
        fun sanitizePackageFileName(packageName: String): String {
            val cleaned = packageName
                .replace("..", "_")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .trim('_')
            return cleaned.ifEmpty { "unknown_pkg" }
        }

        private fun readBoundedBytes(inputStream: InputStream, maxBytes: Int): ByteArray {
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            val output = ByteArrayOutputStream()
            var total = 0
            try {
                while (true) {
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw IconImportException(IconImportError.FILE_TOO_LARGE)
                    }
                    output.write(buffer, 0, read)
                }
            } catch (e: IconImportException) {
                throw e
            } catch (_: IOException) {
                throw IconImportException(IconImportError.IO_ERROR)
            }
            val result = output.toByteArray()
            if (result.isEmpty()) {
                throw IconImportException(IconImportError.INVALID_IMAGE)
            }
            return result
        }

        private fun transcodeToSquarePng(rawBytes: ByteArray): ByteArray? {
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            return try {
                val side = min(decoded.width, decoded.height)
                if (side <= 0) return null
                val x = (decoded.width - side) / 2
                val y = (decoded.height - side) / 2
                val cropped = if (decoded.width == decoded.height) {
                    decoded
                } else {
                    Bitmap.createBitmap(decoded, x, y, side, side)
                }
                val finalSize = min(side, TARGET_MAX_DIMENSION_PX)
                val scaled = if (cropped.width == finalSize) {
                    cropped
                } else {
                    Bitmap.createScaledBitmap(cropped, finalSize, finalSize, true)
                }
                val out = ByteArrayOutputStream()
                val ok = scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                if (scaled !== cropped && scaled !== decoded) scaled.recycle()
                if (cropped !== decoded) cropped.recycle()
                if (ok) out.toByteArray() else null
            } finally {
                decoded.recycle()
            }
        }
    }
}
