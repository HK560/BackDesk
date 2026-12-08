package com.elbadaernu.vr.backdesk.core.customization.repository

import com.elbadaernu.vr.backdesk.core.customization.model.AllPackagesFilter
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.core.customization.model.AppOverride
import com.elbadaernu.vr.backdesk.core.customization.model.AppSortOrder
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherPreferences
import com.elbadaernu.vr.backdesk.core.customization.model.LauncherStateSnapshot
import com.elbadaernu.vr.backdesk.core.customization.model.LayoutMode
import com.elbadaernu.vr.backdesk.core.customization.model.LibraryNavItem
import com.elbadaernu.vr.backdesk.core.customization.model.ThemeMode
import com.elbadaernu.vr.backdesk.core.model.IconSource
import org.json.JSONArray
import org.json.JSONObject

/**
 * 显式 Schema 的 JSON 编解码器，不依赖反射库且支持跨版本字段兼容。
 */
object LauncherStateJsonCodec {

    fun encode(snapshot: LauncherStateSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", snapshot.schemaVersion)
        root.put("categories", encodeCategories(snapshot.categories))
        root.put("overrides", encodeOverrides(snapshot.overrides))
        root.put("preferences", encodePreferences(snapshot.preferences))
        return root.toString(2)
    }

    fun decode(rawJson: String): LauncherStateSnapshot {
        val root = JSONObject(rawJson)
        val rawSchemaVersion = root.optInt("schemaVersion", 1)
        val categories = decodeCategories(root.optJSONArray("categories"))
        val overrides = decodeOverrides(root.optJSONArray("overrides"))
        val decodedPreferences = decodePreferences(root.optJSONObject("preferences"))
        // 从 v1 迁移时默认开启“全部应用”包含系统应用，修复旧版仅显示用户应用的问题
        val migratedPreferences = if (rawSchemaVersion < LauncherStateSnapshot.CURRENT_SCHEMA_VERSION) {
            decodedPreferences.copy(showSystemAppsInAll = true)
        } else {
            decodedPreferences
        }
        return LauncherStateSnapshot(
            schemaVersion = LauncherStateSnapshot.CURRENT_SCHEMA_VERSION,
            categories = categories,
            overrides = overrides,
            preferences = migratedPreferences,
        )
    }

    private fun encodeCategories(categories: List<AppCategory>): JSONArray {
        val array = JSONArray()
        categories.forEach { category ->
            array.put(
                JSONObject().apply {
                    put("id", category.id)
                    put("name", category.name)
                    put("sortOrder", category.sortOrder)
                    put("createdAt", category.createdAt)
                }
            )
        }
        return array
    }

    private fun decodeCategories(array: JSONArray?): List<AppCategory> {
        if (array == null) return emptyList()
        val result = ArrayList<AppCategory>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            result.add(
                AppCategory(
                    id = id,
                    name = name,
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAt = obj.optLong("createdAt", 0L),
                )
            )
        }
        return result.sortedBy { it.sortOrder }
    }

    private fun encodeOverrides(overrides: Map<String, AppOverride>): JSONArray {
        val array = JSONArray()
        overrides.values.forEach { entry ->
            if (entry.isEmptyDefault()) return@forEach
            val obj = JSONObject().apply {
                put("packageName", entry.packageName)
                if (!entry.customLabel.isNullOrBlank()) {
                    put("customLabel", entry.customLabel)
                }
                if (entry.iconSource != null && entry.iconSource != IconSource.SystemDefault) {
                    put("iconSource", encodeIconSource(entry.iconSource))
                }
                if (!entry.customLaunchActivity.isNullOrBlank()) {
                    put("customLaunchActivity", entry.customLaunchActivity)
                }
                put("isPinned", entry.isPinned)
                put("isHidden", entry.isHidden)
                put("categoryIds", JSONArray(entry.categoryIds.toList()))
                put("lastLaunchedAt", entry.lastLaunchedAt)
                put("launchCount", entry.launchCount)
            }
            array.put(obj)
        }
        return array
    }

    private fun decodeOverrides(array: JSONArray?): Map<String, AppOverride> {
        if (array == null) return emptyMap()
        val map = LinkedHashMap<String, AppOverride>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val pkg = obj.optString("packageName").trim()
            if (pkg.isEmpty()) continue
            val customLabel = obj.optString("customLabel", "").takeIf { it.isNotBlank() }
            val customActivity = obj.optString("customLaunchActivity", "").takeIf { it.isNotBlank() }
            val iconSource = decodeIconSource(obj.optJSONObject("iconSource"))
            val categoryArray = obj.optJSONArray("categoryIds")
            val categoryIds = LinkedHashSet<String>()
            if (categoryArray != null) {
                for (j in 0 until categoryArray.length()) {
                    val cid = categoryArray.optString(j).trim()
                    if (cid.isNotEmpty()) categoryIds.add(cid)
                }
            }
            val item = AppOverride(
                packageName = pkg,
                customLabel = customLabel,
                iconSource = iconSource,
                customLaunchActivity = customActivity,
                isPinned = obj.optBoolean("isPinned", false),
                isHidden = obj.optBoolean("isHidden", false),
                categoryIds = categoryIds,
                lastLaunchedAt = obj.optLong("lastLaunchedAt", 0L),
                launchCount = obj.optInt("launchCount", 0),
            )
            if (!item.isEmptyDefault()) {
                map[pkg] = item
            }
        }
        return map
    }

    private fun encodeIconSource(source: IconSource): JSONObject = when (source) {
        IconSource.SystemDefault -> JSONObject().apply { put("type", "system") }
        is IconSource.CustomFile -> JSONObject().apply {
            put("type", "file")
            put("filePath", source.filePath)
        }
        is IconSource.Preset -> JSONObject().apply {
            put("type", "preset")
            put("presetId", source.presetId)
        }
    }

    private fun decodeIconSource(obj: JSONObject?): IconSource? {
        if (obj == null) return null
        return when (obj.optString("type")) {
            "file" -> obj.optString("filePath").takeIf { it.isNotBlank() }?.let { IconSource.CustomFile(it) }
            "preset" -> obj.optString("presetId").takeIf { it.isNotBlank() }?.let { IconSource.Preset(it) }
            else -> null
        }
    }

    private fun encodePreferences(prefs: LauncherPreferences): JSONObject =
        JSONObject().apply {
            put("layoutMode", prefs.layoutMode.name)
            put("sortOrder", prefs.sortOrder.name)
            put("showSystemAppsInAll", prefs.showSystemAppsInAll)
            put("allPackagesFilter", prefs.allPackagesFilter.name)
            put("includeHiddenInAllPackages", prefs.includeHiddenInAllPackages)
            put("showPackageNames", prefs.showPackageNames)
            put("themeMode", prefs.themeMode.name)
            put("showAdvancedSection", prefs.showAdvancedSection)
            put(
                "visibleLibraryNavItems",
                JSONArray(prefs.visibleLibraryNavItems.map { it.name }),
            )
        }

    private fun decodePreferences(obj: JSONObject?): LauncherPreferences {
        if (obj == null) return LauncherPreferences()
        return LauncherPreferences(
            layoutMode = parseEnum(obj.optString("layoutMode"), LayoutMode.GRID),
            sortOrder = parseEnum(obj.optString("sortOrder"), AppSortOrder.NAME_ASC),
            showSystemAppsInAll = obj.optBoolean("showSystemAppsInAll", true),
            allPackagesFilter = parseEnum(obj.optString("allPackagesFilter"), AllPackagesFilter.ALL),
            includeHiddenInAllPackages = obj.optBoolean("includeHiddenInAllPackages", true),
            showPackageNames = obj.optBoolean("showPackageNames", false),
            themeMode = parseEnum(obj.optString("themeMode"), ThemeMode.AUTO),
            showAdvancedSection = obj.optBoolean("showAdvancedSection", true),
            visibleLibraryNavItems = decodeVisibleLibraryNavItems(
                obj.optJSONArray("visibleLibraryNavItems"),
            ),
        )
    }

    /**
     * 旧版本快照没有该字段，统一回落到“全部可见”；
     * 若数组为空或全部无法识别，同样回落到默认值，保证侧边栏至少保留一个入口。
     */
    private fun decodeVisibleLibraryNavItems(array: JSONArray?): Set<LibraryNavItem> {
        if (array == null) return LibraryNavItem.DEFAULT_VISIBLE
        val result = LinkedHashSet<LibraryNavItem>()
        for (i in 0 until array.length()) {
            val name = array.optString(i).trim()
            val item = LibraryNavItem.entries.firstOrNull { it.name == name } ?: continue
            result.add(item)
        }
        return if (result.isEmpty()) LibraryNavItem.DEFAULT_VISIBLE else result
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: fallback
}
