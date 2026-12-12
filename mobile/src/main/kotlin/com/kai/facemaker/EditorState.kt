package com.kai.facemaker

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kai.facemaker.shared.ElementType
import com.kai.facemaker.shared.FaceElement
import com.kai.facemaker.shared.FaceJson
import com.kai.facemaker.shared.FaceLayout
import com.kai.facemaker.shared.Presets
import kotlin.math.hypot

/** All editor state. The layout is autosaved by the UI after each change. */
class EditorState(private val prefs: SharedPreferences) {

    var layout by mutableStateOf(loadLayout())
        private set

    var selectedId by mutableStateOf<String?>(null)

    init {
        selectedId = layout.elements.firstOrNull()?.id
    }

    private fun loadLayout(): FaceLayout {
        val json = prefs.getString("layout", null)
        val parsed = if (json != null) FaceJson.fromJson(json) else null
        return parsed ?: Presets.digital()
    }

    fun save() {
        prefs.edit().putString("layout", FaceJson.toJson(layout)).apply()
    }

    fun selected(): FaceElement? = layout.elements.firstOrNull { it.id == selectedId }

    fun update(id: String, change: (FaceElement) -> FaceElement) {
        layout = layout.copy(elements = layout.elements.map { if (it.id == id) change(it) else it })
    }

    fun move(id: String, dx: Float, dy: Float) {
        update(id) {
            it.copy(
                x = (it.x + dx).coerceIn(0f, 1f),
                y = (it.y + dy).coerceIn(0f, 1f)
            )
        }
    }

    fun add(type: ElementType) {
        val element = Presets.defaultElement(type)
        layout = layout.copy(elements = layout.elements + element)
        selectedId = element.id
    }

    fun remove(id: String) {
        layout = layout.copy(elements = layout.elements.filter { it.id != id })
        selectedId = layout.elements.firstOrNull()?.id
    }

    fun setBackground(color: Int) {
        layout = layout.copy(background = color)
    }

    fun applyPreset(preset: FaceLayout) {
        layout = preset
        selectedId = preset.elements.firstOrNull()?.id
    }

    /** Selects the element whose anchor is closest to a tap (coordinates are 0..1). */
    fun selectNear(nx: Float, ny: Float) {
        val best = layout.elements.minByOrNull { hypot(it.x - nx, it.y - ny) } ?: return
        if (hypot(best.x - nx, best.y - ny) < 0.2f) selectedId = best.id
    }
}
