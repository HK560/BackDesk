package com.elbadaernu.vr.backdesk.core.icon

import com.elbadaernu.vr.backdesk.core.model.PresetIconDefinition
import java.io.InputStream

/**
 * 管理用户导入到应用私有目录的自定义图标文件与预设图标清单。
 */
interface CustomIconStore {
    /**
     * 校验、居中裁切缩放并将输入图片流保存为标准 PNG，成功返回私有文件绝对路径。
     */
    suspend fun importIcon(packageName: String, inputStream: InputStream): Result<String>

    /** 删除指定包名关联的私有自定义图标文件 */
    suspend fun deleteCustomIcon(packageName: String)

    /** 列出所有内置预设符号图标 */
    fun listPresetIcons(): List<PresetIconDefinition>
}
