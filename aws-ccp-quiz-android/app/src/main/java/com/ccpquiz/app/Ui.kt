package com.ccpquiz.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

object Palette {
    val NAVY = Color.parseColor("#232F3E")
    val ORANGE = Color.parseColor("#FF9900")
    val BG = Color.parseColor("#F2F3F5")
    val CARD = Color.WHITE
    val TEXT = Color.parseColor("#16191F")
    val MUTED = Color.parseColor("#5F6B7A")
    val BORDER = Color.parseColor("#D5DBDB")

    val GREEN = Color.parseColor("#1D8102")
    val GREEN_BG = Color.parseColor("#E9F7E4")
    val RED = Color.parseColor("#D13212")
    val RED_BG = Color.parseColor("#FDECEA")
    val GREY_BG = Color.parseColor("#F7F8F8")
}

fun Context.dp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.rounded(fill: Int, stroke: Int = 0, strokeDp: Int = 0, radiusDp: Int = 12): GradientDrawable =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeDp > 0) setStroke(dp(strokeDp), stroke)
    }

fun Context.ripple(fill: Int, stroke: Int = 0, strokeDp: Int = 0, radiusDp: Int = 12) =
    RippleDrawable(
        ColorStateList.valueOf(Color.parseColor("#22000000")),
        rounded(fill, stroke, strokeDp, radiusDp),
        null
    )

fun Context.text(
    s: CharSequence,
    sizeSp: Float = 16f,
    color: Int = Palette.TEXT,
    bold: Boolean = false
) = TextView(this).apply {
    text = s
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(color)
    if (bold) typeface = Typeface.DEFAULT_BOLD
    setLineSpacing(0f, 1.15f)
}

fun Context.button(label: String, fill: Int, textColor: Int, onClick: () -> Unit) =
    TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        background = ripple(fill, radiusDp = 24)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

fun Context.chip(label: String, fill: Int, textColor: Int) = text(label, 12f, textColor, true).apply {
    background = rounded(fill, radiusDp = 12)
    setPadding(dp(10), dp(4), dp(10), dp(4))
}

fun vertical(context: Context) = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
fun horizontal(context: Context) = LinearLayout(context).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
}

fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
fun wrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
fun weighted(w: Float = 1f) = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w)

fun LinearLayout.LayoutParams.margins(ctx: Context, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0) = apply {
    setMargins(ctx.dp(l), ctx.dp(t), ctx.dp(r), ctx.dp(b))
}

/** Navy header bar used at the top of each screen. */
fun Context.header(title: String, subtitle: String? = null): View = vertical(this).apply {
    setBackgroundColor(Palette.NAVY)
    setPadding(dp(20), dp(18), dp(20), dp(18))
    addView(text(title, 22f, Color.WHITE, true))
    if (subtitle != null) addView(text(subtitle, 14f, Color.parseColor("#C9D1D9")).apply {
        setPadding(0, dp(4), 0, 0)
    })
}
