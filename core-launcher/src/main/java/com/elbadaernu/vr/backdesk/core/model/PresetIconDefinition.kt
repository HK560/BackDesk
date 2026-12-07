package com.elbadaernu.vr.backdesk.core.model

/**
 * 内置预设矢量图标元数据定义，labelKey 用于在 UI 层映射到多语言字符串资源。
 */
data class PresetIconDefinition(
    val id: String,
    val labelKey: String,
    val symbolKey: String,
    val accentHex: Long,
)
