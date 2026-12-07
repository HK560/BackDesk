package com.elbadaernu.vr.backdesk.platform

import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * Spatial 主窗口宿主 Activity，托管 OpenDocument 本地图片选择器并与桥接解耦。
 */
class LaunchActivity : SpatialLaunchActivity() {

    private val openDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            LauncherContainer.imagePickerBridge.deliverResult(uri?.toString())
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LauncherContainer.imagePickerBridge.attach {
            try {
                openDocumentLauncher.launch(arrayOf("image/*"))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }

    override fun onDestroy() {
        LauncherContainer.imagePickerBridge.detach()
        super.onDestroy()
    }
}
