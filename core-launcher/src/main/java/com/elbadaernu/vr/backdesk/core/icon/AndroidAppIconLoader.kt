package com.elbadaernu.vr.backdesk.core.icon

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.elbadaernu.vr.backdesk.core.model.IconSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * 带 24MB 内存 LruCache、请求合并与降采样的异步图标加载器。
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

    // 内存维护包级版本号，驱逐缓存后立即递增，避免每次构建 key 时调用磁盘 stat
    private val packageVersions = ConcurrentHashMap<String, Int>()
    private val inFlightLoads = ConcurrentHashMap<String, CompletableDeferred<Bitmap?>>()

    override fun getCachedIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int,
    ): Bitmap? {
        if (source is IconSource.Preset) return null
        val cacheKey = buildCacheKey(packageName, source, targetSizePx)
        val cached = cache.get(cacheKey) ?: return null
        return if (!cached.isRecycled) cached else null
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

        inFlightLoads[cacheKey]?.let { existing ->
            return existing.await()
        }

        val deferred = CompletableDeferred<Bitmap?>()
        val raced = inFlightLoads.putIfAbsent(cacheKey, deferred)
        if (raced != null) {
            return raced.await()
        }

        try {
            val loaded = withContext(Dispatchers.IO) {
                when (source) {
                    is IconSource.CustomFile -> decodeCustomFile(source.filePath, targetSizePx)
                        ?: decodeSystemIcon(packageName, targetSizePx)
                    IconSource.SystemDefault -> decodeSystemIcon(packageName, targetSizePx)
                    is IconSource.Preset -> null
                }
            }
            if (loaded != null && buildCacheKey(packageName, source, targetSizePx) == cacheKey) {
                cache.put(cacheKey, loaded)
            }
            deferred.complete(loaded)
            return loaded
        } catch (t: Throwable) {
            deferred.complete(null)
            if (t is CancellationException) throw t
            return null
        } finally {
            inFlightLoads.remove(cacheKey, deferred)
        }
    }

    override fun evict(packageName: String) {
        packageVersions.compute(packageName) { _, version -> (version ?: 0) + 1 }
        val prefix = "$packageName|"
        val snapshotKeys = cache.snapshot().keys
        snapshotKeys.forEach { key ->
            if (key.startsWith(prefix)) {
                cache.remove(key)
            }
        }
    }

    private fun decodeCustomFile(filePath: String, targetSizePx: Int): Bitmap? {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetSizePx)
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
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
        val version = packageVersions[packageName] ?: 0
        val sourceKey = when (source) {
            IconSource.SystemDefault -> "sys"
            is IconSource.CustomFile -> "file:${source.filePath}"
            is IconSource.Preset -> "preset:${source.presetId}"
        }
        return "$packageName|v$version|$sourceKey|$targetSizePx"
    }

    companion object {
        private const val CACHE_MAX_KB = 24 * 1024

        /** 计算不低于目标像素尺寸的最大 2 的幂降采样倍率，降低大图解码内存峰值。 */
        fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqSizePx: Int): Int {
            if (srcWidth <= 0 || srcHeight <= 0 || reqSizePx <= 0) return 1
            var inSampleSize = 1
            if (srcHeight > reqSizePx || srcWidth > reqSizePx) {
                val halfHeight = srcHeight / 2
                val halfWidth = srcWidth / 2
                while ((halfHeight / inSampleSize) >= reqSizePx && (halfWidth / inSampleSize) >= reqSizePx) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize
        }
    }
}
