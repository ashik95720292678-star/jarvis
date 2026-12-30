package com.jarvis.assistant.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Animated JARVIS core: breathing energy field, rotating orbital rings and live status pulse. */
class ArcReactorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    enum class Mode { OFF, IDLE, LISTENING, WORKING }
    var mode: Mode = Mode.OFF
        set(value) { field = value; invalidate() }
    var animate = true

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val arc = RectF()
    private val started = System.currentTimeMillis()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val t = if (animate) (System.currentTimeMillis() - started) / 1000f else .4f
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) * .47f
        val core = r * .43f
        val color = when (mode) {
            Mode.OFF -> Color.rgb(76, 88, 105)
            Mode.WORKING -> Color.rgb(255, 184, 78)
            else -> Color.rgb(83, 194, 255)
        }
        val breathe = if (mode == Mode.IDLE) 1f + .045f * sin(t * 1.65f) else 1f + .018f * sin(t * 3f)

        // Soft luminous field behind the reactor.
        fill.shader = RadialGradient(cx, cy, r * .95f,
            intArrayOf(withAlpha(color, 62), withAlpha(color, 15), Color.TRANSPARENT),
            floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r * .95f, fill)
        fill.shader = null

        // Three independent orbital rings.
        for (i in 0..2) {
            canvas.save()
            canvas.rotate(t * (if (i == 1) -38f else 28f) + i * 58f, cx, cy)
            ring.color = withAlpha(color, if (mode == Mode.OFF) 48 else 125 - i * 25)
            ring.strokeWidth = if (i == 0) r * .018f else r * .012f
            arc.set(cx - r * (.66f + i * .105f), cy - r * (.28f + i * .04f),
                cx + r * (.66f + i * .105f), cy + r * (.28f + i * .04f))
            canvas.drawOval(arc, ring)
            ring.color = color
            canvas.drawArc(arc, 10f + i * 75f, 48f + i * 8f, false, ring)
            val angle = t * (if (i == 1) -1.25f else 1.0f) + i * 2.1f
            val dx = cx + cos(angle) * r * (.66f + i * .105f)
            val dy = cy + sin(angle) * r * (.28f + i * .04f)
            dot.color = color
            canvas.drawCircle(dx, dy, r * .035f, dot)
            canvas.restore()
        }

        // Listening pulse or a fast working sweep.
        if (mode == Mode.LISTENING) {
            for (i in 0..2) {
                val p = (t * .72f + i / 3f) % 1f
                ring.color = withAlpha(color, (150 * (1f - p)).toInt())
                ring.strokeWidth = r * .018f
                canvas.drawCircle(cx, cy, core + r * .72f * p, ring)
            }
        } else if (mode == Mode.WORKING) {
            ring.color = withAlpha(color, 70)
            ring.strokeWidth = r * .025f
            canvas.drawCircle(cx, cy, core * 1.42f, ring)
            ring.color = color
            ring.strokeWidth = r * .035f
            arc.set(cx - core * 1.42f, cy - core * 1.42f, cx + core * 1.42f, cy + core * 1.42f)
            canvas.drawArc(arc, t * 300f, 105f, false, ring)
        }

        fill.color = color
        canvas.drawCircle(cx, cy, core * breathe, fill)
        fill.color = Color.rgb(8, 22, 39)
        canvas.drawCircle(cx, cy, core * .69f * breathe, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(cx, cy, core * .13f, fill)

        if (animate && mode != Mode.OFF && isAttachedToWindow) postInvalidateOnAnimation()
        else if (animate && isAttachedToWindow) postInvalidateOnAnimation()
    }

    private fun withAlpha(c: Int, a: Int) =
        Color.argb(a.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
}
