package com.drivedeck.launcher.qwen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class CarbonBackgroundView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var cache: Bitmap? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        if (w <= 0 || h <= 0) return
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val d = resources.displayMetrics.density
        paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
            intArrayOf(Color.parseColor("#1c1f22"), Color.parseColor("#0a0c0e")),
            null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        val step = (4 * d).toInt().coerceAtLeast(3)
        var row = 0
        var y = 0
        while (y < h) {
            var x = if (row % 2 == 0) 0 else step / 2
            while (x < w) {
                paint.color = Color.argb(70, 0, 0, 0)
                c.drawCircle(x.toFloat(), y.toFloat(), d * 0.9f, paint)
                paint.color = Color.argb(26, 255, 255, 255)
                c.drawCircle(x.toFloat(), y.toFloat() - d * 0.6f, d * 0.5f, paint)
                x += step
            }
            y += step; row++
        }
        val hdr = (56 * d).toInt(); val dock = (52 * d).toInt()
        paint.shader = LinearGradient(0f, 0f, 0f, hdr.toFloat(),
            intArrayOf(Color.parseColor("#43484d"), Color.parseColor("#22262a"), Color.parseColor("#101214")),
            null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), hdr.toFloat(), paint)
        paint.shader = LinearGradient(0f, (h - dock).toFloat(), 0f, h.toFloat(),
            intArrayOf(Color.parseColor("#101214"), Color.parseColor("#22262a"), Color.parseColor("#3a3f44")),
            null, Shader.TileMode.CLAMP)
        c.drawRect(0f, (h - dock).toFloat(), w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = Color.argb(120, 255, 255, 255)
        c.drawRect(0f, hdr.toFloat() - d, w.toFloat(), hdr.toFloat(), paint)
        c.drawRect(0f, (h - dock).toFloat(), w.toFloat(), (h - dock).toFloat() + d, paint)
        cache = b
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        cache?.let { canvas.drawBitmap(it, 0f, 0f, null) }
    }
}
