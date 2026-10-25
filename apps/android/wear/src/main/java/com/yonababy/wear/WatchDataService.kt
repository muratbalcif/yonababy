package com.yonababy.wear

import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.yonababy.core.watchface.DhikrClockCodec
import com.yonababy.core.watchface.WatchFaceCodec

class WatchDataService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        events.use { buffer ->
            buffer.forEach { event ->
                val item = event.dataItem
                val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                when (item.uri.path) {
                    "/yonababy/watch-face" -> {
                        val envelope = WatchFaceCodec.decode(raw) ?: return@forEach
                        val disk = WatchDiskStore(filesDir).apply(envelope)
                        if (envelope.clear) WatchDhikrStore(filesDir).apply(DhikrClockCodec.encodeClear(), disk.face?.userId)
                        WatchSurfaceRefresh.push(this)
                    }
                    "/yonababy/dhikr" -> {
                        val faceUser = WatchDiskStore(filesDir).read().face?.userId
                        WatchDhikrStore(filesDir).apply(raw, faceUser)
                    }
                }
            }
        }
    }
}
