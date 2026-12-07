package com.example.backdesk.platform

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.backdesk.core.catalog.AndroidAppCatalogDataSource
import com.example.backdesk.core.customization.repository.DefaultCustomizationRepository
import com.example.backdesk.core.customization.repository.FileCustomizationStorage
import com.example.backdesk.core.icon.AndroidAppIconLoader
import com.example.backdesk.core.icon.FileCustomIconStore
import com.example.backdesk.core.launcher.AndroidAppLauncherController
import com.example.backdesk.data.repository.DefaultLauncherAppRepository
import com.example.backdesk.data.repository.LauncherAppRepository
import com.example.backdesk.ui.launcher.LauncherViewModel

/**
 * 应用级依赖装配容器（非 Composable），负责提供 ViewModelFactory 与平台能力单例。
 */
object LauncherContainer {

    val imagePickerBridge = ActivityImagePickerBridge()

    @Volatile
    private var appRepository: LauncherAppRepository? = null

    @Volatile
    private var appLocaleController: AppLocaleController? = null

    fun init(context: Context) {
        if (appRepository != null) return
        synchronized(this) {
            if (appRepository != null) return
            val appContext = context.applicationContext
            val catalog = AndroidAppCatalogDataSource(appContext)
            val customization = DefaultCustomizationRepository(FileCustomizationStorage(appContext))
            val controller = AndroidAppLauncherController(appContext)
            val iconStore = FileCustomIconStore(appContext)
            val iconLoader = AndroidAppIconLoader(appContext)

            appRepository = DefaultLauncherAppRepository(
                catalogDataSource = catalog,
                customizationRepository = customization,
                launcherController = controller,
                customIconStore = iconStore,
                iconLoader = iconLoader,
                contentResolver = appContext.contentResolver,
            )
            appLocaleController = AndroidAppLocaleController(appContext)
        }
    }

    val repository: LauncherAppRepository
        get() = checkNotNull(appRepository) { "LauncherContainer.init(context) must be called first." }

    val localeController: AppLocaleController
        get() = checkNotNull(appLocaleController) { "LauncherContainer.init(context) must be called first." }

    val viewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
                "Unsupported ViewModel class: ${modelClass.name}"
            }
            return LauncherViewModel(
                repository = repository,
                imagePickerBridge = imagePickerBridge,
                localeController = localeController,
            ) as T
        }
    }
}
