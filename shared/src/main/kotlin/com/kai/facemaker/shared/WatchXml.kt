package com.kai.facemaker.shared

import com.kai.facemaker.shared.ElementType.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Resource-only WFF v4. Wear OS owns time, battery and ambient transitions. */
object WatchXml {
    const val D = 450
    private const val C = D / 2
    private fun color(argb: Int) = "#" + argb.toUInt().toString(16).padStart(8, '0')
    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")

    private fun variant(alpha: Int) =
        """<Variant mode="AMBIENT" target="alpha" value="$alpha" />"""

    fun render(layout: FaceLayout) = buildString {
        append("""<WatchFace width="$D" height="$D"><Scene backgroundColor="#000000">""")
        append("""<PartDraw x="0" y="0" width="$D" height="$D">""")
        append(variant(0))
        append("""<Rectangle x="0" y="0" width="$D" height="$D"><Fill color="${color(layout.background)}"/></Rectangle></PartDraw>""")
        layout.elements.forEach { e ->
            val x = (e.x * D).roundToInt() - C
            val y = (e.y * D).roundToInt() - C
            val bounds = """x="$x" y="$y" width="$D" height="$D"""".trim()
            val radius = e.size * D
            val ink = color(e.color)
            val ambient = if (e.inAmbient) Geometry.AMBIENT_ALPHA else 0
            if (e.type.isText) {
                val split = e.type == TIME && e.showSeconds && e.inAmbient
                fun textPart(aod: Boolean) {
                    val h = (radius * 1.7f).roundToInt().coerceAtLeast(2)
                    val alpha = if (aod) 0 else 255
                    val weight = if (e.bold) "BOLD" else if (e.font == "light") "LIGHT" else "NORMAL"
                    append("""<PartText x="$x" y="${y+C-h/2}" width="$D" height="$h" alpha="$alpha">""")
                    append(variant(if (split && !aod) 0 else ambient))
                    append("""<Text align="CENTER" maxLines="1"><Font family="${Geometry.family(e)}" weight="$weight" size="$radius" color="$ink">""")
                    when (e.type) {
                        TEXT -> append(escape(e.text))
                        BATTERY_TEXT -> append("""<Template>%s%%<Parameter expression="[BATTERY_PERCENT]"/></Template>""")
                        else -> {
                            val pattern = Geometry.pattern(e, aod)
                            require(pattern.none { it == '"' || it == '\\' || it < ' ' }) {
                                "Use single quotes around words in date patterns."
                            }
                            append("""<Template>%s<Parameter expression="icuText(&quot;${escape(pattern)}&quot;)"/></Template>""")
                        }
                    }
                    append("</Font></Text></PartText>")
                }
                textPart(false)
                if (split) textPart(true)
            } else {
                val hand = Geometry.hands[e.type]
                append("<PartDraw $bounds>")
                if (hand != null) append("""<Transform target="angle" value="${hand.rotation}"/>""")
                append(variant(ambient))
                fun stroke(width: Float, c: String = ink) =
                    """<Stroke color="$c" thickness="${width*D}" cap="ROUND"/>"""
                fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float) {
                    append("""<Line startX="$x1" startY="$y1" endX="$x2" endY="$y2">${stroke(width)}</Line>""")
                }
                fun ellipse(style: String) {
                    append("""<Ellipse x="${C-radius}" y="${C-radius}" width="${radius*2}" height="${radius*2}">$style</Ellipse>""")
                }
                when (e.type) {
                    CIRCLE -> ellipse("""<Fill color="$ink"/>""")
                    RING -> ellipse(stroke(Geometry.RING))
                    BATTERY_RING -> {
                        ellipse(stroke(Geometry.BATTERY, "#40" + ink.takeLast(6)))
                        append("""<Arc centerX="$C" centerY="$C" width="${radius*2}" height="${radius*2}" startAngle="0" endAngle="360">""")
                        append(stroke(Geometry.BATTERY))
                        append("""<Transform target="endAngle" value="[BATTERY_PERCENT] * 3.6"/></Arc>""")
                    }
                    TICKS -> repeat(60) { i ->
                        val major = i % 5 == 0
                        val rad = Math.toRadians(i * 6.0)
                        val dx = sin(rad).toFloat()
                        val dy = -cos(rad).toFloat()
                        val inner = radius - D * Geometry.tickLength(major)
                        line(C + dx*inner, C + dy*inner, C + dx*radius, C + dy*radius, Geometry.tickWidth(major))
                    }
                    else -> if (hand != null) {
                        line(C.toFloat(), C + radius*hand.tail, C.toFloat(), C-radius, hand.width)
                    }
                }
                append("</PartDraw>")
            }
        }
        append("</Scene></WatchFace>")
    }
}
