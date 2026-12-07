package com.elbadaernu.vr.backdesk.platform

import android.app.Application
import com.elbadaernu.vr.backdesk.mainApp
import com.pico.spatial.ui.foundation.dsl.launch

/**
 * Spatial 应用入口，负责先初始化依赖容器，再启动 Planar Spatial 窗口。
 */
class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LauncherContainer.init(this)
        launch(::mainApp)
    }
}
