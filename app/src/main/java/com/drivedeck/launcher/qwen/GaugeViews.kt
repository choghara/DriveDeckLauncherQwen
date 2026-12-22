package com.drivedeck.launcher.qwen

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

// Circular gauge for speed, battery, etc.
class CircularGauge @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var value: Float = 0f
    var maxValue: Float = 100f
    var label: String = ""
    var unit: String = ""
    var color: Int = Color.parseColor("#60A5FA")

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(30, 96, 165, 250)
        strokeWidth = 12f
    }
    private val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.argb(180, 148, 163, 184)
        textSize = 24f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(width, height) / 2f - 20f

        fgPaint.color = color
        fgPaint.shader = SweepGradient(cx, cy, intArrayOf(color, Color.parseColor("#3B82F6"), color), null)

        canvas.drawCircle(cx, cy, radius, bgPaint)

        val angle = 270f * (value / maxValue)
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(rect, 135f, angle, false, fgPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = radius * 0.5f
        canvas.drawText("$value", cx, cy + 10f, textPaint)

        labelPaint.textSize = radius * 0.2f
        canvas.drawText(unit, cx, cy + radius * 0.4f, labelPaint)
    }
}

// Bar chart for performance graph
class BarChart @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var data: List<Float> = emptyList()
    var color: Int = Color.parseColor("#60A5FA")

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(0f, 0f, 0f, 1000f,
            intArrayOf(Color.parseColor("#60A5FA"), Color.parseColor("#3B82F6")),
            null, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val max = data.maxOrNull() ?: 1f
        val barWidth = w / data.size * 0.8f
        val spacing = w / data.size * 0.2f

        data.forEachIndexed { i, value ->
            val barHeight = (value / max) * h * 0.9f
            val x = i * (barWidth + spacing) + spacing / 2
            val y = h - barHeight
            canvas.drawRoundRect(x, y, x + barWidth, h, 4f, 4f, paint)
        }
    }
}
