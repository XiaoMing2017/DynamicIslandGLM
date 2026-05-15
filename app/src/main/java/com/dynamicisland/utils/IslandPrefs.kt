package com.dynamicisland.utils

import android.content.Context
import android.os.Build

class IslandPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("island_prefs", Context.MODE_PRIVATE)

    // Y position offset from status bar (pixels)
    var positionY: Int
        get() = prefs.getInt("position_y", 0)
        set(v) = prefs.edit().putInt("position_y", v).apply()

    // X position offset from center (-200 to 200 pixels, negative=left, positive=right)
    var positionX: Int
        get() = prefs.getInt("position_x", 0)
        set(v) = prefs.edit().putInt("position_x", v).apply()

    // Expanded width percentage (50-100%)
    var widthPercent: Int
        get() = prefs.getInt("width_percent", 75)
        set(v) = prefs.edit().putInt("width_percent", v).apply()

    // Collapsed pill width (dp)
    var pillWidthDp: Int
        get() = prefs.getInt("pill_width_dp", 110)
        set(v) = prefs.edit().putInt("pill_width_dp", v).apply()

    // Expanded height (dp)
    var expandedHeightDp: Int
        get() = prefs.getInt("expanded_height_dp", 64)
        set(v) = prefs.edit().putInt("expanded_height_dp", v).apply()

    // 去重开关：相同应用通知去重时间间隔(毫秒)，0=关闭，>0=启用
    var deduplicateMs: Int
        get() = prefs.getInt("deduplicate_ms", 2000)
        set(v) = prefs.edit().putInt("deduplicate_ms", v).apply()

    // 是否启用灵动岛（当检测到原生灵动岛时可自动关闭）
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", true)
        set(v) = prefs.edit().putBoolean("enabled", v).apply()

    companion object {
        // 检测设备是否有原生灵动岛
        fun hasNativeIsland(context: Context): Boolean {
            val manufacturer = Build.MANUFACTURER.lowercase()
            val model = Build.MODEL.lowercase()
            val brand = Build.BRAND.lowercase()

            // 已知有原生灵动岛/类似功能的设备
            val nativeIslandModels = setOf(
                // 小米/红米
                "xiaomi", "redmi", "poco",
                // OPPO/Realme/一加
                "oppo", "realme", "oneplus",
                // Vivo/iQOO
                "vivo", "iqoo",
                // 三星
                "samsung",
                // 华为/荣耀
                "huawei", "honor",
                // 魅族
                "meizu"
            )

            // 检查厂商
            if (nativeIslandModels.any { manufacturer.contains(it) || brand.contains(it) }) {
                return true
            }

            // 检查型号关键词
            val islandKeywords = setOf("island", "dynamic", "灵动", "胶囊", "通知", "横幅")
            if (islandKeywords.any { model.contains(it) }) {
                return true
            }

            // 检查是否为 OneUI / MIUI / ColorOS / OriginOS 等有灵动岛的系统
            return try {
                nativeIslandModels.any { manufacturer.contains(it) }
            } catch (e: Exception) {
                false
            }
        }
    }
}
