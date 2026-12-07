package com.elbadaernu.vr.backdesk.core.model

/**
 * 导入自定义图标时的强类型错误码，由上层按当前语言映射文案。
 */
enum class IconImportError {
    FILE_TOO_LARGE,
    INVALID_IMAGE,
    IO_ERROR,
}

class IconImportException(val error: IconImportError) : Exception(error.name)
