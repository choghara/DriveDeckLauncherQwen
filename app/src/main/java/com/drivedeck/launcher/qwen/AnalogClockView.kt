package com.drivedeck.launcher.qwen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.util.Calendar

class AnalogClockView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hourHandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val minuteHandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val secondHandPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val timeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cal = Calendar.getInstance()

    init {
        facePaint.style = Paint.Style.FILL
        dotPaint.style = Paint.Style.FILL
        hourHandPaint.style = Paint.Style.STROKE
        hourHandPaint.strokeCap = Paint.Cap.ROUND
        hourHandPaint.strokeWidth = 14f
        minuteHandPaint.style = Paint.Style.STROKE
        minuteHandPaint.strokeCap = Paint.Cap.ROUND
        minuteHandPaint.strokeWidth = 10f
        secondHandPaint.style = Paint.Style.STROKE
        secondHandPaint.strokeCap = Paint.Cap.ROUND
        secondHandPaint.strokeWidth = 4f
        centerPaint.style = Paint.Style.FILL
        timeTextPaint.textAlign = Paint.Align.CENTER
        timeTextPaint.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        cal.setTimeInMillis(System.currentTimeMillis())
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) / 2f - 20f

        // Glass face with subtle gradient
        val faceShader = LinearGradient(cx, cy - radius, cx, cy + radius,
            intArrayOf(Color.argb(60, 30, 41, 59), Color.argb(30, 15, 23, 42)),
            null, Shader.TileMode.CLAMP)
        facePaint.shader = faceShader
        canvas.drawCircle(cx, cy, radius, facePaint)

        // Outer ring
        facePaint.shader = null
        facePaint.color = Color.argb(80, 96, 165, 250)
        facePaint.style = Paint.Style.STROKE
        facePaint.strokeWidth = 2f
        canvas.drawCircle(cx, cy, radius, facePaint)

        // 12 hour dots
        dotPaint.color = Color.parseColor("#60A5FA")
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val x = (cx + (radius - 18f) * Math.cos(angle)).toFloat()
            val y = (cy + (radius - 18f) * Math.sin(angle)).toFloat()
            val dotSize = if (i % 3 == 0) 8f else 4f
            canvas.drawCircle(x, y, dotSize, dotPaint)
        }

        val hour = cal.get(Calendar.HOUR)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)

        // Hour hand
        val hourAngle = Math.toRadians(((hour + minute / 60f) * 30 - 90).toDouble())
        drawHand(canvas, cx, cy, hourAngle, radius * 0.5f, hourHandPaint)

        // Minute hand
        val minAngle = Math.toRadians(((minute + second / 60f) * 6 - 90).toDouble())
        drawHand(canvas, cx, cy, minAngle, radius * 0.75f, minuteHandPaint)

        // Second hand (accent color)
        secondHandPaint.color = Color.parseColor("#FBBF24")
        val secAngle = Math.toRadians((second * 6 - 90).toDouble())
        drawHand(canvas, cx, cy, secAngle, radius * 0.85f, secondHandPaint)

        // Center dot
        centerPaint.color = Color.parseColor("#FBBF24")
        canvas.drawCircle(cx, cy, 8f, centerPaint)
        centerPaint.color = Color.WHITE
        canvas.drawCircle(cx, cy, 3f, centerPaint)
        
        // Digital time in center (scientific calculator style)
        timeTextPaint.typeface = Typeface.MONOSPACE
        timeTextPaint.color = Color.parseColor("#60A5FA")
        timeTextPaint.textSize = radius * 0.22f
        val timeStr = String.format("%02d:%02d:%02d", hour, minute, second)
        canvas.drawText(timeStr, cx, cy + radius * 0.35f, timeTextPaint)

        // Digital time at bottom of clock face
        timeTextPaint.color = Color.argb(180, 248, 250, 252)
        timeTextPaint.textSize = radius * 0.18f
        val timeStr = String.format("%02d:%02d", hour.coerceAtLeast(1).let { if (hour == 0) 12 else hour }, minute)
        canvas.drawText(timeStr, cx, cy + radius * 0.45f, timeTextPaint)
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, angle: Double, length: Float, paint: Paint) {
        val endX = (cx + length * Math.cos(angle)).toFloat()
        val endY = (cy + length * Math.sin(angle)).toFloat()
        canvas.drawLine(cx, cy, endX, endY, paint)
    }
}
