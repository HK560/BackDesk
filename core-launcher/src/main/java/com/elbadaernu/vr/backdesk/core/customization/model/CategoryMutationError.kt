package com.elbadaernu.vr.backdesk.core.customization.model

/**
 * 分类增删改操作的强类型错误码，由 UI 层映射多语言提示。
 */
enum class CategoryMutationError {
    EMPTY_NAME,
    DUPLICATE_NAME,
    NOT_FOUND,
}

class CategoryMutationException(val error: CategoryMutationError) : Exception(error.name)
