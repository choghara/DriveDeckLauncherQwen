package com.drivedeck.launcher.qwen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class CockpitDialView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var progress: Float = 0f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val divPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val R = minOf(width, height) / 2f * 0.96f
        val innerR = R * 0.66f

        ringPaint.style = Paint.Style.FILL
        ringPaint.shader = RadialGradient(cx, cy, R,
            intArrayOf(Color.parseColor("#4a4f55"), Color.parseColor("#2b2f34"), Color.parseColor("#141619")),
            floatArrayOf(0.60f, 0.86f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, R, ringPaint)

        divPaint.style = Paint.Style.STROKE
        divPaint.color = Color.parseColor("#0c0e10")
        divPaint.strokeWidth = 4f
        for (i in 0 until 6) {
            val a = Math.toRadians((-90 + i * 60).toDouble())
            val x1 = (cx + innerR * Math.cos(a)).toFloat(); val y1 = (cy + innerR * Math.sin(a)).toFloat()
            val x2 = (cx + R * Math.cos(a)).toFloat(); val y2 = (cy + R * Math.sin(a)).toFloat()
            canvas.drawLine(x1, y1, x2, y2, divPaint)
        }

        tickPaint.color = Color.parseColor("#D4E157")
        val ticks = (progress * 60).toInt()
        for (t in 0 until ticks) {
            val deg = -220f + t * (260f / 60f)
            canvas.save()
            canvas.rotate(deg, cx, cy)
            canvas.drawRect(cx - 2.5f, cy - R * 0.995f, cx + 2.5f, cy - R * 0.93f, tickPaint)
            canvas.restore()
        }

        facePaint.style = Paint.Style.FILL
        facePaint.shader = RadialGradient(cx, cy - innerR * 0.3f, innerR * 1.4f,
            intArrayOf(Color.parseColor("#22262c"), Color.parseColor("#0a0c0e")),
            null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, innerR, facePaint)

        rimPaint.style = Paint.Style.STROKE
        rimPaint.color = Color.parseColor("#e6e6e6")
        rimPaint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, innerR, rimPaint)
    }
}
