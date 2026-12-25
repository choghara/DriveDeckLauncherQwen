package com.drivedeck.launcher.qwen

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.util.Calendar

class AnalogClockView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var dateText: String = ""

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hourHandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val minuteHandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val secondHandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val timeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dateTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cal = Calendar.getInstance()

    init {
        facePaint.style = Paint.Style.FILL
        ringPaint.style = Paint.Style.STROKE
        tickPaint.style = Paint.Style.STROKE
        hourHandPaint.style = Paint.Style.STROKE; hourHandPaint.strokeCap = Paint.Cap.ROUND; hourHandPaint.strokeWidth = 12f
        minuteHandPaint.style = Paint.Style.STROKE; minuteHandPaint.strokeCap = Paint.Cap.ROUND; minuteHandPaint.strokeWidth = 8f
        secondHandPaint.style = Paint.Style.STROKE; secondHandPaint.strokeCap = Paint.Cap.ROUND; secondHandPaint.strokeWidth = 3f
        hubPaint.style = Paint.Style.FILL
        pillPaint.style = Paint.Style.FILL
        timeTextPaint.textAlign = Paint.Align.CENTER; timeTextPaint.typeface = Typeface.MONOSPACE
        dateTextPaint.textAlign = Paint.Align.CENTER; dateTextPaint.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)

        // Smooth sweep for the second hand
        ValueAnimator.ofInt(0, 1).apply {
            duration = 1000
            repeatCount = ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { invalidate() }
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val size = minOf(measuredWidth, measuredHeight)
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        cal.setTimeInMillis(System.currentTimeMillis())
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(width, height) / 2f * 0.60f

        // Outer accent glow
        glowPaint.shader = RadialGradient(cx, cy, radius * 1.25f,
            intArrayOf(Color.argb(70, 255, 176, 32), Color.TRANSPARENT),
            floatArrayOf(0.78f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 1.25f, glowPaint)

        // Glass face (depth gradient)
        facePaint.shader = RadialGradient(cx, cy - radius * 0.4f, radius * 1.3f,
            intArrayOf(Color.argb(120, 18, 25, 38), Color.argb(120, 13, 19, 32)),
            null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, facePaint)

        // Top highlight arc
        ringPaint.color = Color.argb(90, 140, 160, 190)
        ringPaint.strokeWidth = 2f
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // 60 minute ticks + 12 hour ticks
        for (i in 0 until 60) {
            val angle = Math.toRadians((i * 6 - 90).toDouble())
            val major = i % 5 == 0
            val outer = radius - 10f
            val inner = if (major) radius - 26f else radius - 16f
            tickPaint.color = if (major) Color.parseColor("#FFB020") else Color.argb(120, 148, 163, 184)
            tickPaint.strokeWidth = if (major) 5f else 2f
            val x1 = (cx + inner * Math.cos(angle)).toFloat(); val y1 = (cy + inner * Math.sin(angle)).toFloat()
            val x2 = (cx + outer * Math.cos(angle)).toFloat(); val y2 = (cy + outer * Math.sin(angle)).toFloat()
            canvas.drawLine(x1, y1, x2, y2, tickPaint)
        }

        val hour = cal.get(Calendar.HOUR)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val ms = System.currentTimeMillis() % 1000 / 1000f

        // Hands (silver/white)
        hourHandPaint.color = Color.parseColor("#E8EEF6")
        minuteHandPaint.color = Color.parseColor("#FFFFFF")
        secondHandPaint.color = Color.parseColor("#A3E635")
        val hourA = Math.toRadians(((hour + minute / 60f) * 30 - 90).toDouble())
        val minA = Math.toRadians(((minute + second / 60f) * 6 - 90).toDouble())
        val secA = Math.toRadians(((second + ms) * 6 - 90).toDouble())
        drawHand(canvas, cx, cy, hourA, radius * 0.42f, hourHandPaint)
        drawHand(canvas, cx, cy, minA, radius * 0.62f, minuteHandPaint)
        drawHand(canvas, cx, cy, secA, radius * 0.72f, secondHandPaint)

        // Hub
        hubPaint.color = Color.parseColor("#A3E635"); canvas.drawCircle(cx, cy, 9f, hubPaint)
        hubPaint.color = Color.parseColor("#0F172A"); canvas.drawCircle(cx, cy, 4f, hubPaint)

        // Center digital pill (time + date) — drawn with translucent backdrop so it reads over hands
        val pillW = radius * 1.1f
        val pillH = radius * 0.5f
        val pillTop = cy - pillH / 2f + radius * 0.18f
        pillPaint.color = Color.argb(150, 15, 23, 42)
        canvas.drawRoundRect(RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + pillH), 18f, 18f, pillPaint)
        pillPaint.color = Color.argb(120, 96, 165, 250)
        pillPaint.style = Paint.Style.STROKE; pillPaint.strokeWidth = 2f
        canvas.drawRoundRect(RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + pillH), 18f, 18f, pillPaint)
        pillPaint.style = Paint.Style.FILL

        timeTextPaint.color = Color.parseColor("#FFB020")
        timeTextPaint.textSize = pillH * 0.46f
        canvas.drawText(String.format("%02d:%02d:%02d", hour, minute, second), cx, pillTop + pillH * 0.5f, timeTextPaint)
        dateTextPaint.color = Color.argb(200, 148, 163, 184)
        dateTextPaint.textSize = pillH * 0.26f
        canvas.drawText(dateText, cx, pillTop + pillH * 0.86f, dateTextPaint)
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, angle: Double, length: Float, paint: Paint) {
        val ex = (cx + length * Math.cos(angle)).toFloat()
        val ey = (cy + length * Math.sin(angle)).toFloat()
        canvas.drawLine(cx, cy, ex, ey, paint)
    }
}
