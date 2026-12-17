package com.aurox.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object UiKit {
    const val INK = "#18181B"
    const val MUTED = "#52525B"
    const val PAPER = "#FAF8F2"
    const val CARD = "#FFFFFF"
    const val ACCENT_BLUE = "#1D4ED8"
    const val ACCENT_GREEN = "#15803D"
    const val ACCENT_RED = "#B91C1C"
    const val ACCENT_AMBER = "#B45309"

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun sketchBg(
        fillHex: String = CARD,
        strokeHex: String = INK,
        strokeDp: Int = 2,
        radiusDp: Int = 10,
        context: Context? = null
    ): GradientDrawable {
        val strokePx = if (context != null) dp(context, strokeDp) else strokeDp * 3
        val radiusPx = if (context != null) dp(context, radiusDp).toFloat() else radiusDp * 3f
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.parseColor(fillHex))
            setStroke(strokePx, Color.parseColor(strokeHex))
            cornerRadius = radiusPx
        }
    }

    fun screenContainer(c: Context): ScrollView = ScrollView(c).apply {
        setBackgroundColor(Color.parseColor(PAPER))
        isFillViewport = true
    }

    fun pageColumn(c: Context): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        val p = dp(c, 16)
        setPadding(p, p, p, dp(c, 28))
    }

    fun sketchCard(c: Context, fillHex: String = CARD): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = sketchBg(fillHex = fillHex, strokeHex = INK, strokeDp = 2, radiusDp = 12, context = c)
        val p = dp(c, 14)
        setPadding(p, p, p, p)
    }

    fun titleText(c: Context, text: String, sizeSp: Float = 22f): TextView = TextView(c).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(Color.parseColor(INK))
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }

    fun bodyText(c: Context, text: String, sizeSp: Float = 14f, colorHex: String = MUTED): TextView = TextView(c).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(Color.parseColor(colorHex))
        typeface = Typeface.MONOSPACE
        setLineSpacing(dp(c, 3).toFloat(), 1.1f)
    }

    fun sketchInput(c: Context, hint: String, singleLine: Boolean = true): EditText = EditText(c).apply {
        this.hint = hint
        textSize = 14f
        setTextColor(Color.parseColor(INK))
        setHintTextColor(Color.parseColor("#71717A"))
        typeface = Typeface.MONOSPACE
        isSingleLine = singleLine
        background = sketchBg(fillHex = "#FFFDF9", strokeHex = INK, strokeDp = 2, radiusDp = 8, context = c)
        val h = dp(c, 12)
        val v = dp(c, 10)
        setPadding(h, v, h, v)
    }

    fun sketchButton(c: Context, label: String, accentHex: String = INK, onClick: () -> Unit): Button = Button(c).apply {
        text = label
        textSize = 13f
        setTextColor(Color.parseColor("#FFFFFF"))
        typeface = Typeface.MONOSPACE
        isAllCaps = false
        gravity = Gravity.CENTER
        background = sketchBg(fillHex = accentHex, strokeHex = INK, strokeDp = 2, radiusDp = 8, context = c)
        setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10))
        setOnClickListener { onClick() }
    }

    fun spacer(c: Context, heightDp: Int): View = View(c).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp))
    }
}
