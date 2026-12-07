package com.elbadaernu.vr.backdesk.core.icon

import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition

/**
 * 内置预设矢量图标注册表，供本地图片缺失或用户偏好极简统一图标时使用。
 */
object PresetIconRegistry {

    private val presets: List<PresetIconDefinition> = listOf(
        PresetIconDefinition("preset_terminal", "preset_label_terminal", "terminal", 0xFF2E6F95L),
        PresetIconDefinition("preset_gamepad", "preset_label_gamepad", "gamepad", 0xFF6B4EE6L),
        PresetIconDefinition("preset_globe", "preset_label_globe", "globe", 0xFF1D7FE2L),
        PresetIconDefinition("preset_folder", "preset_label_folder", "folder", 0xFF3E8E7EL),
        PresetIconDefinition("preset_media", "preset_label_media", "media", 0xFFD95B43L),
        PresetIconDefinition("preset_settings", "preset_label_settings", "settings", 0xFF5A6778L),
        PresetIconDefinition("preset_tool", "preset_label_tool", "tool", 0xFF8C6239L),
        PresetIconDefinition("preset_book", "preset_label_book", "book", 0xFF2B8A6EL),
        PresetIconDefinition("preset_star", "preset_label_star", "star", 0xFFD49A2AL),
        PresetIconDefinition("preset_shield", "preset_label_shield", "shield", 0xFF3969A8L),
        PresetIconDefinition("preset_camera", "preset_label_camera", "camera", 0xFF8C4978L),
        PresetIconDefinition("preset_music", "preset_label_music", "music", 0xFF4778B8L),
    )

    private val byId: Map<String, PresetIconDefinition> = presets.associateBy { it.id }

    fun all(): List<PresetIconDefinition> = presets

    fun findById(id: String): PresetIconDefinition? = byId[id]
}
