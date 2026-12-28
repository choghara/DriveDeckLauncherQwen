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
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class CockpitDialView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var progress: Float = 0f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }
    var onSegment: ((Int) -> Unit)? = null

    private val centers = doubleArrayOf(-120.0, -60.0, 180.0, 0.0, 120.0, 60.0)
    private var pressed = -1

    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val metal = Paint(Paint.ANTI_ALIAS_FLAG)
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private val seg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val segEdge = Paint(Paint.ANTI_ALIAS_FLAG)
    private val segHi = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dash = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG)
    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerTick = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun metalR() = minOf(width, height) / 2f * 0.94f
    private fun innerR() = metalR() * 0.66f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height / 2f
        val half = minOf(width, height) / 2f
        val mR = metalR(); val iR = innerR(); val dashR = half * 0.995f

        shadow.color = Color.argb(160, 0, 0, 0)
        canvas.drawCircle(cx, cy + half * 0.02f, mR + half * 0.02f, shadow)

        val sweep = SweepGradient(cx, cy,
            intArrayOf(Color.parseColor("#787d82"), Color.parseColor("#3f4449"),
                Color.parseColor("#6a6f74"), Color.parseColor("#2b2f34"), Color.parseColor("#787d82")),
            floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f))
        val mtx = Matrix(); mtx.setRotate(-90f, cx, cy); sweep.setLocalMatrix(mtx)
        metal.shader = sweep
        canvas.drawCircle(cx, cy, mR, metal)
        metal.shader = null

        // six seamless annular sector keys
        for (i in 0 until 6) {
            val a0 = (centers[i] - 29.0).toFloat()
            val a1 = (centers[i] + 29.0).toFloat()
            val p = Path()
            p.arcTo(RectF(cx - mR, cy - mR, cx + mR, cy + mR), a0, a1 - a0)
            p.arcTo(RectF(cx - iR, cy - iR, cx + iR, cy + iR), a1, -(a1 - a0))
            p.close()
            val dim = if (i % 2 == 0) 1f else 0.9f
            seg.shader = RadialGradient(cx, cy, mR,
                intArrayOf(shade(0x2b2f34, dim), shade(0x4a4f54, dim), shade(0x6e7378, dim)),
                floatArrayOf(iR / mR, 0.82f, 1f), Shader.TileMode.CLAMP)
            canvas.drawPath(p, seg)
            seg.shader = null
            if (pressed == i) {
                seg.color = Color.argb(70, 212, 225, 87)
                canvas.drawPath(p, seg)
            }
            segEdge.style = Paint.Style.STROKE
            segEdge.color = Color.parseColor("#0c0e10"); segEdge.strokeWidth = 3f
            canvas.drawPath(p, segEdge)
            segHi.style = Paint.Style.STROKE
            segHi.color = Color.argb(90, 220, 225, 230); segHi.strokeWidth = 1.5f
            canvas.drawArc(RectF(cx - mR + 3, cy - mR + 3, cx + mR - 3, cy + mR - 3), a0 + 1, a1 - a0 - 2, false, segHi)

            val rm = (mR + iR) / 2f
            val a = Math.toRadians(centers[i])
            drawGlyph(canvas, i, (cx + rm * cos(a)).toFloat(), (cy + rm * sin(a)).toFloat(), mR * 0.16f)
        }

        brush.style = Paint.Style.STROKE
        var rr = iR; var k = 0
        while (rr < mR) {
            brush.color = if (k % 2 == 0) Color.argb(10, 255, 255, 255) else Color.argb(12, 0, 0, 0)
            brush.strokeWidth = 1f
            canvas.drawCircle(cx, cy, rr, brush)
            rr += 2.5f; k++
        }

        dash.style = Paint.Style.STROKE
        dash.color = Color.parseColor("#3a3f44"); dash.strokeWidth = 3f
        dash.pathEffect = DashPathEffect(floatArrayOf(4f, 6f), 0f)
        val dp = Path(); dp.addCircle(cx, cy, dashR, Path.Direction.CW)
        canvas.drawPath(dp, dash)
        dash.pathEffect = null

        tick.color = Color.parseColor("#D4E157")
        val ot = (progress * 72).toInt()
        for (t in 0 until ot) {
            canvas.save(); canvas.rotate(-90f - t * (360f / 72f), cx, cy)
            canvas.drawRect(cx - 2f, cy - dashR - 1f, cx + 2f, cy - dashR + 5f, tick)
            canvas.restore()
        }

        face.shader = RadialGradient(cx, cy - iR * 0.35f, iR * 1.5f,
            intArrayOf(Color.parseColor("#23272c"), Color.parseColor("#08090b")), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, iR, face)
        face.shader = null

        innerTick.color = Color.parseColor("#D4E157")
        val it = (progress * 48).toInt()
        for (t in 0 until it) {
            canvas.save(); canvas.rotate(135f + t * (270f / 48f), cx, cy)
            canvas.drawRect(cx - 2f, cy - iR * 0.90f, cx + 2f, cy - iR * 0.78f, innerTick)
            canvas.restore()
        }

        rim.style = Paint.Style.STROKE
        rim.color = Color.parseColor("#f2f2f2"); rim.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, iR, rim)
    }

    private fun shade(hex: Int, f: Float): Int {
        val r = ((hex shr 16 and 255) * f).toInt().coerceIn(0, 255)
        val g = ((hex shr 8 and 255) * f).toInt().coerceIn(0, 255)
        val b = ((hex and 255) * f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun drawGlyph(c: Canvas, i: Int, x: Float, y: Float, s: Float) {
        glyph.color = Color.parseColor("#d6dade")
        glyph.style = Paint.Style.FILL
        glyph.strokeWidth = s * 0.16f
        glyph.strokeCap = Paint.Cap.ROUND
        when (i) {
            0, 1 -> {
                val p = Path()
                p.moveTo(x - s * 0.5f, y - s * 0.2f); p.lineTo(x - s * 0.18f, y - s * 0.2f)
                p.lineTo(x + s * 0.08f, y - s * 0.46f); p.lineTo(x + s * 0.08f, y + s * 0.46f)
                p.lineTo(x - s * 0.18f, y + s * 0.2f); p.lineTo(x - s * 0.5f, y + s * 0.2f); p.close()
                c.drawPath(p, glyph)
                glyph.style = Paint.Style.STROKE
                val waves = if (i == 1) 2 else 1
                for (w in 1..waves) {
                    val r = s * (0.28f + 0.24f * w)
                    c.drawArc(RectF(x + s * 0.08f - r, y - r, x + s * 0.08f + r, y + r), -48f, 96f, false, glyph)
                }
                glyph.style = Paint.Style.FILL
            }
            2 -> {
                c.drawRect(x - s * 0.5f, y - s * 0.44f, x - s * 0.34f, y + s * 0.44f, glyph)
                tri(c, x - s * 0.02f, y, s, false)
                tri(c, x + s * 0.34f, y, s, false)
            }
            3 -> {
                tri(c, x - s * 0.34f, y, s, true)
                tri(c, x + s * 0.02f, y, s, true)
                c.drawRect(x + s * 0.34f, y - s * 0.44f, x + s * 0.5f, y + s * 0.44f, glyph)
            }
            4 -> tri(c, x - s * 0.1f, y, s * 1.15f, true)
            5 -> {
                glyph.style = Paint.Style.STROKE
                c.drawLine(x - s * 0.45f, y - s * 0.28f, x + s * 0.28f, y + s * 0.28f, glyph)
                c.drawLine(x - s * 0.45f, y + s * 0.28f, x + s * 0.28f, y - s * 0.28f, glyph)
                glyph.style = Paint.Style.FILL
                arrow(c, x + s * 0.28f, y + s * 0.28f, s, 40f)
                arrow(c, x + s * 0.28f, y - s * 0.28f, s, -40f)
            }
        }
    }

    private fun tri(c: Canvas, x: Float, y: Float, s: Float, right: Boolean) {
        val p = Path()
        if (right) { p.moveTo(x - s * 0.26f, y - s * 0.44f); p.lineTo(x - s * 0.26f, y + s * 0.44f); p.lineTo(x + s * 0.3f, y) }
        else { p.moveTo(x + s * 0.26f, y - s * 0.44f); p.lineTo(x + s * 0.26f, y + s * 0.44f); p.lineTo(x - s * 0.3f, y) }
        p.close(); c.drawPath(p, glyph)
    }

    private fun arrow(c: Canvas, x: Float, y: Float, s: Float, deg: Float) {
        c.save(); c.rotate(deg, x, y)
        val p = Path()
        p.moveTo(x, y); p.lineTo(x - s * 0.3f, y - s * 0.16f); p.lineTo(x - s * 0.3f, y + s * 0.16f); p.close()
        c.drawPath(p, glyph); c.restore()
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        val cx = width / 2f; val cy = height / 2f
        val dx = ev.x - cx; val dy = ev.y - cy
        val r = hypot(dx, dy)
        if (r < innerR() || r > metalR()) { pressed = -1; invalidate(); return false }
        var ang = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        var best = -1; var bestD = 31.0
        for (i in 0 until 6) {
            var d = Math.abs(ang - centers[i])
            if (d > 180) d = 360 - d
            if (d < bestD) { bestD = d; best = i }
        }
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> { pressed = best; invalidate(); return true }
            MotionEvent.ACTION_UP -> {
                if (best == pressed && best >= 0) { performClick(); onSegment?.invoke(best) }
                pressed = -1; invalidate(); return true
            }
            MotionEvent.ACTION_CANCEL -> { pressed = -1; invalidate(); return true }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
