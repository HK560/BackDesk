package com.example.backdesk.core.icon

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.example.backdesk.core.model.IconSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 带 24MB 内存 LruCache 的异步图标加载器。
 */
class AndroidAppIconLoader(
    private val context: Context,
    private val packageManager: PackageManager = context.packageManager,
) : AppIconLoader {

    // 以 KB 为单位管理 LruCache 容量，上限 24 MB
    private val cache = object : LruCache<String, Bitmap>(CACHE_MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            maxOf(1, value.allocationByteCount / 1024)
    }

    override suspend fun loadIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? {
        if (source is IconSource.Preset) return null

        val cacheKey = buildCacheKey(packageName, source, targetSizePx)
        cache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return withContext(Dispatchers.IO) {
            val loaded = when (source) {
                is IconSource.CustomFile -> decodeCustomFile(source.filePath, targetSizePx)
                    ?: decodeSystemIcon(packageName, targetSizePx)
                IconSource.SystemDefault -> decodeSystemIcon(packageName, targetSizePx)
                is IconSource.Preset -> null
            }
            if (loaded != null) {
                cache.put(cacheKey, loaded)
            }
            loaded
        }
    }

    override fun evict(packageName: String) {
        val prefix = "$packageName|"
        val snapshotKeys = cache.snapshot().keys
        snapshotKeys.filter { it.startsWith(prefix) }.forEach { key ->
            cache.remove(key)
        }
    }

    private fun decodeCustomFile(filePath: String, targetSizePx: Int): Bitmap? {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return null
        val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        if (decoded.width <= targetSizePx && decoded.height <= targetSizePx) {
            return decoded
        }
        val scaled = Bitmap.createScaledBitmap(decoded, targetSizePx, targetSizePx, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun decodeSystemIcon(packageName: String, targetSizePx: Int): Bitmap? {
        val drawable = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return null
        return drawableToBitmap(drawable, targetSizePx)
    }

    private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= targetSizePx && src.height <= targetSizePx) {
                return src
            }
            return Bitmap.createScaledBitmap(src, targetSizePx, targetSizePx, true)
        }
        val size = targetSizePx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun buildCacheKey(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): String {
        val sourceKey = when (source) {
            IconSource.SystemDefault -> "sys"
            is IconSource.CustomFile -> {
                val file = File(source.filePath)
                "file:${source.filePath}:${file.lastModified()}"
            }
            is IconSource.Preset -> "preset:${source.presetId}"
        }
        return "$packageName|$sourceKey|$targetSizePx"
    }

    private companion object {
        const val CACHE_MAX_KB = 24 * 1024
    }
}
