package com.kai.facemaker.shared

import java.time.ZonedDateTime

// All lengths are fractions of the dial diameter.
object Geometry {
    const val RING = .008f
    const val BATTERY = .03f
    const val AMBIENT_ALPHA = 145

    fun tickLength(major: Boolean) = if (major) .07f else .03f
    fun tickWidth(major: Boolean) = if (major) .012f else .006f

    data class Hand(val width: Float, val tail: Float, val rotation: String, val degrees: (ZonedDateTime) -> Float)
    val hands = mapOf(
        ElementType.HOUR_HAND to Hand(.035f, .12f, "[HOUR_0_11_MINUTE] * 30") {
            (it.hour % 12) * 30f + it.minute / 2f
        },
        ElementType.MINUTE_HAND to Hand(.025f, .12f, "[MINUTE] * 6 + [SECOND] / 10.0") {
            it.minute * 6f + it.second / 10f
        },
        ElementType.SECOND_HAND to Hand(.01f, .2f, "[SECOND] * 6") { it.second * 6f }
    )

    fun family(e: FaceElement) = when (e.font) {
        "serif" -> "serif"
        "mono" -> "monospace"
        "condensed" -> "sans-serif-condensed"
        "light" -> "sans-serif-light"
        else -> "sans-serif"
    }

    fun pattern(e: FaceElement, ambient: Boolean) = when (e.type) {
        ElementType.DATE -> e.text.ifBlank { "EEE d MMM" }
        else -> (if (e.use24h) "HH:mm" else "h:mm") + (if (e.showSeconds && !ambient) ":ss" else "")
    }
}
