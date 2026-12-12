package com.kai.facemaker.shared

import java.util.UUID

object Presets {

    const val WHITE = -1
    const val BLACK = 0xFF000000.toInt()

    private val SLATE = 0xFFB0BEC5.toInt()
    private val RED = 0xFFFF5252.toInt()
    private val GREEN = 0xFF69F0AE.toInt()
    private val CYAN = 0xFF40C4FF.toInt()

    fun newId(): String = UUID.randomUUID().toString().take(8)

    /** A sensible starting element for each type. */
    fun defaultElement(type: ElementType): FaceElement {
        val id = newId()
        return when (type) {
            ElementType.TIME -> FaceElement(id, type, y = 0.42f, size = 0.2f, bold = true)
            ElementType.DATE -> FaceElement(id, type, y = 0.64f, size = 0.07f, color = SLATE, text = "EEE d MMM")
            ElementType.BATTERY_TEXT -> FaceElement(id, type, y = 0.76f, size = 0.06f, color = GREEN)
            ElementType.BATTERY_RING -> FaceElement(id, type, size = 0.47f, color = GREEN)
            ElementType.TEXT -> FaceElement(id, type, y = 0.25f, size = 0.08f, color = CYAN, text = "Hello")
            ElementType.HOUR_HAND -> FaceElement(id, type, size = 0.25f)
            ElementType.MINUTE_HAND -> FaceElement(id, type, size = 0.38f)
            ElementType.SECOND_HAND -> FaceElement(id, type, size = 0.42f, color = RED)
            ElementType.TICKS -> FaceElement(id, type, size = 0.5f, color = SLATE)
            ElementType.CIRCLE -> FaceElement(id, type, size = 0.03f)
            ElementType.RING -> FaceElement(id, type, size = 0.45f, color = SLATE)
        }
    }

    fun digital(): FaceLayout = FaceLayout(
        background = BLACK,
        elements = listOf(
            defaultElement(ElementType.BATTERY_RING),
            defaultElement(ElementType.TIME),
            defaultElement(ElementType.DATE),
            defaultElement(ElementType.BATTERY_TEXT)
        )
    )

    fun analog(): FaceLayout = FaceLayout(
        background = BLACK,
        elements = listOf(
            defaultElement(ElementType.TICKS),
            defaultElement(ElementType.DATE).copy(y = 0.68f),
            defaultElement(ElementType.HOUR_HAND),
            defaultElement(ElementType.MINUTE_HAND),
            defaultElement(ElementType.SECOND_HAND).copy(inAmbient = false),
            defaultElement(ElementType.CIRCLE)
        )
    )

    fun hybrid(): FaceLayout = FaceLayout(
        background = 0xFF0D1B2A.toInt(),
        elements = listOf(
            defaultElement(ElementType.RING).copy(size = 0.48f, color = CYAN),
            defaultElement(ElementType.TICKS).copy(size = 0.46f),
            defaultElement(ElementType.TIME).copy(y = 0.3f, size = 0.12f),
            defaultElement(ElementType.DATE).copy(y = 0.7f, size = 0.06f),
            defaultElement(ElementType.HOUR_HAND).copy(size = 0.22f),
            defaultElement(ElementType.MINUTE_HAND).copy(size = 0.34f),
            defaultElement(ElementType.SECOND_HAND).copy(size = 0.38f, inAmbient = false),
            defaultElement(ElementType.CIRCLE)
        )
    )
}
