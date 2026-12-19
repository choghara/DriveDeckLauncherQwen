package com.drivedeck.launcher.qwen

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class WeatherAnimationView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var weatherCode: Int = 0
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var time = 0f
    private var animator: ValueAnimator? = null

    init {
        animator = ValueAnimator.ofFloat(0f, 100f).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { time = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2
        val cy = h / 2

        when {
            weatherCode == 0 -> drawClearSky(canvas, cx, cy, w)
            weatherCode in 1..3 -> drawCloudy(canvas, cx, cy, w, h)
            weatherCode in 45..48 -> drawFog(canvas, cx, cy, w, h)
            weatherCode in 51..67 || weatherCode in 80..82 -> drawRain(canvas, cx, cy, w, h)
            weatherCode in 71..77 -> drawSnow(canvas, cx, cy, w, h)
            weatherCode in 95..99 -> drawThunderstorm(canvas, cx, cy, w, h)
            else -> drawClearSky(canvas, cx, cy, w)
        }
    }

    private fun drawClearSky(canvas: Canvas, cx: Float, cy: Float, w: Float) {
        // Sun with glow
        val sunRadius = w * 0.25f
        val pulse = 1f + 0.05f * sin(time * 0.1f).toFloat()
        
        paint.shader = RadialGradient(cx, cy, sunRadius * pulse,
            intArrayOf(Color.parseColor("#FBBF24"), Color.parseColor("#F59E0B"), Color.TRANSPARENT),
            floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, sunRadius * pulse * 1.3f, paint)
        
        paint.shader = null
        paint.color = Color.parseColor("#FCD34D")
        canvas.drawCircle(cx, cy, sunRadius * 0.7f, paint)
    }

    private fun drawCloudy(canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        // Sun behind clouds
        drawClearSky(canvas, cx, cy - h * 0.1f, w * 0.6f)
        
        // Animated clouds
        val cloudOffset = (time * 2f) % (w * 2f) - w
        for (i in 0 until 3) {
            val cloudX = cx + cloudOffset + i * w * 0.4f - w * 0.3f
            val cloudY = cy + h * 0.1f + i * h * 0.05f
            drawCloud(canvas, cloudX, cloudY, w * 0.3f)
        }
    }

    private fun drawCloud(canvas: Canvas, x: Float, y: Float, size: Float) {
        paint.color = Color.parseColor("#94A3B8")
        paint.alpha = 200
        canvas.drawCircle(x, y, size * 0.5f, paint)
        canvas.drawCircle(x + size * 0.4f, y - size * 0.1f, size * 0.4f, paint)
        canvas.drawCircle(x - size * 0.3f, y + size * 0.05f, size * 0.35f, paint)
        canvas.drawRect(x - size * 0.3f, y, x + size * 0.4f, y + size * 0.3f, paint)
    }

    private fun drawFog(canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        paint.color = Color.parseColor("#64748B")
        for (i in 0 until 5) {
            val y = cy + (i - 2) * h * 0.15f
            val offset = sin(time * 0.05f + i) * w * 0.1f
            paint.alpha = 100 + i * 20
            canvas.drawRoundRect(cx - w * 0.4f + offset, y - h * 0.03f,
                cx + w * 0.4f + offset, y + h * 0.03f, h * 0.03f, h * 0.03f, paint)
        }
    }

    private fun drawRain(canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        drawCloudy(canvas, cx, cy - h * 0.2f, w, h)
        
        paint.color = Color.parseColor("#60A5FA")
        paint.strokeWidth = w * 0.01f
        for (i in 0 until 20) {
            val x = (i * w * 0.1f + time * 3f) % w
            val y = (cy + (time * 5f + i * 30f) % (h * 0.5f))
            canvas.drawLine(x, y, x - w * 0.02f, y + h * 0.05f, paint)
        }
    }

    private fun drawSnow(canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        drawCloudy(canvas, cx, cy - h * 0.2f, w, h)
        
        paint.color = Color.WHITE
        for (i in 0 until 30) {
            val x = (i * w * 0.08f + sin(time * 0.02f + i) * w * 0.1f) % w
            val y = (cy + (time * 2f + i * 20f) % (h * 0.6f))
            canvas.drawCircle(x, y, w * 0.015f, paint)
        }
    }

    private fun drawThunderstorm(canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        // Dark clouds
        paint.color = Color.parseColor("#1E293B")
        paint.alpha = 230
        for (i in 0 until 3) {
            val cloudX = cx + (i - 1) * w * 0.25f
            val cloudY = cy - h * 0.15f
            canvas.drawCircle(cloudX, cloudY, w * 0.2f, paint)
            canvas.drawCircle(cloudX + w * 0.15f, cloudY - h * 0.05f, w * 0.15f, paint)
        }
        
        // Lightning bolts (random flashes)
        if ((time.toInt() % 30) < 3) {
            paint.color = Color.parseColor("#FCD34D")
            paint.strokeWidth = w * 0.02f
            val boltX = cx + (time * 7f % w * 0.4f) - w * 0.2f
            val path = Path()
            path.moveTo(boltX, cy - h * 0.1f)
            path.lineTo(boltX + w * 0.05f, cy)
            path.lineTo(boltX - w * 0.03f, cy + h * 0.05f)
            path.lineTo(boltX + w * 0.04f, cy + h * 0.15f)
            canvas.drawPath(path, paint)
        }
        
        // Rain
        drawRain(canvas, cx, cy, w, h)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }
}
