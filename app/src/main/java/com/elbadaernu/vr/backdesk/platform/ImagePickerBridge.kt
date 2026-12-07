package com.elbadaernu.vr.backdesk.platform

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 图片选择器结果封装，使用 String URI 以保持 ViewModel 层的纯 JVM 可测性。
 */
sealed interface ImagePickOutcome {
    data class Selected(val uriString: String) : ImagePickOutcome
    data object Cancelled : ImagePickOutcome
    data object PickerUnavailable : ImagePickOutcome
}

/**
 * 解耦 Activity Result API 与 Compose/ViewModel 的挂起式图片选择桥接。
 */
interface ImagePickerBridge {
    suspend fun pickImage(): ImagePickOutcome
}

class ActivityImagePickerBridge : ImagePickerBridge {

    private val mutex = Mutex()
    @Volatile
    private var launcher: (() -> Boolean)? = null
    @Volatile
    private var pending: CompletableDeferred<ImagePickOutcome>? = null

    fun attach(launchAction: () -> Boolean) {
        launcher = launchAction
    }

    fun detach() {
        launcher = null
        pending?.complete(ImagePickOutcome.Cancelled)
        pending = null
    }

    fun deliverResult(uriString: String?) {
        val deferred = pending ?: return
        pending = null
        if (!uriString.isNullOrBlank()) {
            deferred.complete(ImagePickOutcome.Selected(uriString))
        } else {
            deferred.complete(ImagePickOutcome.Cancelled)
        }
    }

    fun deliverUnavailable() {
        val deferred = pending ?: return
        pending = null
        deferred.complete(ImagePickOutcome.PickerUnavailable)
    }

    override suspend fun pickImage(): ImagePickOutcome = mutex.withLock {
        val trigger = launcher ?: return ImagePickOutcome.PickerUnavailable
        val deferred = CompletableDeferred<ImagePickOutcome>()
        pending = deferred
        val launched = trigger()
        if (!launched) {
            pending = null
            return ImagePickOutcome.PickerUnavailable
        }
        deferred.await()
    }
}
