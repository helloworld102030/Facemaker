package com.kai.facemaker

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import com.kai.facemaker.shared.Sync

class WatchActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("maker", MODE_PRIVATE) }
    private lateinit var message: TextView
    private val updates = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inset = resources.displayMetrics.widthPixels / 7
        message = TextView(this).apply { textSize = 14f; gravity = Gravity.CENTER }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(inset, inset, inset, inset)
            addView(TextView(context).apply {
                text = "Face Maker"
                textSize = 19f
                setTextColor(Color.rgb(105, 240, 174))
            })
            addView(message)
            addView(Button(context).apply {
                text = "Sync"
                setOnClickListener { InstallDesign.schedule(context) }
            })
        }
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(body) })
        InstallDesign.schedule(this)
    }

    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(updates)
        refresh()
    }

    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(updates)
        super.onStop()
    }

    private fun refresh() {
        message.text = prefs.getString(Sync.MESSAGE, "Checking for a design…")
    }
}
