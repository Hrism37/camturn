package com.hrism37.camturn

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

/**
 * 主界面的方向表盘：用指针位置表示当前显示方向。
 * 指针旋转有 240ms 的减速动画，并通过圆环粗细和文字同时表达锁定/自动状态。
 */
class DirectionDialView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 2f * density
    }
    private val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pointerStemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 3f * density
    }

    private val primaryColor = context.getColor(R.color.primary)
    private val outlineVariantColor = context.getColor(R.color.outline_variant)
    private val outlineColor = context.getColor(R.color.outline)
    private val onSurfaceVariantColor = context.getColor(R.color.on_surface_variant)

    private var animatedDegrees = 0f
    private var locked = false
    private var animator: ValueAnimator? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "当前显示方向 0 度，自动旋转"
    }

    fun setState(quarter: Int, locked: Boolean, animate: Boolean) {
        val q = ((quarter % 4) + 4) % 4
        val desired = q * 90f
        val current = animatedDegrees
        // 取最短路径；在动画中途被再次调用时，从当前呈现位置继续，不跳变。
        val delta = ((desired - current + 540f) % 360f) - 180f
        val target = current + delta
        this.locked = locked
        contentDescription = "当前显示方向 ${q * 90} 度，" + if (locked) "已锁定" else "自动旋转"
        animator?.cancel()
        if (!animate || delta == 0f) {
            animatedDegrees = desired
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(current, target).apply {
            duration = 240L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                animatedDegrees = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val radius = min(w, h) / 2f - 12f * density

        ringPaint.color = if (locked) primaryColor else outlineVariantColor
        ringPaint.strokeWidth = (if (locked) 3f else 2f) * density
        canvas.drawCircle(cx, cy, radius, ringPaint)

        for (i in 0 until 4) {
            canvas.save()
            canvas.rotate(i * 90f, cx, cy)
            tickPaint.color = if (locked) primaryColor else outlineColor
            val tickLength = if (i == 0) 7f else 5f
            canvas.drawLine(
                cx,
                cy - radius - 3f * density,
                cx,
                cy - radius - (3f + tickLength) * density,
                tickPaint,
            )
            canvas.restore()
        }

        canvas.save()
        canvas.rotate(animatedDegrees, cx, cy)
        val color = if (locked) primaryColor else onSurfaceVariantColor
        pointerPaint.color = color
        pointerStemPaint.color = color
        canvas.drawCircle(cx, cy - radius + 10f * density, 4.5f * density, pointerPaint)
        canvas.drawLine(
            cx,
            cy - radius + 17f * density,
            cx,
            cy - radius + 30f * density,
            pointerStemPaint,
        )
        canvas.restore()
    }
}
