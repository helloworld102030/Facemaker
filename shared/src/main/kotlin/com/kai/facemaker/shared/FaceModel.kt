package com.kai.facemaker.shared

import org.json.JSONArray
import org.json.JSONObject

/** Everything the editor can place on a watch face. */
enum class ElementType(val label: String) {
    TIME("Digital time"),
    DATE("Date"),
    BATTERY_TEXT("Battery %"),
    BATTERY_RING("Battery ring"),
    TEXT("Custom text"),
    HOUR_HAND("Hour hand"),
    MINUTE_HAND("Minute hand"),
    SECOND_HAND("Second hand"),
    TICKS("Tick marks"),
    CIRCLE("Dot"),
    RING("Ring");

    val isText: Boolean
        get() = this == TIME || this == DATE || this == BATTERY_TEXT || this == TEXT
}

/**
 * One item on the face. Positions are fractions (0..1) of the face width/height,
 * sizes are fractions of the face width, so layouts scale to any watch.
 */
data class FaceElement(
    val id: String,
    val type: ElementType,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val size: Float = 0.1f,
    val color: Int = -1, // opaque white
    val text: String = "",
    val bold: Boolean = false,
    val use24h: Boolean = true,
    val showSeconds: Boolean = false,
    val font: String = "sans",
    val inAmbient: Boolean = true
)

data class FaceLayout(
    val background: Int = 0xFF000000.toInt(),
    val elements: List<FaceElement> = emptyList()
)

/** Hand-rolled JSON using the org.json that ships with Android. */
object FaceJson {

    fun toJson(layout: FaceLayout): String {
        val root = JSONObject()
        root.put("v", 1)
        root.put("bg", layout.background)
        val arr = JSONArray()
        for (e in layout.elements) {
            val o = JSONObject()
            o.put("id", e.id)
            o.put("type", e.type.name)
            o.put("x", e.x.toDouble())
            o.put("y", e.y.toDouble())
            o.put("size", e.size.toDouble())
            o.put("color", e.color)
            o.put("text", e.text)
            o.put("bold", e.bold)
            o.put("h24", e.use24h)
            o.put("sec", e.showSeconds)
            o.put("font", e.font)
            o.put("amb", e.inAmbient)
            arr.put(o)
        }
        root.put("elements", arr)
        return root.toString()
    }

    fun fromJson(json: String): FaceLayout? {
        return try {
            val root = JSONObject(json)
            val arr = root.getJSONArray("elements")
            val list = ArrayList<FaceElement>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val type = try {
                    ElementType.valueOf(o.getString("type"))
                } catch (ex: Exception) {
                    continue // unknown element from a newer version: skip it
                }
                list.add(
                    FaceElement(
                        id = o.optString("id", "e$i"),
                        type = type,
                        x = o.optDouble("x", 0.5).toFloat(),
                        y = o.optDouble("y", 0.5).toFloat(),
                        size = o.optDouble("size", 0.1).toFloat(),
                        color = o.optInt("color", -1),
                        text = o.optString("text", ""),
                        bold = o.optBoolean("bold", false),
                        use24h = o.optBoolean("h24", true),
                        showSeconds = o.optBoolean("sec", false),
                        font = o.optString("font", "sans"),
                        inAmbient = o.optBoolean("amb", true)
                    )
                )
            }
            FaceLayout(background = root.optInt("bg", 0xFF000000.toInt()), elements = list)
        } catch (ex: Exception) {
            null
        }
    }
}
