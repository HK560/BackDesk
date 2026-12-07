package com.elbadaernu.vr.backdesk.core.catalog

import com.elbadaernu.vr.backdesk.core.model.InstalledApp
import com.elbadaernu.vr.backdesk.core.model.PackageComponents
import kotlinx.coroutines.flow.Flow

/**
 * 已安装应用目录及深层组件的数据源契约，完全独立于具体平台 UI。
 */
interface AppCatalogDataSource {
    /** 扫描并返回设备上全部已安装应用与系统包快照 */
    suspend fun loadInstalledApps(): List<InstalledApp>

    /** 按需加载指定包内的全部 Activity 与 Service 组件列表 */
    suspend fun loadPackageComponents(packageName: String): PackageComponents

    /** 监听包安装、卸载、更新与组件状态变更事件 */
    fun observePackageChanges(): Flow<Unit>
}
