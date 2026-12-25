package com.drivedeck.launcher.qwen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View

class CockpitDialView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var progress: Float = 0f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }

    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val metal = Paint(Paint.ANTI_ALIAS_FLAG)
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bevel = Paint(Paint.ANTI_ALIAS_FLAG)
    private val div = Paint(Paint.ANTI_ALIAS_FLAG)
    private val divHi = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dash = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG)
    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerTick = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height / 2f
        val half = minOf(width, height) / 2f
        val metalR = half * 0.94f
        val innerR = metalR * 0.66f
        val dashR = half * 0.995f

        shadow.color = Color.argb(150, 0, 0, 0)
        canvas.drawCircle(cx, cy + half * 0.02f, metalR + half * 0.02f, shadow)

        val sweep = SweepGradient(cx, cy,
            intArrayOf(Color.parseColor("#787d82"), Color.parseColor("#3f4449"),
                Color.parseColor("#6a6f74"), Color.parseColor("#2b2f34"), Color.parseColor("#787d82")),
            floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f))
        val m = Matrix(); m.setRotate(-90f, cx, cy); sweep.setLocalMatrix(m)
        metal.shader = sweep
        canvas.drawCircle(cx, cy, metalR, metal)
        metal.shader = null

        brush.style = Paint.Style.STROKE
        var rr = innerR
        var i = 0
        while (rr < metalR) {
            brush.color = if (i % 2 == 0) Color.argb(14, 255, 255, 255) else Color.argb(16, 0, 0, 0)
            brush.strokeWidth = 1f
            canvas.drawCircle(cx, cy, rr, brush)
            rr += 2f; i++
        }

        bevel.style = Paint.Style.STROKE
        bevel.strokeWidth = 3f
        bevel.shader = LinearGradient(cx, cy - metalR, cx, cy + metalR,
            intArrayOf(Color.parseColor("#9aa0a5"), Color.parseColor("#14161a")), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, metalR - 1.5f, bevel)
        bevel.shader = null

        div.style = Paint.Style.STROKE
        divHi.style = Paint.Style.STROKE
        for (k in 0 until 6) {
            val a = Math.toRadians((-90 + k * 60).toDouble())
            val ca = Math.cos(a).toFloat(); val sa = Math.sin(a).toFloat()
            div.color = Color.parseColor("#0c0e10"); div.strokeWidth = 4f
            canvas.drawLine(cx + innerR * ca, cy + innerR * sa, cx + metalR * ca, cy + metalR * sa, div)
            divHi.color = Color.argb(110, 200, 205, 210); divHi.strokeWidth = 1.5f
            val ox = -sa * 2.5f; val oy = ca * 2.5f
            canvas.drawLine(cx + innerR * ca + ox, cy + innerR * sa + oy, cx + metalR * ca + ox, cy + metalR * sa + oy, divHi)
        }

        dash.style = Paint.Style.STROKE
        dash.color = Color.parseColor("#3a3f44")
        dash.strokeWidth = 3f
        dash.pathEffect = DashPathEffect(floatArrayOf(4f, 6f), 0f)
        val dp = Path(); dp.addCircle(cx, cy, dashR, Path.Direction.CW)
        canvas.drawPath(dp, dash)
        dash.pathEffect = null

        tick.color = Color.parseColor("#D4E157")
        val outerTicks = (progress * 72).toInt()
        for (t in 0 until outerTicks) {
            val deg = -90f - t * (360f / 72f)
            canvas.save(); canvas.rotate(deg, cx, cy)
            canvas.drawRect(cx - 2f, cy - dashR - 1f, cx + 2f, cy - dashR + 5f, tick)
            canvas.restore()
        }

        face.shader = RadialGradient(cx, cy - innerR * 0.35f, innerR * 1.5f,
            intArrayOf(Color.parseColor("#23272c"), Color.parseColor("#08090b")), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, innerR, face)
        face.shader = null

        innerTick.color = Color.parseColor("#D4E157")
        val it = (progress * 48).toInt()
        for (t in 0 until it) {
            val deg = 135f + t * (270f / 48f)
            canvas.save(); canvas.rotate(deg, cx, cy)
            canvas.drawRect(cx - 2f, cy - innerR * 0.90f, cx + 2f, cy - innerR * 0.78f, innerTick)
            canvas.restore()
        }

        rim.style = Paint.Style.STROKE
        rim.color = Color.parseColor("#f2f2f2")
        rim.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, innerR, rim)
    }
}
