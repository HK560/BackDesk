package com.elbadaernu.vr.backdesk.core.icon

import android.graphics.Bitmap
import com.elbadaernu.vr.backdesk.core.model.IconSource

/**
 * 异步加载并缓存应用图标位图。
 */
interface AppIconLoader {
    /**
     * 同步查询内存缓存中的图标位图；未命中或 Preset 类型返回 null。
     */
    fun getCachedIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int = 192,
    ): Bitmap? = null

    /**
     * 加载应用图标位图。对于 IconSource.Preset 返回 null，交由 UI 层直接绘制矢量符号。
     */
    suspend fun loadIconBitmap(
        packageName: String,
        source: IconSource,
        targetSizePx: Int = 192,
    ): Bitmap?

    /** 当应用图标被替换、恢复默认或包更新时，驱逐该包对应缓存 */
    fun evict(packageName: String)
}
