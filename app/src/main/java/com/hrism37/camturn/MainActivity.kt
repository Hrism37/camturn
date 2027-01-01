package com.hrism37.camturn

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
private const val CONTENT_MAX_WIDTH_DP = 640

class MainActivity : Activity() {

    private lateinit var dial: DirectionDialView
    private lateinit var angleText: TextView
    private lateinit var lockText: TextView
    private lateinit var rotateBtn: TextView
    private lateinit var resetBtn: TextView
    private lateinit var feedbackText: TextView

    private lateinit var overlayDot: View
    private lateinit var overlayStatusText: TextView
    private lateinit var overlayActionBtn: TextView

    private lateinit var shizukuDot: View
    private lateinit var shizukuStatusText: TextView
    private lateinit var shizukuDescText: TextView
    private lateinit var shizukuActionRow: LinearLayout
    private lateinit var shizukuActionBtn: TextView
    private lateinit var shizukuOpenBtn: TextView

    private var lastDialQuarter = -1
    private var busy = false
    private var displayListenerRegistered = false

    private val handler = Handler(Looper.getMainLooper())
    private var displayManager: DisplayManager? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) refreshUi()
        }
    }

    private val shizukuListener: (ShizukuStatus) -> Unit = {
        runOnUiThread { refreshUi() }
    }

    private val overlayListener: () -> Unit = {
        runOnUiThread { refreshUi() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RotationController.init(applicationContext)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        window.setNavigationBarContrastEnforced(false)

        displayManager = getSystemService(DisplayManager::class.java)
        setContentView(buildRoot())
        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        RotationController.addListener(shizukuListener)
        OverlayService.addListener(overlayListener)
        displayManager?.registerDisplayListener(displayListener, handler)
        displayListenerRegistered = true
        refreshUi()
        RotationController.refreshStatus()
    }

    override fun onPause() {
        RotationController.removeListener(shizukuListener)
        OverlayService.removeListener(overlayListener)
        if (displayListenerRegistered) {
            displayManager?.unregisterDisplayListener(displayListener)
            displayListenerRegistered = false
        }
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun buildRoot(): View {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isVerticalScrollBarEnabled = false
            setBackgroundColor(getColor(R.color.background))
        }
        val screenWidthDp = resources.configuration.screenWidthDp
        val contentWidthDp = minOf(CONTENT_MAX_WIDTH_DP, (screenWidthDp - 32).coerceAtLeast(240))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(24))
        }
        val wrapper = FrameLayout(this)
        wrapper.addView(
            content,
            FrameLayout.LayoutParams(dp(contentWidthDp), WRAP).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            },
        )
        scroll.addView(wrapper, ScrollView.LayoutParams(MATCH, WRAP))
        applyInsetsPadding(scroll)

        content.addView(
            buildHeader(),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(16) },
        )
        content.addView(buildHeroCard(), LinearLayout.LayoutParams(MATCH, WRAP))
        content.addView(
            buildOverlayCard(),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16) },
        )
        content.addView(
            buildShizukuCard(),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16) },
        )
        content.addView(
            buildFooter(),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16) },
        )
        return scroll
    }

    private fun applyInsetsPadding(view: View) {
        view.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                v.setPadding(
                    bars.left + dp(16),
                    bars.top + dp(16),
                    bars.right + dp(16),
                    bars.bottom + dp(16),
                )
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(
                    insets.systemWindowInsetLeft + dp(16),
                    insets.systemWindowInsetTop + dp(16),
                    insets.systemWindowInsetRight + dp(16),
                    insets.systemWindowInsetBottom + dp(16),
                )
            }
            insets
        }
        view.requestApplyInsets()
    }

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(56)
        }
        val titleColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleColumn.addView(textView("旋镜", 26f, R.color.on_surface, true))
        titleColumn.addView(
            textView("显示方向与相机校正", 13f, R.color.on_surface_variant),
            LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(3) },
        )
        row.addView(titleColumn, LinearLayout.LayoutParams(0, WRAP, 1f))

        val info = ImageView(this).apply {
            setImageResource(R.drawable.ic_info)
            imageTintList = ColorStateList.valueOf(getColor(R.color.on_surface_variant))
            background = getDrawable(R.drawable.bg_icon_button)
            contentDescription = "使用说明"
            isClickable = true
            isFocusable = true
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        info.setOnClickListener { showHelp() }
        row.addView(info, LinearLayout.LayoutParams(dp(48), dp(48)))
        return row
    }

    private fun buildHeroCard(): View {
        val wide = resources.configuration.screenWidthDp >= 720
        val card = LinearLayout(this).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            background = getDrawable(R.drawable.bg_card)
            setPadding(dp(20), dp(20), dp(20), dp(20))
            gravity = if (wide) Gravity.CENTER_VERTICAL else Gravity.CENTER_HORIZONTAL
        }

        dial = DirectionDialView(this)
        val dialSize = dp(if (wide) 164 else 172)
        card.addView(
            dial,
            LinearLayout.LayoutParams(dialSize, dialSize).apply {
                if (wide) marginEnd = dp(24)
            },
        )

        val infoColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (wide) Gravity.START else Gravity.CENTER_HORIZONTAL
        }
        if (wide) {
            card.addView(infoColumn, LinearLayout.LayoutParams(0, WRAP, 1f))
        } else {
            card.addView(infoColumn, LinearLayout.LayoutParams(MATCH, WRAP))
        }

        angleText = textView("0°", if (wide) 40f else 36f, R.color.on_surface, true).apply {
            fontFeatureSettings = "tnum"
        }
        lockText = textView("自动旋转", 14f, R.color.on_surface_variant)
        infoColumn.addView(angleText, LinearLayout.LayoutParams(WRAP, WRAP))
        infoColumn.addView(
            lockText,
            LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(2) },
        )

        feedbackText = textView(" ", 12f, R.color.on_surface_variant).apply {
            minHeight = dp(18)
            gravity = if (wide) Gravity.START else Gravity.CENTER_HORIZONTAL
            setLineSpacing(0f, 1.25f)
        }
        infoColumn.addView(
            feedbackText,
            LinearLayout.LayoutParams(MATCH, WRAP).apply {
                topMargin = dp(if (wide) 14 else 10)
                bottomMargin = dp(8)
            },
        )

        rotateBtn = button("旋转 90°", ButtonStyle.PRIMARY).apply {
            setStartIcon(R.drawable.ic_rotate_90, R.color.on_primary, 18)
            setOnClickListener { rotateBy90() }
        }
        resetBtn = button("恢复自动旋转", ButtonStyle.OUTLINE).apply {
            setOnClickListener { restoreAuto() }
        }

        val controls = LinearLayout(this)
        val stackButtons = !wide || resources.configuration.fontScale > 1.3f
        if (stackButtons) {
            controls.orientation = LinearLayout.VERTICAL
            controls.addView(rotateBtn, LinearLayout.LayoutParams(MATCH, WRAP))
            controls.addView(
                resetBtn,
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) },
            )
        } else {
            controls.orientation = LinearLayout.HORIZONTAL
            controls.gravity = Gravity.START
            controls.addView(rotateBtn, LinearLayout.LayoutParams(WRAP, WRAP))
            controls.addView(
                resetBtn,
                LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8) },
            )
        }
        infoColumn.addView(controls, LinearLayout.LayoutParams(MATCH, WRAP))
        return card
    }

    private fun buildOverlayCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = getDrawable(R.drawable.bg_card)
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            textView("悬浮窗", 16f, R.color.on_surface, true),
            LinearLayout.LayoutParams(0, WRAP, 1f),
        )
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        overlayDot = View(this).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        statusRow.addView(
            overlayDot,
            LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(6) },
        )
        overlayStatusText = textView("未开启", 13f, R.color.on_surface_variant)
        statusRow.addView(overlayStatusText)
        header.addView(statusRow)
        card.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val desc = textView(
            "打开后在相机、视频等应用上方拖动面板，随时旋转显示方向。",
            14f,
            R.color.on_surface_variant,
        ).apply {
            setLineSpacing(0f, 1.3f)
            setPadding(0, dp(6), 0, 0)
        }
        card.addView(desc, LinearLayout.LayoutParams(MATCH, WRAP))

        overlayActionBtn = button("开启悬浮窗", ButtonStyle.TONAL)
        card.addView(
            overlayActionBtn,
            LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(14) },
        )
        return card
    }

    private fun buildShizukuCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = getDrawable(R.drawable.bg_card)
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            textView("Shizuku", 16f, R.color.on_surface, true),
            LinearLayout.LayoutParams(0, WRAP, 1f),
        )
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        shizukuDot = View(this).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        statusRow.addView(
            shizukuDot,
            LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(6) },
        )
        shizukuStatusText = textView("", 13f, R.color.on_surface_variant)
        statusRow.addView(shizukuStatusText)
        header.addView(statusRow)
        card.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        shizukuDescText = textView("", 14f, R.color.on_surface_variant).apply {
            setLineSpacing(0f, 1.3f)
            setPadding(0, dp(6), 0, 0)
        }
        card.addView(shizukuDescText, LinearLayout.LayoutParams(MATCH, WRAP))

        shizukuActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            visibility = View.GONE
        }
        shizukuActionBtn = button("", ButtonStyle.TONAL)
        shizukuActionRow.addView(
            shizukuActionBtn,
            LinearLayout.LayoutParams(WRAP, WRAP),
        )
        shizukuOpenBtn = button("打开 Shizuku", ButtonStyle.TEXT).apply {
            visibility = View.GONE
        }
        shizukuActionRow.addView(
            shizukuOpenBtn,
            LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(4) },
        )
        card.addView(
            shizukuActionRow,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10) },
        )

        val refresh = button("刷新状态", ButtonStyle.TEXT).apply {
            setOnClickListener {
                RotationController.refreshStatus()
                refreshUi()
            }
        }
        card.addView(
            refresh,
            LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(2) },
        )
        return card
    }

    private fun buildFooter(): View {
        return textView(
            "本应用不申请相机权限，不打开相机，也不截屏或录屏。它只通过 Shizuku 修改系统的显示方向。其它应用（包括相机）是否跟着旋转，取决于该应用是否按系统显示方向处理画面，无法保证所有应用都生效。",
            12f,
            R.color.on_surface_variant,
        ).apply {
            setLineSpacing(0f, 1.35f)
            setPadding(dp(2), 0, dp(2), 0)
        }
    }

    private fun showHelp() {
        val message = "1. 安装并启动 Shizuku，在旋镜页面点「允许 Shizuku 权限」。\n" +
            "2. 需要悬在其它应用上方时，先在「悬浮窗」卡片允许「显示在其他应用上层」，再点开启。\n" +
            "3. 点「旋转 90°」或悬浮窗里的 0°/90°/180°/270°，会通过 Shizuku 锁定系统显示方向。\n\n" +
            "重要：本应用不申请相机权限，也不读取、预览相机画面。Shizuku 只能修改系统显示方向，不能直接修改其它应用的相机传感器或取景画面；其它应用是否随之改变方向，取决于它们是否跟随系统显示方向。\n\n" +
            "关闭悬浮窗不会自动恢复设置；需要时点「恢复自动旋转」。"
        AlertDialog.Builder(this)
            .setTitle("使用说明")
            .setMessage(message)
            .setPositiveButton("知道了", null)
            .show()
    }

    private fun refreshUi() {
        if (!::dial.isInitialized) return
        val status = RotationController.status(this)
        val auto = RotationController.isAutoRotate(this)
        val quarter = RotationController.currentDisplayQuarter(this)
        val animate = lastDialQuarter != -1 && lastDialQuarter != quarter
        dial.setState(quarter, locked = !auto, animate = animate)
        lastDialQuarter = quarter

        angleText.text = "${quarter * 90}°"
        lockText.text = if (auto) "自动旋转" else "已锁定"

        val canControl = status == ShizukuStatus.AUTHORIZED && !busy
        rotateBtn.setEnabledState(canControl)
        resetBtn.setEnabledState(canControl && !auto)

        refreshShizuku(status)
        refreshOverlay()
    }

    private fun refreshShizuku(status: ShizukuStatus) {
        val label: String
        val desc: String
        when (status) {
            ShizukuStatus.AUTHORIZED -> {
                label = "已连接"
                desc = "已授权。旋转操作由 Shizuku 以 shell 身份写入系统显示方向设置。"
            }
            ShizukuStatus.UNAUTHORIZED -> {
                label = "未授权"
                desc = "Shizuku 正在运行，但旋镜还没有获得授权。点下方按钮允许即可。"
            }
            ShizukuStatus.NOT_RUNNING -> {
                label = "服务未运行"
                desc = "Shizuku 服务未运行。请先打开 Shizuku 并启动服务。"
            }
            ShizukuStatus.NOT_INSTALLED -> {
                label = "未安装"
                desc = "未检测到 Shizuku。安装并启动后，旋镜才能修改系统显示方向。"
            }
            ShizukuStatus.UNSUPPORTED -> {
                label = "版本过旧"
                desc = "Shizuku 版本过旧，请更新到 v11 或更高版本。"
            }
        }
        shizukuStatusText.text = label
        shizukuDescText.text = desc
        shizukuDot.background = colorDot(
            when (status) {
                ShizukuStatus.AUTHORIZED -> R.color.tertiary
                ShizukuStatus.UNAUTHORIZED, ShizukuStatus.NOT_RUNNING -> R.color.error
                ShizukuStatus.NOT_INSTALLED, ShizukuStatus.UNSUPPORTED -> R.color.outline
            }
        )

        when (status) {
            ShizukuStatus.AUTHORIZED -> {
                shizukuActionRow.visibility = View.GONE
            }
            ShizukuStatus.UNAUTHORIZED -> {
                shizukuActionRow.visibility = View.VISIBLE
                shizukuActionBtn.visibility = View.VISIBLE
                shizukuActionBtn.text = "允许 Shizuku 权限"
                applyButtonStyle(shizukuActionBtn, ButtonStyle.TONAL)
                shizukuActionBtn.setOnClickListener {
                    RotationController.requestPermission()
                    setFeedback("请在 Shizuku 弹窗中允许授权", false)
                }
                shizukuOpenBtn.visibility = View.VISIBLE
                shizukuOpenBtn.setOnClickListener { openShizukuOrFallback() }
            }
            ShizukuStatus.NOT_RUNNING -> {
                shizukuActionRow.visibility = View.VISIBLE
                shizukuActionBtn.visibility = View.VISIBLE
                shizukuActionBtn.text = "打开 Shizuku"
                applyButtonStyle(shizukuActionBtn, ButtonStyle.TONAL)
                shizukuActionBtn.setOnClickListener { openShizukuOrFallback() }
                shizukuOpenBtn.visibility = View.GONE
            }
            ShizukuStatus.NOT_INSTALLED -> {
                shizukuActionRow.visibility = View.VISIBLE
                shizukuActionBtn.visibility = View.VISIBLE
                shizukuActionBtn.text = "查看安装指南"
                applyButtonStyle(shizukuActionBtn, ButtonStyle.TONAL)
                shizukuActionBtn.setOnClickListener { openSetupOrFeedback() }
                shizukuOpenBtn.visibility = View.GONE
            }
            ShizukuStatus.UNSUPPORTED -> {
                shizukuActionRow.visibility = View.VISIBLE
                shizukuActionBtn.visibility = View.VISIBLE
                shizukuActionBtn.text = "打开 Shizuku"
                applyButtonStyle(shizukuActionBtn, ButtonStyle.TONAL)
                shizukuActionBtn.setOnClickListener { openShizukuOrFallback() }
                shizukuOpenBtn.visibility = View.GONE
            }
        }
    }

    private fun refreshOverlay() {
        val running = OverlayService.isRunning
        val canDraw = Settings.canDrawOverlays(this)
        overlayStatusText.text = when {
            running -> "已开启"
            !canDraw -> "需要权限"
            else -> "未开启"
        }
        overlayDot.background = colorDot(
            when {
                running -> R.color.tertiary
                !canDraw -> R.color.outline
                else -> R.color.outline_variant
            }
        )
        when {
            running -> {
                overlayActionBtn.text = "关闭悬浮窗"
                applyButtonStyle(overlayActionBtn, ButtonStyle.OUTLINE)
                overlayActionBtn.setOnClickListener { stopOverlay() }
            }
            !canDraw -> {
                overlayActionBtn.text = "授予悬浮窗权限"
                applyButtonStyle(overlayActionBtn, ButtonStyle.TONAL)
                overlayActionBtn.setOnClickListener {
                    setFeedback("请允许「显示在其他应用上层」，返回后再开启", false)
                    requestOverlayPermission()
                }
            }
            else -> {
                overlayActionBtn.text = "开启悬浮窗"
                applyButtonStyle(overlayActionBtn, ButtonStyle.TONAL)
                overlayActionBtn.setOnClickListener { startOverlay() }
            }
        }
    }

    private fun setFeedback(message: String, isError: Boolean) {
        if (!::feedbackText.isInitialized) return
        feedbackText.text = if (message.isEmpty()) " " else message
        feedbackText.setTextColor(getColor(if (isError) R.color.error else R.color.on_surface_variant))
    }

    private fun rotateBy90() {
        if (busy) return
        if (RotationController.status(this) != ShizukuStatus.AUTHORIZED) {
            setFeedback("请先在下方完成 Shizuku 授权", true)
            return
        }
        val target = (RotationController.currentDisplayQuarter(this) + 1) % 4
        applyQuarter(target)
    }

    private fun applyQuarter(target: Int) {
        if (busy) return
        busy = true
        setFeedback("正在设置…", false)
        refreshUi()
        RotationController.setRotation(this, target) { error ->
            busy = false
            if (error == null) {
                setFeedback("已锁定为 ${target * 90}°", false)
                dial.confirmHaptic()
            } else {
                setFeedback("设置失败：$error", true)
            }
            refreshUi()
        }
    }

    private fun restoreAuto() {
        if (busy) return
        busy = true
        setFeedback("正在恢复自动旋转…", false)
        refreshUi()
        RotationController.restoreAuto(this) { error ->
            busy = false
            if (error == null) {
                setFeedback("已恢复自动旋转", false)
                resetBtn.confirmHaptic()
            } else {
                setFeedback("恢复失败：$error", true)
            }
            refreshUi()
        }
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        )
        try {
            startActivity(intent)
        } catch (_: Throwable) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$packageName"),
                    )
                )
            } catch (_: Throwable) {
                setFeedback("无法打开系统设置，请手动允许悬浮窗权限", true)
            }
        }
    }

    private fun startOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3001)
        }
        val intent = Intent(this, OverlayService::class.java).setAction(OverlayService.ACTION_START)
        try {
            startForegroundService(intent)
            setFeedback("正在开启悬浮窗…", false)
            handler.postDelayed({ refreshUi() }, 350)
        } catch (_: Throwable) {
            setFeedback("无法开启悬浮窗，请检查悬浮窗权限", true)
        }
    }

    private fun stopOverlay() {
        stopService(Intent(this, OverlayService::class.java))
        handler.postDelayed({
            if (!OverlayService.isRunning) setFeedback("悬浮窗已关闭", false)
            refreshUi()
        }, 250)
    }

    private fun openShizukuOrFallback() {
        if (!RotationController.openShizuku(this)) {
            setFeedback("无法打开 Shizuku，请手动打开", true)
        }
    }

    private fun openSetupOrFeedback() {
        if (!RotationController.openSetup(this)) {
            setFeedback("无法打开浏览器，请访问 shizuku.rikka.app", true)
        }
    }
}
