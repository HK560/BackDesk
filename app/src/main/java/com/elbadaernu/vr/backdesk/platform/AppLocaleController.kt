package com.elbadaernu.vr.backdesk.platform

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

/**
 * 封装应用内语言读取与即时切换能力；新增语种仅需扩展 locales_config.xml 与对应 values-<code> 目录。
 */
interface AppLocaleController {
    fun getCurrentLanguageTag(): String?
    fun setLanguageTag(tag: String?)
}

class AndroidAppLocaleController(
    private val context: Context,
) : AppLocaleController {

    private val localeManager: LocaleManager?
        get() = context.getSystemService(LocaleManager::class.java)

    override fun getCurrentLanguageTag(): String? {
        val locales = localeManager?.applicationLocales ?: return null
        if (locales.isEmpty) return null
        val tag = locales.get(0)?.toLanguageTag() ?: return null
        return when {
            tag.startsWith("zh", ignoreCase = true) -> TAG_CHINESE
            tag.startsWith("en", ignoreCase = true) -> TAG_ENGLISH
            else -> tag
        }
    }

    override fun setLanguageTag(tag: String?) {
        val manager = localeManager ?: return
        manager.applicationLocales = if (tag.isNullOrBlank()) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(tag)
        }
    }

    companion object {
        const val TAG_ENGLISH = "en-US"
        const val TAG_CHINESE = "zh-CN"
    }
}
