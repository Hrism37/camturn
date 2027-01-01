package com.hrism37.camturn

import android.content.Context
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.TextView

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class FloatingPanel(context: Context) : LinearLayout(context) {

    var onRotate: ((Int) -> Unit)? = null
    var onAuto: (() -> Unit)? = null
    var onClose: (() -> Unit)? = null
    var onDrag: ((Int, Int) -> Unit)? = null

    private val dial: DirectionDialView
    private val angleText: TextView
    private val lockText: TextView
    private val messageText: TextView
    private val autoButton: TextView
    private val directionButtons = ArrayList<TextView>()
    private val handler = Handler(Looper.getMainLooper())

    private var baselineMessage = ""
    private var baselineIsError = false
    private var lastQuarter = -1

    private lateinit var revertRunnable: Runnable

    init {
        orientation = VERTICAL
        background = context.getDrawable(R.drawable.bg_overlay_panel)
        elevation = dp(8).toFloat()
        setPadding(dp(12), dp(8), dp(12), dp(12))

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val handle = ImageView(context).apply {
            setImageResource(R.drawable.ic_drag_handle)
            imageTintList = ColorStateList.valueOf(context.getColor(R.color.on_surface_variant))
            contentDescription = "拖动悬浮窗"
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val pad = dp(10)
            setPadding(pad, pad, pad, pad)
        }
        header.addView(handle, LayoutParams(dp(44), dp(44)).apply { marginStart = -dp(6) })
        header.addView(
            TextView(context).apply {
                text = "显示方向"
                textSize = 13f
                setTextColor(context.getColor(R.color.on_surface))
                setTypeface(typeface, android.graphics.Typeface.DEFAULT_BOLD)
            },
            LayoutParams(0, WRAP, 1f).apply { marginStart = dp(2) },
        )
        val close = ImageView(context).apply {
            setImageResource(R.drawable.ic_close)
            imageTintList = ColorStateList.valueOf(context.getColor(R.color.on_surface_variant))
            background = context.getDrawable(R.drawable.bg_icon_button)
            contentDescription = "关闭悬浮窗"
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            isClickable = true
            isFocusable = true
            val pad = dp(10)
            setPadding(pad, pad, pad, pad)
        }
        close.setOnClickListener { onClose?.invoke() }
        header.addView(close, LayoutParams(dp(44), dp(44)).apply { marginEnd = -dp(8) })
        addView(header, LayoutParams(MATCH, WRAP))

        handle.setOnTouchListener(object : View.OnTouchListener {
            private var lastX = 0f
            private var lastY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        lastX = event.rawX
                        lastY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - lastX).toInt()
                        val dy = (event.rawY - lastY).toInt()
                        if (dx != 0 || dy != 0) {
                            onDrag?.invoke(dx, dy)
                            lastX = event.rawX
                            lastY = event.rawY
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true
                }
                return false
            }
        })

        val body = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        dial = DirectionDialView(context)
        body.addView(dial, LayoutParams(dp(68), dp(68)))
        val statusColumn = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        angleText = TextView(context).apply {
            text = "0°"
            textSize = 26f
            setTextColor(context.getColor(R.color.on_surface))
            setTypeface(typeface, android.graphics.Typeface.DEFAULT_BOLD)
            fontFeatureSettings = "tnum"
        }
        lockText = TextView(context).apply {
            text = "自动旋转"
            textSize = 12f
            setTextColor(context.getColor(R.color.on_surface_variant))
        }
        statusColumn.addView(angleText, LayoutParams(WRAP, WRAP))
        statusColumn.addView(lockText, LayoutParams(WRAP, WRAP).apply { topMargin = dp(1) })
        body.addView(statusColumn, LayoutParams(0, WRAP, 1f))
        addView(body, LayoutParams(MATCH, WRAP).apply { topMargin = dp(2) })

        messageText = TextView(context).apply {
            text = ""
            textSize = 11f
            setTextColor(context.getColor(R.color.on_surface_variant))
            minHeight = dp(16)
            maxLines = 2
            setLineSpacing(0f, 1.2f)
        }
        addView(messageText, LayoutParams(MATCH, WRAP).apply { topMargin = dp(2) })
        revertRunnable = Runnable {
            if (isAttachedToWindow) {
                messageText.text = baselineMessage
                messageText.setTextColor(
                    context.getColor(if (baselineIsError) R.color.error else R.color.on_surface_variant)
                )
            }
        }

        val directionRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
        }
        for (i in 0..3) {
            val button = TextView(context).apply {
                text = "${i * 90}°"
                textSize = 14f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                accessibilityClassName = "android.widget.Button"
                minHeight = dp(48)
                setPadding(0, 0, 0, 0)
                setOnClickListener { onRotate?.invoke(i) }
            }
            directionButtons.add(button)
            directionRow.addView(
                button,
                LayoutParams(0, dp(48), 1f).apply {
                    if (i < 3) marginEnd = dp(6)
                },
            )
        }
        addView(directionRow, LayoutParams(MATCH, WRAP).apply { topMargin = dp(6) })

        autoButton = TextView(context).apply {
            text = "自动旋转"
            textSize = 14f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            accessibilityClassName = "android.widget.Button"
            minHeight = dp(48)
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { onAuto?.invoke() }
        }
        addView(autoButton, LayoutParams(MATCH, dp(48)).apply { topMargin = dp(6) })
    }

    fun update(quarter: Int, auto: Boolean, status: ShizukuStatus) {
        handler.removeCallbacks(revertRunnable)
        val animate = lastQuarter != -1 && lastQuarter != quarter
        dial.setState(quarter, locked = !auto, animate = animate)
        lastQuarter = quarter
        angleText.text = "${quarter * 90}°"
        lockText.text = if (auto) "自动旋转" else "已锁定"

        val authorized = status == ShizukuStatus.AUTHORIZED
        directionButtons.forEachIndexed { i, button ->
            val selected = !auto && i == quarter
            button.background = context.getDrawable(
                if (selected) R.drawable.bg_button_primary else R.drawable.bg_button_tonal
            )
            button.setTextColor(
                context.getColor(if (selected) R.color.on_primary else R.color.on_surface)
            )
            button.setEnabledState(authorized)
            button.contentDescription = buildString {
                append(i * 90)
                append(" 度")
                if (selected) append("，当前已锁定")
            }
        }
        autoButton.text = if (auto) "自动旋转已开启" else "恢复自动旋转"
        autoButton.background = context.getDrawable(R.drawable.bg_button_tonal)
        autoButton.setTextColor(context.getColor(R.color.on_surface))
        autoButton.setEnabledState(authorized && !auto)

        baselineIsError = !authorized
        baselineMessage = when (status) {
            ShizukuStatus.AUTHORIZED -> "Shizuku 已连接"
            ShizukuStatus.UNAUTHORIZED -> "请先在旋镜中允许 Shizuku 权限"
            ShizukuStatus.NOT_RUNNING -> "请先启动 Shizuku 服务"
            ShizukuStatus.NOT_INSTALLED -> "请先安装 Shizuku"
            ShizukuStatus.UNSUPPORTED -> "请更新 Shizuku 到 v11 或更高版本"
        }
        messageText.text = baselineMessage
        messageText.setTextColor(
            context.getColor(if (baselineIsError) R.color.error else R.color.on_surface_variant)
        )
    }

    fun showMessage(message: String, isError: Boolean = false) {
        if (!isAttachedToWindow) return
        handler.removeCallbacks(revertRunnable)
        messageText.text = message
        messageText.setTextColor(
            context.getColor(if (isError) R.color.error else R.color.on_surface)
        )
        handler.postDelayed(revertRunnable, 2200)
    }

    fun confirmHaptic() {
        dial.confirmHaptic()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
