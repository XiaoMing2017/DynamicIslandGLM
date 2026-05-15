package com.dynamicisland.utils

import android.content.Context
import android.os.Build

class IslandPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("island_prefs", Context.MODE_PRIVATE)

    // Y position offset (-100 to 200px, 负值 = 更靠上/摄像头位置)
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
        // 注意：这个检测只是提供参考信息，不会自动禁用灵动岛
        fun hasNativeIsland(context: Context): Boolean {
            val manufacturer = Build.MANUFACTURER.lowercase()
            val model = Build.MODEL.lowercase()
            val brand = Build.BRAND.lowercase()

            // 已知有原生灵动岛/类似功能的设备型号
            // 注意：只有特定型号才有，不是所有小米/OPPO手机都有
            val nativeIslandModels = mapOf(
                // 小米 - 只有特定高端机型有灵动岛
                "xiaomi" to setOf("14", "13", "12", "11", "10"), // 小米数字系列
                "redmi" to setOf("k60", "k50", "k40"), // 红米K系列
                // iPhone - 只有iPhone 14 Pro及以上
                "apple" to setOf("iphone 14", "iphone 15", "iphone 16"),
                // 三星 - 只有S21及以上高端机型
                "samsung" to setOf("sm-g99", "sm-s91", "sm-s23", "sm-s24"),
                // OPPO - 只有Find X系列
                "oppo" to setOf("find x"),
                // Vivo - 只有X系列
                "vivo" to setOf("x90", "x100"),
                // 华为/荣耀 - 只有Mate系列
                "huawei" to setOf("mate 50", "mate 60", "mate 70"),
                "honor" to setOf("magic 5", "magic 6", "magic 7"),
                // 一加
                "oneplus" to setOf("11", "12"),
            )

            // 检查厂商和型号关键词
            for ((vendor, keywords) in nativeIslandModels) {
                if (manufacturer.contains(vendor) || brand.contains(vendor)) {
                    // 进一步检查具体型号
                    for (keyword in keywords) {
                        if (model.contains(keyword)) {
                            return true
                        }
                    }
                }
            }

            // 检查型号中是否有明确的灵动岛关键词
            val islandKeywords = setOf("island", "dynamic island", "灵动岛", "灵动", "island")
            for (keyword in islandKeywords) {
                if (model.contains(keyword)) {
                    return true
                }
            }

            return false
        }
    }
}
