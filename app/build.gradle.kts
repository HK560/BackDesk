import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.elbadaernu.vr.backdesk"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.elbadaernu.vr.backdesk"
        minSdk = 35
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 签名信息读取优先级：环境变量（CI 注入）> 本地 keystore.properties（已被 .gitignore 排除）
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties().apply {
        if (keystorePropertiesFile.isFile) {
            keystorePropertiesFile.inputStream().use { load(it) }
        }
    }
    val signingValue: (String, String) -> String? = { envKey, propertyKey ->
        System.getenv(envKey)?.takeIf { it.isNotBlank() }
            ?: keystoreProperties.getProperty(propertyKey)?.takeIf { it.isNotBlank() }
    }

    val releaseStorePath = signingValue("ANDROID_KEYSTORE_PATH", "storeFile")
    val releaseStorePassword = signingValue("ANDROID_KEYSTORE_PASSWORD", "storePassword")
    val releaseKeyAlias = signingValue("ANDROID_KEY_ALIAS", "keyAlias")
    val releaseKeyPassword = signingValue("ANDROID_KEY_PASSWORD", "keyPassword")
    val releaseKeystoreFile = releaseStorePath?.let { rootProject.file(it) }?.takeIf { it.isFile }
    val hasReleaseSigning =
        releaseKeystoreFile != null &&
            releaseStorePassword != null &&
            releaseKeyAlias != null &&
            releaseKeyPassword != null

    // 仅当环境变量与密钥文件完整就绪时启用 Release 签名，否则回退为未签名构建
    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            // 调试构建同时支持真机 arm64-v8a 与本地 PICO_6.3 模拟器 x86_64
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            ndk { abiFilters += listOf("arm64-v8a") }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

composeCompiler {
    stabilityConfigurationFile = rootProject.layout.projectDirectory.file("app/compose_compiler_config.conf")
}

dependencies {
    implementation(project(":core-launcher"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.spatial.bom))
    implementation(libs.core)
    implementation(libs.platform)
    implementation(libs.foundation)
    implementation(libs.design)
    implementation(libs.sense)
    implementation(libs.tracking)
    implementation(libs.androidx.ui.tooling)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.appcompat)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.ui.tooling.preview)

    // POC: 仅 debug 构建验证 Shizuku 提权通道，release 不引入相关依赖与权限
    debugImplementation("dev.rikka.shizuku:api:13.1.5")
    debugImplementation("dev.rikka.shizuku:aidl:13.1.5")
    debugImplementation("dev.rikka.shizuku:provider:13.1.5")
}

configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}
