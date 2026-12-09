package com.nexus.assistant.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

class NexusOverlayView(context: Context) : View(context) {
    var title: String = "NEXUS"
        set(value) {
            field = value
            invalidate()
        }
    var subtitle: String = ""
        set(value) {
            field = value
            invalidate()
        }

    private var appear = 0f
    private var t = 0f
    private val density = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }
    private val rect = RectF()
    private var outro: ValueAnimator? = null

    private val loop = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2600
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            t = it.animatedValue as Float
            invalidate()
        }
    }

    private val intro = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 500
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            appear = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        loop.start()
        intro.start()
    }

    override fun onDetachedFromWindow() {
        loop.cancel()
        intro.cancel()
        outro?.cancel()
        super.onDetachedFromWindow()
    }

    fun dismiss(onEnd: () -> Unit) {
        intro.cancel()
        outro?.cancel()
        val o = ValueAnimator.ofFloat(appear, 0f)
        o.duration = 300
        o.addUpdateListener {
            appear = it.animatedValue as Float
            invalidate()
        }
        o.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                onEnd()
            }
        })
        outro = o
        o.start()
    }

    private fun c(alpha: Float, r: Int, g: Int, b: Int): Int =
        Color.argb(alpha.coerceIn(0f, 255f).toInt(), r, g, b)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val a = appear
        val pulse = 0.5f + 0.5f * sin(t * 2f * PI.toFloat())

        val edge = (95f + 75f * pulse) * a
        paint.shader = RadialGradient(
            w / 2f, h / 2f, hypot(w, h) / 2f,
            intArrayOf(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                c(edge, 139, 66, 255),
                c(edge * 1.5f, 22, 123, 255)
            ),
            floatArrayOf(0f, 0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.alpha = 255
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = LinearGradient(
            0f, h, 0f, h * 0.5f,
            c(130f * a, 22, 123, 255), Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.5f, w, h, paint)

        val cx = w / 2f
        val cy = h - 150f * density
        val r = 44f * density * (0.92f + 0.12f * pulse) * (0.5f + 0.5f * a)

        paint.shader = RadialGradient(
            cx, cy, r * 3.4f,
            c(150f * a, 168, 139, 255), Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 3.4f, paint)

        paint.shader = RadialGradient(
            cx, cy - r * 0.15f, r,
            intArrayOf(
                Color.WHITE,
                c(255f, 168, 139, 255),
                c(255f, 139, 66, 255),
                c(255f, 22, 123, 255)
            ),
            floatArrayOf(0f, 0.3f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.alpha = (255f * a).toInt()
        canvas.drawCircle(cx, cy, r, paint)
        paint.shader = null

        ring.strokeWidth = 3f * density
        ring.color = c(230f * a, 168, 139, 255)
        val r2 = r * 1.6f
        rect.set(cx - r2, cy - r2, cx + r2, cy + r2)
        canvas.save()
        canvas.rotate(t * 360f, cx, cy)
        canvas.drawArc(rect, 0f, 240f, false, ring)
        canvas.restore()

        ring.color = c(200f * a, 22, 123, 255)
        val r3 = r * 2.1f
        rect.set(cx - r3, cy - r3, cx + r3, cy + r3)
        canvas.save()
        canvas.rotate(-t * 360f * 0.7f, cx, cy)
        canvas.drawArc(rect, 40f, 200f, false, ring)
        canvas.restore()

        textPaint.setShadowLayer(8f * density, 0f, 0f, c(255f * a, 139, 66, 255))
        textPaint.textSize = 24f * density
        textPaint.isFakeBoldText = true
        textPaint.alpha = (255f * a).toInt()
        canvas.drawText(title, cx, cy - r * 3.6f, textPaint)

        textPaint.isFakeBoldText = false
        textPaint.textSize = 15f * density
        textPaint.alpha = (210f * a).toInt()
        canvas.drawText(subtitle, cx, cy - r * 3.6f + 28f * density, textPaint)
    }
}

class NexusOverlay(private val context: Context) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: NexusOverlayView? = null

    fun show(title: String, subtitle: String) {
        val existing = view
        if (existing != null) {
            existing.title = title
            existing.subtitle = subtitle
            return
        }
        if (!Settings.canDrawOverlays(context)) return
        val v = NexusOverlayView(context)
        v.title = title
        v.subtitle = subtitle
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(v, lp)
            view = v
        } catch (e: Exception) {
            view = null
        }
    }

    fun hide() {
        val v = view ?: return
        view = null
        v.dismiss {
            try {
                wm.removeView(v)
            } catch (e: Exception) {
            }
        }
    }

    fun hideNow() {
        val v = view ?: return
        view = null
        try {
            wm.removeView(v)
        } catch (e: Exception) {
        }
    }
}
