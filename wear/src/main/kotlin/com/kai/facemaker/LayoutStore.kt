package com.kai.facemaker

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.kai.facemaker.shared.FaceJson
import com.kai.facemaker.shared.FaceLayout
import com.kai.facemaker.shared.Presets
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Holds the layout the watch face draws. The listener service and the watch face
 * run in the same process, so a singleton is enough to connect them.
 */
object LayoutStore {

    const val PATH = "/facemaker/layout"
    private const val PREFS = "facemaker_watch"
    private const val KEY = "layout"

    @Volatile
    var layout: FaceLayout = Presets.digital()
        private set

    private var loaded = false
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val json = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
        val parsed = if (json != null) FaceJson.fromJson(json) else null
        if (parsed != null) layout = parsed
    }

    /** Parses, saves and applies a layout sent from the phone. */
    fun update(context: Context, json: String): Boolean {
        val parsed = FaceJson.fromJson(json) ?: return false
        init(context)
        layout = parsed
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, json)
            .apply()
        mainHandler.post {
            for (l in listeners) l()
        }
        return true
    }

    /** Picks up a layout that was sent before the watch face process started. */
    fun pullFromDataLayer(context: Context) {
        try {
            Wearable.getDataClient(context.applicationContext).dataItems
                .addOnSuccessListener { buffer ->
                    try {
                        for (item in buffer) {
                            if (item.uri.path == PATH) {
                                val json = DataMapItem.fromDataItem(item).dataMap.getString("json")
                                if (json != null) update(context, json)
                            }
                        }
                    } finally {
                        buffer.release()
                    }
                }
        } catch (ex: Exception) {
            // Play services unavailable: keep whatever layout we already have.
        }
    }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }
}
