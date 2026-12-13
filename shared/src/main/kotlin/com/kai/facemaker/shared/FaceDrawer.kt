package com.kai.facemaker.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.ZonedDateTime
import android.icu.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/** Draws the interactive preview and the watch picker thumbnail. */
class FaceDrawer {

    private val paint = Paint()
    private val rect = RectF()
    private val formatters = android.util.LruCache<String, SimpleDateFormat>(20)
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

        if (ambient) canvas.saveLayerAlpha(0f, 0f, width, height, Geometry.AMBIENT_ALPHA)
        for (e in layout.elements) {
            if (ambient && !e.inAmbient) continue
            val cx = ox + e.x * s
            val cy = oy + e.y * s
            val r = e.size * s

            when (e.type) {
                ElementType.TIME, ElementType.DATE ->
                    drawText(canvas, format(time, Geometry.pattern(e, ambient)), cx, cy, r, e)

                ElementType.BATTERY_TEXT ->
                    drawText(canvas, "$batteryPercent%", cx, cy, r, e)

                ElementType.TEXT ->
                    drawText(canvas, e.text, cx, cy, r, e)

                ElementType.HOUR_HAND, ElementType.MINUTE_HAND, ElementType.SECOND_HAND -> {
                    val hand = Geometry.hands.getValue(e.type)
                    drawHand(canvas, cx, cy, hand.degrees(time), r, s * hand.width, e.color, r * hand.tail)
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
                    paint.strokeWidth = s * Geometry.RING
                    canvas.drawCircle(cx, cy, r, paint)
                }

                ElementType.BATTERY_RING -> {
                    reset()
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = s * Geometry.BATTERY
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
        if (ambient) canvas.restore()
    }

    /** Test the drawn geometry in normalized dial coordinates, front to back. */
    fun hit(layout: FaceLayout, x: Float, y: Float, time: ZonedDateTime,
            battery: Int, ambient: Boolean): String? {
        val candidates = layout.elements.asReversed().filter { !ambient || it.inAmbient }
        val distances = candidates.map { e ->
            val dx = x - e.x
            val dy = y - e.y
            val d = hypot(dx, dy)
            val hand = Geometry.hands[e.type]
            val distance = when {
                hand != null -> {
                    val rad = Math.toRadians(hand.degrees(time).toDouble())
                    val ux = sin(rad).toFloat()
                    val uy = -cos(rad).toFloat()
                    val t = (dx*ux + dy*uy).coerceIn(-e.size*hand.tail, e.size)
                    hypot(dx - t*ux, dy - t*uy) - hand.width/2
                }
                e.type.isText -> {
                    val label = when (e.type) {
                        ElementType.TEXT -> e.text
                        ElementType.BATTERY_TEXT -> "$battery%"
                        else -> format(time, Geometry.pattern(e, ambient))
                    }
                    reset()
                    paint.typeface = typefaceFor(e)
                    paint.textSize = e.size * WatchXml.D
                    val half = paint.measureText(label) / (2 * WatchXml.D)
                    maxOf(abs(dx) - half, abs(dy) - e.size * .48f)
                }
                e.type == ElementType.CIRCLE -> d - e.size
                e.type == ElementType.TICKS -> abs(d - e.size + .024f) - .024f
                e.type == ElementType.BATTERY_RING -> abs(d - e.size) - Geometry.BATTERY/2
                else -> abs(d - e.size) - Geometry.RING/2
            }
            e.id to distance.coerceAtLeast(0f)
        }
        return distances.minByOrNull { it.second }?.takeIf { it.second <= .04f }?.first
    }

    private fun reset() {
        paint.reset()
        paint.isAntiAlias = true
    }

    private fun format(time: ZonedDateTime, pattern: String): String {
        return try {
            val f = formatters.get(pattern) ?: SimpleDateFormat(pattern, Locale.getDefault())
                .also { formatters.put(pattern, it) }
            f.timeZone = android.icu.util.TimeZone.getTimeZone(time.zone.id)
            f.format(Date.from(time.toInstant()))
        } catch (ex: Exception) {
            "?"
        }
    }

    private fun typefaceFor(e: FaceElement): Typeface {
        val key = e.font + "|" + e.bold
        return typefaces.getOrPut(key) {
            Typeface.create(Geometry.family(e), if (e.bold) Typeface.BOLD else Typeface.NORMAL)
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
            val len = s * Geometry.tickLength(major)
            paint.strokeWidth = s * Geometry.tickWidth(major)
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
