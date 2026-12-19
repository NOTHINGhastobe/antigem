package ai.antigem.data.vscreen

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import kotlin.math.roundToInt

/**
 * Lightweight visual cursor + tap-pulse overlay inspired by Joyride's SkydivePointer.
 * Renders pure vector shapes so it adds zero extra bitmap/drawable assets to AntiGem.
 */
internal class JoyrideCursorOverlay(context: Context) : FrameLayout(context) {
    private val d = resources.displayMetrics.density
    private val glide = PathInterpolator(0.2f, 0f, 0.15f, 1f)
    private val idle = CursorIdle()
    private val ink = 0xff161522.toInt()

    private val pulse = object : View(context) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        override fun onDraw(canvas: Canvas) {
            val r = 24f * d
            pen.color = ink
            pen.strokeWidth = 5f * d
            canvas.drawCircle(width / 2f, height / 2f, r, pen)
            pen.color = Color.WHITE
            pen.strokeWidth = 3f * d
            canvas.drawCircle(width / 2f, height / 2f, r, pen)
        }
    }.apply { alpha = 0f }

    private val cursor = object : View(context) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * d
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path().apply {
            moveTo(4f * d, 4f * d)
            lineTo(4f * d, 30f * d)
            lineTo(12f * d, 23f * d)
            lineTo(24f * d, 23f * d)
            close()
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
        }
    }

    private val rocking = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = CursorIdle.PERIOD_MS
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener { cursor.rotation = idle.angle(it.currentPlayTime) }
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        clipChildren = false
        layoutDirection = LAYOUT_DIRECTION_LTR
        addView(pulse, (60 * d).roundToInt(), (60 * d).roundToInt())
        addView(cursor, (36 * d).roundToInt(), (36 * d).roundToInt())
        cursor.pivotX = 4f * d
        cursor.pivotY = 4f * d
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        idle.reset()
        rocking.start()
    }

    override fun onDetachedFromWindow() {
        rocking.cancel()
        super.onDetachedFromWindow()
    }

    fun moveTo(x: Float, y: Float, durationMs: Long = 220L) {
        idle.move(rocking.currentPlayTime, durationMs)
        cursor.animate().cancel()
        cursor.animate()
            .translationX(x - 4f * d)
            .translationY(y - 4f * d)
            .setDuration(durationMs)
            .setInterpolator(glide)
            .start()
    }

    fun tapAt(x: Float, y: Float) {
        moveTo(x, y, 160L)
        pulse.animate().cancel()
        pulse.translationX = x - 30f * d
        pulse.translationY = y - 30f * d
        pulse.scaleX = 0.45f
        pulse.scaleY = 0.45f
        pulse.alpha = 0.95f
        pulse.animate()
            .scaleX(1.25f)
            .scaleY(1.25f)
            .alpha(0f)
            .setDuration(380L)
            .start()
    }
}
