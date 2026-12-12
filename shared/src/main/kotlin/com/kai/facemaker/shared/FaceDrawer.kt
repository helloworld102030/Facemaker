package com.kai.facemaker.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws a [FaceLayout] onto an Android Canvas. The phone preview and the watch
 * renderer both call this, so what you see in the editor is what the watch draws.
 * Not thread-safe: use one instance per renderer.
 */
class FaceDrawer {

    private val paint = Paint()
    private val rect = RectF()
    private val formatters = HashMap<String, DateTimeFormatter>()
    private val typefaces = HashMap<String, Typeface>()

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        layout: FaceLayout,
        time: ZonedDateTime,
        batteryPercent: Int,
        ambient: Boolean
    ) {
        val s = min(width, height)
        val ox = (width - s) / 2f
        val oy = (height - s) / 2f

        canvas.drawColor(if (ambient) Color.BLACK else layout.background)

        for (e in layout.elements) {
            if (ambient && !e.inAmbient) continue
            val cx = ox + e.x * s
            val cy = oy + e.y * s
            val r = e.size * s

            when (e.type) {
                ElementType.TIME -> {
                    val seconds = e.showSeconds && !ambient
                    val pattern = when {
                        e.use24h && seconds -> "HH:mm:ss"
                        e.use24h -> "HH:mm"
                        seconds -> "h:mm:ss"
                        else -> "h:mm"
                    }
                    drawText(canvas, format(time, pattern), cx, cy, r, e)
                }

                ElementType.DATE ->
                    drawText(canvas, format(time, e.text.ifBlank { "EEE d MMM" }), cx, cy, r, e)

                ElementType.BATTERY_TEXT ->
                    drawText(canvas, "$batteryPercent%", cx, cy, r, e)

                ElementType.TEXT ->
                    drawText(canvas, e.text, cx, cy, r, e)

                ElementType.HOUR_HAND -> {
                    val angle = ((time.hour % 12) + time.minute / 60f) * 30f
                    drawHand(canvas, cx, cy, angle, r, s * 0.035f, e.color, r * 0.12f)
                }

                ElementType.MINUTE_HAND -> {
                    val angle = (time.minute + time.second / 60f) * 6f
                    drawHand(canvas, cx, cy, angle, r, s * 0.025f, e.color, r * 0.12f)
                }

                ElementType.SECOND_HAND -> {
                    val angle = time.second * 6f
                    drawHand(canvas, cx, cy, angle, r, s * 0.01f, e.color, r * 0.2f)
                }

                ElementType.TICKS -> drawTicks(canvas, cx, cy, r, s, e.color)

                ElementType.CIRCLE -> {
                    reset()
                    paint.color = e.color
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(cx, cy, r, paint)
                }

                ElementType.RING -> {
                    reset()
                    paint.color = e.color
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = s * 0.008f
                    canvas.drawCircle(cx, cy, r, paint)
                }

                ElementType.BATTERY_RING -> {
                    reset()
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = s * 0.03f
                    paint.strokeCap = Paint.Cap.ROUND
                    rect.set(cx - r, cy - r, cx + r, cy + r)
                    // faint full track, then the filled part
                    paint.color = (e.color and 0x00FFFFFF) or (0x40 shl 24)
                    canvas.drawArc(rect, -90f, 360f, false, paint)
                    paint.color = e.color
                    val sweep = 360f * batteryPercent.coerceIn(0, 100) / 100f
                    canvas.drawArc(rect, -90f, sweep, false, paint)
                }
            }
        }
    }

    private fun reset() {
        paint.reset()
        paint.isAntiAlias = true
    }

    private fun format(time: ZonedDateTime, pattern: String): String {
        val f = formatters.getOrPut(pattern) {
            try {
                DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
            } catch (ex: Exception) {
                DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
            }
        }
        return try {
            time.format(f)
        } catch (ex: Exception) {
            "?"
        }
    }

    private fun typefaceFor(e: FaceElement): Typeface {
        val key = e.font + "|" + e.bold
        return typefaces.getOrPut(key) {
            val family = when (e.font) {
                "serif" -> "serif"
                "mono" -> "monospace"
                "condensed" -> "sans-serif-condensed"
                "light" -> "sans-serif-light"
                else -> "sans-serif"
            }
            Typeface.create(family, if (e.bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun drawText(canvas: Canvas, text: String, cx: Float, cy: Float, px: Float, e: FaceElement) {
        if (text.isEmpty()) return
        reset()
        paint.color = e.color
        paint.textSize = px
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = typefaceFor(e)
        val fm = paint.fontMetrics
        canvas.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
    }

    private fun drawHand(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        angleDeg: Float,
        length: Float,
        strokeWidth: Float,
        color: Int,
        tail: Float
    ) {
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = sin(rad).toFloat()
        val dy = -cos(rad).toFloat()
        reset()
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(cx - dx * tail, cy - dy * tail, cx + dx * length, cy + dy * length, paint)
    }

    private fun drawTicks(canvas: Canvas, cx: Float, cy: Float, outer: Float, s: Float, color: Int) {
        reset()
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 60) {
            val major = i % 5 == 0
            val len = if (major) s * 0.07f else s * 0.03f
            paint.strokeWidth = if (major) s * 0.012f else s * 0.006f
            val rad = Math.toRadians(i * 6.0)
            val dx = sin(rad).toFloat()
            val dy = -cos(rad).toFloat()
            canvas.drawLine(
                cx + dx * (outer - len), cy + dy * (outer - len),
                cx + dx * outer, cy + dy * outer,
                paint
            )
        }
    }
}
