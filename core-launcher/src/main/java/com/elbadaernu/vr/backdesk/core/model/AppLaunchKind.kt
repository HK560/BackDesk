package com.elbadaernu.vr.backdesk.core.model

/**
 * 识别应用的入口等级，兼容 VR 头显中默认桌面不显示但可运行的包。
 */
enum class AppLaunchKind {
    /** 声明了 ACTION_MAIN + CATEGORY_LAUNCHER 的标准桌面应用 */
    STANDARD,

    /** 声明了 Leanback / VR 专属入口（例如 CATEGORY_LEANBACK_LAUNCHER 或 VR Category） */
    LEANBACK_OR_VR,

    /** 声明了 ACTION_MAIN 但未加入桌面 Launcher 分类的侧载或系统面板应用 */
    MAIN_NO_LAUNCHER,

    /** 无 ACTION_MAIN，但存在至少一个可导出且启用、无高危权限锁定的 Activity */
    EXPORTED_ACTIVITY_ONLY,

    /** 无任何可导出 Activity（如纯后台服务包或资源包） */
    NONE,
}
