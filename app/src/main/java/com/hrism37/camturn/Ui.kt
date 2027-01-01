package com.hrism37.camturn

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Button
import android.widget.TextView

internal enum class ButtonStyle { PRIMARY, TONAL, OUTLINE, TEXT }

internal fun Context.dp(value: Int): Int =
    (value * resources.displayMetrics.density + 0.5f).toInt()

/** The platform View setter is hidden; expose button semantics through a delegate. */
internal fun View.asAccessibilityButton() {
    accessibilityDelegate = object : View.AccessibilityDelegate() {
        override fun getAccessibilityClassName(host: View): CharSequence = Button::class.java.name
    }
}

private fun Context.sans(medium: Boolean): Typeface =
    Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)

internal fun Context.textView(
    text: String,
    sizeSp: Float,
    colorRes: Int,
    medium: Boolean = false,
): TextView = TextView(this).apply {
    this.text = text
    textSize = sizeSp
    setTextColor(getColor(colorRes))
    typeface = sans(medium)
    includeFontPadding = false
}

internal fun Context.button(text: String, style: ButtonStyle): TextView = TextView(this).apply {
    this.text = text
    textSize = if (style == ButtonStyle.TEXT) 14f else 15f
    typeface = sans(true)
    gravity = Gravity.CENTER
    includeFontPadding = false
    isClickable = true
    isFocusable = true
    asAccessibilityButton()
    minimumHeight = dp(if (style == ButtonStyle.TEXT) 48 else 52)
    minimumWidth = dp(if (style == ButtonStyle.TEXT) 0 else 132)
    applyButtonStyle(style)
}

internal fun TextView.applyButtonStyle(style: ButtonStyle) {
    val ctx = context
    when (style) {
        ButtonStyle.PRIMARY -> {
            setBackgroundResource(R.drawable.bg_button_primary)
            setTextColor(ctx.getColor(R.color.on_primary))
        }
        ButtonStyle.TONAL -> {
            setBackgroundResource(R.drawable.bg_button_tonal)
            setTextColor(ctx.getColor(R.color.on_primary_container))
        }
        ButtonStyle.OUTLINE -> {
            setBackgroundResource(R.drawable.bg_button_outline)
            setTextColor(ctx.getColor(R.color.on_surface))
        }
        ButtonStyle.TEXT -> {
            setBackgroundResource(R.drawable.bg_button_text)
            setTextColor(ctx.getColor(R.color.primary))
        }
    }
    val horizontal = if (style == ButtonStyle.TEXT) 12 else 18
    val vertical = if (style == ButtonStyle.TEXT) 8 else 12
    setPadding(ctx.dp(horizontal), ctx.dp(vertical), ctx.dp(horizontal), ctx.dp(vertical))
}

internal fun TextView.setStartIcon(iconRes: Int, tintColorRes: Int, sizeDp: Int = 20) {
    val icon = context.getDrawable(iconRes)?.mutate()
    val size = context.dp(sizeDp)
    icon?.setBounds(0, 0, size, size)
    icon?.setTint(context.getColor(tintColorRes))
    setCompoundDrawablesRelative(icon, null, null, null)
    compoundDrawablePadding = context.dp(8)
}

internal fun View.setEnabledState(enabled: Boolean) {
    isEnabled = enabled
    alpha = if (enabled) 1f else 0.38f
}

internal fun Context.colorDot(colorRes: Int): Drawable = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(getColor(colorRes))
}

internal fun Context.roundedRippleBackground(
    colorRes: Int,
    radiusDp: Int,
    rippleColorRes: Int = R.color.ripple_primary,
): Drawable {
    val radius = dp(radiusDp).toFloat()
    val content = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(getColor(colorRes))
        cornerRadius = radius
    }
    val mask = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(0xFFFFFFFF.toInt())
        cornerRadius = radius
    }
    return RippleDrawable(ColorStateList.valueOf(getColor(rippleColorRes)), content, mask)
}

internal fun View.confirmHaptic() {
    val constant = if (Build.VERSION.SDK_INT >= 30) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    performHapticFeedback(constant)
}
