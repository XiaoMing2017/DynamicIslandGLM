package com.dynamicisland

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.dynamicisland.databinding.ActivityMainBinding
import com.dynamicisland.service.FloatingService
import com.dynamicisland.utils.IslandPrefs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: IslandPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = IslandPrefs(this)
        updateStatus()
        setupSliders()
        setupBatteryOptimization()
        checkNativeIsland()

        binding.btnOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            } else {
                Toast.makeText(this, "悬浮窗权限已开启 ✓", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnNotification.setOnClickListener {
            if (!isNotificationListenerEnabled()) {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } else {
                Toast.makeText(this, "通知权限已开启 ✓", Toast.LENGTH_SHORT).show()
            }
        }

        // 自启动按钮
        binding.btnAutoStart.setOnClickListener {
            try {
                openAutoStartSettings()
            } catch (e: Exception) {
                Toast.makeText(this, "请在设置中手动开启自启动权限", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")))
            }
        }

        // 电池优化按钮
        binding.btnBattery.setOnClickListener {
            try {
                openBatteryOptimizationSettings()
            } catch (e: Exception) {
                Toast.makeText(this, "请在设置中手动关闭电池优化", Toast.LENGTH_LONG).show()
            }
        }

        // 启用/禁用开关
        binding.switchIsland.setOnCheckedChangeListener { _, isChecked ->
            prefs.enabled = isChecked
            notifyUpdate()
            if (isChecked) {
                Toast.makeText(this, "灵动岛已启用", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "灵动岛已禁用", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnStart.setOnClickListener {
            when {
                !Settings.canDrawOverlays(this) ->
                    Toast.makeText(this, "请先开启悬浮窗权限", Toast.LENGTH_SHORT).show()
                !isNotificationListenerEnabled() ->
                    Toast.makeText(this, "请先开启通知监听权限", Toast.LENGTH_SHORT).show()
                else -> {
                    startForegroundService(Intent(this, FloatingService::class.java))
                    Toast.makeText(this, "灵动岛已启动！", Toast.LENGTH_SHORT).show()
                    binding.btnStart.text = "运行中 ✓"
                    binding.btnStart.isEnabled = false
                }
            }
        }

        binding.btnStop.setOnClickListener {
            stopService(Intent(this, FloatingService::class.java))
            binding.btnStart.text = "启动灵动岛"
            binding.btnStart.isEnabled = true
            Toast.makeText(this, "灵动岛已停止", Toast.LENGTH_SHORT).show()
        }
    }

    // 检测原生灵动岛（仅供参考，不会自动禁用）
    private fun checkNativeIsland() {
        val hasNative = IslandPrefs.hasNativeIsland(this)
        if (hasNative) {
            binding.nativeIslandWarning.visibility = android.view.View.VISIBLE
            binding.nativeIslandWarning.text = "💡 提示：部分高端机型可能有原生灵动岛重叠，可使用下方滑块调整位置"
        } else {
            binding.nativeIslandWarning.visibility = android.view.View.GONE
        }
        binding.switchIsland.isChecked = prefs.enabled
    }

    // 打开自启动设置页面（根据不同厂商）
    private fun openAutoStartSettings() {
        val intents = listOf(
            // 小米
            Intent().setClassName("com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            // OPPO
            Intent().setClassName("com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            Intent().setClassName("com.oppo.safe",
                "com.oppo.safe.permission.startup.StartupAppListActivity"),
            // Vivo
            Intent().setClassName("com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            Intent().setClassName("com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            // 华为
            Intent().setClassName("com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            Intent().setClassName("com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            // 荣耀
            Intent().setClassName("com.hihonor.systemmanager",
                "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            // 魅族
            Intent().setClassName("com.meizu.safe",
                "com.meizu.safe.permission.SmartBGActivity"),
            // 三星
            Intent().setClassName("com.samsung.android.lool",
                "com.samsung.android.sm.battery.ui.BatteryActivity"),
            Intent().setClassName("com.samsung.android.sm",
                "com.samsung.android.sm.battery.ui.BatteryActivity"),
            // 一加
            Intent().setClassName("com.oneplus.security",
                "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"),
        )

        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                return
            } catch (e: Exception) {
                // 尝试下一个
            }
        }

        // 兜底
        Toast.makeText(this, "请在设置中手动开启自启动权限", Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")))
    }

    // 打开电池优化设置
    private fun openBatteryOptimizationSettings() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = Uri.parse("package:$packageName")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (e2: Exception) {
                Toast.makeText(this, "请在设置中手动关闭电池优化", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 检测并提示电池优化
    private fun setupBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                binding.btnBattery.text = "第三步：关闭电池优化 (重要!)"
                binding.btnBattery.setBackgroundColor(0xFFFF5722.toInt()) // 橙色警告
            } else {
                binding.btnBattery.text = "第三步：电池优化已关闭 ✓"
                binding.btnBattery.setBackgroundColor(0xFF30D158.toInt()) // 绿色
            }
        }
    }

    private fun getYPositionLabel(y: Int): String {
        return when {
            y < 0 -> "位置上移 ${-y}px（摄像头位置）"
            y == 0 -> "默认位置（状态栏下方）"
            else -> "位置下移 ${y}px"
        }
    }

    private fun setupSliders() {
        // Y position (-100 to 200px, 负值 = 更靠上)
        binding.seekY.max = 300  // 0-100 = 向上移动，100-300 = 向下移动
        binding.seekY.progress = prefs.positionY + 100  // 转换存储值到滑块值
        binding.labelY.text = getYPositionLabel(prefs.positionY)
        binding.seekY.setOnSeekBarChangeListener(seekListener { v ->
            val actualY = v - 100  // 转换滑块值到实际值
            prefs.positionY = actualY
            binding.labelY.text = getYPositionLabel(actualY)
            notifyUpdate()
        })

        // X position (-200 to 200 pixels, negative=left, positive=right)
        binding.seekX.max = 200
        binding.seekX.progress = prefs.positionX + 200  // offset by 200 to support negative
        binding.labelX.text = if (prefs.positionX == 0) "水平居中" else if (prefs.positionX < 0) "偏左 ${-prefs.positionX}px" else "偏右 ${prefs.positionX}px"
        binding.seekX.setOnSeekBarChangeListener(seekListener { v ->
            prefs.positionX = v - 200
            binding.labelX.text = if (v == 200) "水平居中" else if (v < 200) "偏左 ${200 - v}px" else "偏右 ${v - 200}px"
            notifyUpdate()
        })

        // Expanded width (50–100%)
        binding.seekWidth.max = 50
        binding.seekWidth.progress = prefs.widthPercent - 50
        binding.labelWidth.text = "展开宽度：${prefs.widthPercent}%"
        binding.seekWidth.setOnSeekBarChangeListener(seekListener { v ->
            prefs.widthPercent = v + 50
            binding.labelWidth.text = "展开宽度：${v + 50}%"
            notifyUpdate()
        })

        // Collapsed pill width (80–160dp)
        binding.seekPillWidth.max = 80
        binding.seekPillWidth.progress = prefs.pillWidthDp - 80
        binding.labelPillWidth.text = "收起宽度：${prefs.pillWidthDp}dp"
        binding.seekPillWidth.setOnSeekBarChangeListener(seekListener { v ->
            prefs.pillWidthDp = v + 80
            binding.labelPillWidth.text = "收起宽度：${v + 80}dp"
            notifyUpdate()
        })

        // Expanded height (32–80dp)
        binding.seekHeight.max = 48
        binding.seekHeight.progress = prefs.expandedHeightDp - 32
        binding.labelHeight.text = "展开高度：${prefs.expandedHeightDp}dp"
        binding.seekHeight.setOnSeekBarChangeListener(seekListener { v ->
            prefs.expandedHeightDp = v + 32
            binding.labelHeight.text = "展开高度：${v + 32}dp"
            notifyUpdate()
        })

        // Deduplication interval (0=off, 1-10 seconds)
        binding.seekDedup.max = 10
        binding.seekDedup.progress = prefs.deduplicateMs / 1000
        binding.labelDedup.text = if (prefs.deduplicateMs == 0) "通知去重：关闭" else "通知去重：${prefs.deduplicateMs / 1000}秒内只显示一次"
        binding.seekDedup.setOnSeekBarChangeListener(seekListener { v ->
            prefs.deduplicateMs = v * 1000
            binding.labelDedup.text = if (v == 0) "通知去重：关闭" else "通知去重：${v}秒内只显示一次"
            notifyUpdate()
        })
    }

    private fun seekListener(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(sb: SeekBar, v: Int, user: Boolean) = onChange(v)
        override fun onStartTrackingTouch(sb: SeekBar) {}
        override fun onStopTrackingTouch(sb: SeekBar) {}
    }

    private fun notifyUpdate() {
        sendBroadcast(Intent(FloatingService.ACTION_UPDATE_PREFS))
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        val notifOk = isNotificationListenerEnabled()
        binding.statusOverlay.text = if (overlayOk) "✓ 悬浮窗权限已开启" else "✗ 悬浮窗权限未开启"
        binding.statusNotification.text = if (notifOk) "✓ 通知权限已开启" else "✗ 通知权限未开启"
        binding.btnStart.isEnabled = overlayOk && notifOk
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (!TextUtils.isEmpty(flat)) {
            flat.split(":").forEach {
                val cn = ComponentName.unflattenFromString(it)
                if (cn != null && TextUtils.equals(packageName, cn.packageName)) return true
            }
        }
        return false
    }
}
