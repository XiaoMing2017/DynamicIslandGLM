package com.dynamicisland.service

import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.os.*
import android.view.*
import androidx.core.app.NotificationCompat
import com.dynamicisland.R
import com.dynamicisland.ui.IslandView
import com.dynamicisland.utils.IslandPrefs

class FloatingService : Service() {

    companion object {
        const val ACTION_UPDATE_PREFS = "com.dynamicisland.UPDATE_PREFS"
        const val ACTION_HEARTBEAT = "com.dynamicisland.HEARTBEAT"
        const val ACTION_RESTART = "com.dynamicisland.RESTART"
        var instance: FloatingService? = null
        // 心跳间隔：4分钟（低于系统杀掉服务的阈值）
        private const val HEARTBEAT_INTERVAL = 4 * 60 * 1000L
    }

    private fun getWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // TYPE_APPLICATION_ABOVE_FIRST_APP_WINDOW = 2038
            2038
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var islandView: IslandView
    private lateinit var prefs: IslandPrefs
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var isAdded = false

    // 心跳保活
    private val handler = Handler(Looper.getMainLooper())
    private var heartbeatRunnable: Runnable? = null
    private var heartbeatCount = 0

    // 接收通知和心跳
    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                NotificationService.ACTION_NOTIFICATION -> {
                    val removed = intent.getBooleanExtra(NotificationService.EXTRA_REMOVED, false)
                    if (removed) return
                    val pkg = intent.getStringExtra(NotificationService.EXTRA_PACKAGE) ?: return
                    val title = intent.getStringExtra(NotificationService.EXTRA_TITLE) ?: return
                    val text = intent.getStringExtra(NotificationService.EXTRA_TEXT) ?: ""
                    val appName = intent.getStringExtra(NotificationService.EXTRA_APP_NAME) ?: ""
                    islandView.showNotification(pkg, appName, title, text)
                }
                ACTION_UPDATE_PREFS -> {
                    applyPrefs()
                }
                ACTION_HEARTBEAT -> {
                    // 收到心跳广播，刷新前台通知
                    refreshForegroundNotification()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = IslandPrefs(this)

        // 检测是否应该显示灵动岛
        val hasNativeIsland = IslandPrefs.hasNativeIsland(this)
        if (hasNativeIsland) {
            // 设备有原生灵动岛，自动禁用
            prefs.enabled = false
        }

        startForegroundNotification()

        // 只有启用时才创建窗口
        if (prefs.enabled) {
            setupWindowManager()
            startHeartbeat()
        }

        val filter = IntentFilter().apply {
            addAction(NotificationService.ACTION_NOTIFICATION)
            addAction(ACTION_UPDATE_PREFS)
            addAction(ACTION_HEARTBEAT)
        }
        registerReceiver(notificationReceiver, filter, RECEIVER_NOT_EXPORTED)

        // 注册 Alarm 确保被杀后能重启
        registerAlarm()
    }

    // 启动心跳保活
    private fun startHeartbeat() {
        heartbeatRunnable = object : Runnable {
            override fun run() {
                heartbeatCount++
                // 更新前台通知显示运行状态
                refreshForegroundNotification()

                // 每4分钟发送一次心跳广播给自己
                sendBroadcast(Intent(ACTION_HEARTBEAT))

                // 继续下一次心跳
                handler.postDelayed(this, HEARTBEAT_INTERVAL)
            }
        }
        // 立即执行一次，然后每4分钟执行
        handler.post(heartbeatRunnable!!)
    }

    // 停止心跳
    private fun stopHeartbeat() {
        heartbeatRunnable?.let { handler.removeCallbacks(it) }
        heartbeatRunnable = null
    }

    // 刷新前台通知（带运行时间）
    private fun refreshForegroundNotification() {
        val channelId = "dynamic_island_service"
        val minutes = heartbeatCount * 4
        val timeText = if (minutes < 60) "${minutes}分钟" else "${minutes / 60}小时${if (minutes % 60 > 0) "${minutes % 60}分" else ""}"

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("灵动岛运行中")
            .setContentText("已运行 $timeText | 点击查看设置")
            .setSmallIcon(R.drawable.ic_island)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true) // 持续通知
            .setOnlyAlertOnce(true)
            .build()

        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, notification)
    }

    // 注册 Alarm 定时器（防止被系统杀掉后无法恢复）
    private fun registerAlarm() {
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, FloatingService::class.java).apply {
            action = ACTION_RESTART
        }
        val pendingIntent = PendingIntent.getService(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 设置重复闹钟（每5分钟检查一次）
        alarmManager.setRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + HEARTBEAT_INTERVAL,
            HEARTBEAT_INTERVAL,
            pendingIntent
        )
    }

    // 收到重启广播
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_RESTART) {
            // 如果服务不在运行，重新启动
            if (instance == null) {
                startForegroundService(Intent(this, FloatingService::class.java))
            }
        }
        return START_STICKY // 确保服务被杀死后能重启
    }

    // Called directly by NotificationService
    fun onNewNotification(pkg: String, appName: String, title: String, text: String) {
        islandView.showNotification(pkg, appName, title, text)
    }

    private fun startForegroundNotification() {
        val channelId = "dynamic_island_service"
        val channel = NotificationChannel(channelId, "灵动岛服务",
            NotificationManager.IMPORTANCE_LOW).apply {
            description = "保持灵动岛运行"
            setShowBadge(false) // 不显示角标
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        refreshForegroundNotification()
    }

    private fun setupWindowManager() {
        if (!prefs.enabled) {
            return // 未启用时不创建窗口
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        // Get real status bar height
        val statusBarHeight = getStatusBarHeight()

        islandView = IslandView(this, prefs)

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            getWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            // Position: Y = below status bar + user offset, X = center + user offset
            y = statusBarHeight + prefs.positionY
            x = prefs.positionX
        }

        windowManager.addView(islandView, layoutParams)
        isAdded = true
    }

    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 60
    }

    private fun applyPrefs() {
        if (prefs.enabled) {
            // 启用时：如果未添加视图，则添加
            if (!isAdded) {
                setupWindowManager()
                if (isAdded) {
                    startHeartbeat()
                }
            } else {
                // 已添加则更新位置
                val statusBarHeight = getStatusBarHeight()
                layoutParams.y = statusBarHeight + prefs.positionY
                layoutParams.x = prefs.positionX
                windowManager.updateViewLayout(islandView, layoutParams)
            }
            islandView.updatePrefs(prefs)
        } else {
            // 禁用时：移除视图
            if (isAdded) {
                stopHeartbeat()
                windowManager.removeView(islandView)
                isAdded = false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        stopHeartbeat()
        if (isAdded) { windowManager.removeView(islandView); isAdded = false }
        try { unregisterReceiver(notificationReceiver) } catch (e: Exception) {}

        // 尝试重启服务
        val intent = Intent(this, FloatingService::class.java)
        startService(intent)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
