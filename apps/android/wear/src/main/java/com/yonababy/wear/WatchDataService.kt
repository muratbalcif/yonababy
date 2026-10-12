package com.yonababy.wear

import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.yonababy.core.watchface.WatchFaceCodec

class WatchDataService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        events.use { buffer ->
            buffer.forEach { event ->
                val item = event.dataItem
                if (item.uri.path != "/yonababy/watch-face") return@forEach
                val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                val envelope = WatchFaceCodec.decode(raw) ?: return@forEach
                WatchDiskStore(filesDir).apply(envelope)
                WatchSurfaceRefresh.push(this)
            }
        }
    }
}
