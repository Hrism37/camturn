package com.hrism37.camturn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import java.util.concurrent.CopyOnWriteArraySet

class OverlayService : Service() {

    private var panel: FloatingPanel? = null
    private var windowManager: WindowManager? = null
    private var params: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())
    private var displayManager: DisplayManager? = null

    private val statusListener: (ShizukuStatus) -> Unit = {
        handler.post { refreshPanel() }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) refreshPanel()
        }
    }

    override fun onCreate() {
        super.onCreate()
        RotationController.init(applicationContext)
        windowManager = getSystemService(WindowManager::class.java)
        displayManager = getSystemService(DisplayManager::class.java)
        createChannel()
        RotationController.addListener(statusListener)
        displayManager?.registerDisplayListener(displayListener, handler)
        setRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundCompat()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (panel == null) showPanel()
        refreshPanel()
        return START_STICKY
    }

    override fun onDestroy() {
        RotationController.removeListener(statusListener)
        displayManager?.unregisterDisplayListener(displayListener)
        handler.removeCallbacksAndMessages(null)
        panel?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Throwable) {
            }
        }
        panel = null
        setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showPanel() {
        val wm = windowManager ?: return
        val overlay = FloatingPanel(this).apply {
            onRotate = { target -> rotateTo(target) }
            onAuto = { restoreAuto() }
            onClose = { stopSelf() }
            onDrag = { dx, dy -> movePanel(dx, dy) }
        }
        val layoutParams = WindowManager.LayoutParams(
            dp(272),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(120)
        }
        try {
            wm.addView(overlay, layoutParams)
        } catch (_: Throwable) {
            stopSelf()
            return
        }
        panel = overlay
        params = layoutParams
    }

    private fun movePanel(dx: Int, dy: Int) {
        val wm = windowManager ?: return
        val layoutParams = params ?: return
        val overlay = panel ?: return
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - overlay.width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - overlay.height).coerceAtLeast(0)
        layoutParams.x = (layoutParams.x + dx).coerceIn(0, maxX)
        layoutParams.y = (layoutParams.y + dy).coerceIn(0, maxY)
        try {
            wm.updateViewLayout(overlay, layoutParams)
        } catch (_: Throwable) {
        }
    }

    private fun refreshPanel() {
        val overlay = panel ?: return
        overlay.update(
            quarter = RotationController.currentDisplayQuarter(this),
            auto = RotationController.isAutoRotate(this),
            status = RotationController.status(this),
        )
    }

    private fun rotateTo(target: Int) {
        val authorized = RotationController.status(this) == ShizukuStatus.AUTHORIZED
        if (!authorized) {
            panel?.showMessage("请先在旋镜中授权 Shizuku", isError = true)
            return
        }
        panel?.showMessage("正在设置…")
        RotationController.setRotation(this, target) { error ->
            refreshPanel()
            if (error == null) {
                panel?.showMessage("已锁定为 ${target * 90}°")
                panel?.confirmHaptic()
            } else {
                panel?.showMessage(error, isError = true)
            }
        }
    }

    private fun restoreAuto() {
        val authorized = RotationController.status(this) == ShizukuStatus.AUTHORIZED
        if (!authorized) {
            panel?.showMessage("请先在旋镜中授权 Shizuku", isError = true)
            return
        }
        panel?.showMessage("正在恢复自动旋转…")
        RotationController.restoreAuto(this) { error ->
            refreshPanel()
            if (error == null) {
                panel?.showMessage("已恢复自动旋转")
                panel?.confirmHaptic()
            } else {
                panel?.showMessage(error, isError = true)
            }
        }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_close),
                    getString(R.string.notification_close),
                    stopIntent,
                ).build(),
            )
            .build()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_START = "com.hrism37.camturn.action.START_OVERLAY"
        const val ACTION_STOP = "com.hrism37.camturn.action.STOP_OVERLAY"
        private const val CHANNEL_ID = "camturn_overlay"
        private const val NOTIFICATION_ID = 1001

        @Volatile
        var isRunning: Boolean = false
            private set

        private val listeners = CopyOnWriteArraySet<() -> Unit>()

        fun addListener(listener: () -> Unit) {
            listeners.add(listener)
        }

        fun removeListener(listener: () -> Unit) {
            listeners.remove(listener)
        }

        private fun setRunning(running: Boolean) {
            isRunning = running
            listeners.forEach { it() }
        }
    }
}
