package com.kai.facemaker

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class LayoutListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == LayoutStore.PATH) {
                val json = DataMapItem.fromDataItem(event.dataItem).dataMap.getString("json")
                if (json != null) {
                    LayoutStore.update(applicationContext, json)
                }
            }
        }
    }
}
