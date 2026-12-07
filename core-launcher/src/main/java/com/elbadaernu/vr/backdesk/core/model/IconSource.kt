package com.elbadaernu.vr.backdesk.core.model

/**
 * 应用图标来源：系统默认、用户导入的私有本地图片或内置预设矢量符号。
 */
sealed interface IconSource {
    data object SystemDefault : IconSource
    data class CustomFile(val filePath: String) : IconSource
    data class Preset(val presetId: String) : IconSource
}
