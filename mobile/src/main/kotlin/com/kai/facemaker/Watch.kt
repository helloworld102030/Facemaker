package com.kai.facemaker

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable

private const val PATH = "/facemaker/layout"

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

/** Pushes the layout JSON through the Wear OS Data Layer to the paired watch. */
fun sendToWatch(context: Context, json: String) {
    try {
        val request = PutDataMapRequest.create(PATH)
        request.dataMap.putString("json", json)
        request.dataMap.putLong("ts", System.currentTimeMillis()) // makes every send a "change"
        val put = request.asPutDataRequest().setUrgent()
        Wearable.getDataClient(context).putDataItem(put)
            .addOnSuccessListener {
                toast(context, "Sent. The watch face updates within a few seconds.")
            }
            .addOnFailureListener { error ->
                toast(context, "Couldn't send: ${error.message}")
            }
    } catch (ex: Exception) {
        toast(context, "Couldn't send: ${ex.message}")
    }
}

fun phoneBattery(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (level >= 0 && scale > 0) level * 100 / scale else 80
}
