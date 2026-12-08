package com.elbadaernu.vr.backdesk.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import android.util.Log
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Debug-only Shizuku 提权通道验证入口。
 *
 * 通过 ADB 广播触发，例如：
 * adb shell am broadcast -a com.elbadaernu.vr.backdesk.POC_SHIZUKU \
 *   --es action freeze --es package com.example.backdesk
 */
class ShizukuPocReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra(EXTRA_ACTION) ?: ACTION_STATUS
        val targetPackage = intent.getStringExtra(EXTRA_PACKAGE) ?: DEFAULT_TARGET_PACKAGE
        val appContext = context.applicationContext

        // 广播回调不能阻塞主线程，提权调用统一放到后台线程执行
        Thread {
            val result = runCatching {
                execute(appContext, action, targetPackage)
            }.getOrElse { throwable ->
                "ERROR: ${Log.getStackTraceString(throwable)}"
            }
            Log.i(TAG, result)
            appendLog(appContext, result)
        }.start()
    }

    private fun execute(context: Context, action: String, targetPackage: String): String {
        val builder = StringBuilder()
        builder.appendLine("time=${timestamp()}")
        builder.appendLine("action=$action")
        builder.appendLine("target=$targetPackage")
        builder.appendLine("self=${context.packageName}")

        if (targetPackage == context.packageName) {
            builder.appendLine("RESULT: 拒绝操作 BackDesk 自身")
            return builder.toString()
        }

        builder.appendLine("shizukuBinder=${Shizuku.pingBinder()}")

        if (!Shizuku.pingBinder()) {
            builder.appendLine("RESULT: Shizuku binder 不可用，请先启动 shizuku_server")
            return builder.toString()
        }

        val permission = runCatching { Shizuku.checkSelfPermission() }
            .getOrElse { throwable -> -1 }
        builder.appendLine("shizukuPermission=$permission")
        builder.appendLine("shizukuServerUid=${runCatching { Shizuku.getUid() }.getOrNull()}")

        if (permission != PackageManager.PERMISSION_GRANTED) {
            builder.appendLine("RESULT: BackDesk 未被授予 Shizuku 权限")
            return builder.toString()
        }

        when (action) {
            ACTION_FREEZE -> runShell(builder, "pm disable-user --user 0 $targetPackage")
            ACTION_UNFREEZE -> runShell(builder, "pm enable $targetPackage")
            ACTION_STATE -> runShell(
                builder,
                "dumpsys package $targetPackage | grep -E 'User 0:|enabled='"
            )
            ACTION_ID -> runShell(builder, "id")
            else -> runShell(builder, "pm list packages -d | grep $targetPackage")
        }
        return builder.toString()
    }

    private fun runShell(builder: StringBuilder, command: String) {
        val binder = Shizuku.getBinder()
            ?: throw IllegalStateException("Shizuku binder is null")
        val service = IShizukuService.Stub.asInterface(binder)
            ?: throw IllegalStateException("IShizukuService is null")
        val process: IRemoteProcess = service.newProcess(
            arrayOf("sh", "-c", command),
            null,
            null
        )
        val stdout = ParcelFileDescriptor.AutoCloseInputStream(process.inputStream)
            .bufferedReader()
            .use { it.readText() }
        val stderr = ParcelFileDescriptor.AutoCloseInputStream(process.errorStream)
            .bufferedReader()
            .use { it.readText() }
        val exitCode = process.waitFor()

        builder.appendLine("command=$command")
        builder.appendLine("exitCode=$exitCode")
        builder.appendLine("stdout=$stdout")
        builder.appendLine("stderr=$stderr")
    }

    private fun appendLog(context: Context, text: String) {
        runCatching {
            val logFile = File(context.getExternalFilesDir(null), LOG_FILE_NAME)
            logFile.appendText(text + "\n")
        }
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())

    companion object {
        private const val TAG = "ShizukuPoc"
        private const val LOG_FILE_NAME = "shizuku_poc.log"
        private const val DEFAULT_TARGET_PACKAGE = "com.example.backdesk"

        private const val EXTRA_ACTION = "action"
        private const val EXTRA_PACKAGE = "package"

        private const val ACTION_FREEZE = "freeze"
        private const val ACTION_UNFREEZE = "unfreeze"
        private const val ACTION_STATE = "state"
        private const val ACTION_ID = "id"
        private const val ACTION_STATUS = "status"
    }
}
