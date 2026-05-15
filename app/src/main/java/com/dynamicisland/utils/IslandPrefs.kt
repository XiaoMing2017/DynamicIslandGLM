package com.dynamicisland.utils

import android.content.Context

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
}
