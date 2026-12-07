package com.elbadaernu.vr.backdesk.core.model

/**
 * 某个应用包内的全部 Activity 与 Service 组件列表。
 */
data class PackageComponents(
    val packageName: String,
    val activities: List<ComponentEntry>,
    val services: List<ComponentEntry>,
)
