package com.yonababy.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.yonababy.core.watchface.WatchDisk
import com.yonababy.core.watchface.WatchFaceCodec

class WatchActivity : ComponentActivity(), DataClient.OnDataChangedListener {
    private val store by lazy { WatchDiskStore(filesDir) }
    private var disk by mutableStateOf(WatchDisk(null, false))
    private var connected by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disk = store.read()
        setContent {
            WatchApp(disk = disk, connected = connected, onOpenPhone = { openOnPhone() })
        }
    }

    override fun onStart() {
        super.onStart()
        Wearable.getDataClient(this).addListener(this)
        refresh()
    }

    override fun onStop() {
        Wearable.getDataClient(this).removeListener(this)
        super.onStop()
    }

    override fun onDataChanged(events: DataEventBuffer) {
        events.use { buffer ->
            buffer.forEach { event ->
                val item = event.dataItem
                if (item.uri.path != "/yonababy/watch-face") return@forEach
                val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                val envelope = WatchFaceCodec.decode(raw) ?: return@forEach
                val next = store.apply(envelope)
                if (next != disk) disk = next
                WatchSurfaceRefresh.push(this)
            }
        }
    }

    private fun refresh() {
        disk = store.read()
        Wearable.getDataClient(this).dataItems.addOnSuccessListener { items ->
            items.use { buffer ->
                buffer.forEach { item ->
                    if (item.uri.path != "/yonababy/watch-face") return@forEach
                    val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                    val envelope = WatchFaceCodec.decode(raw) ?: return@forEach
                    disk = store.apply(envelope)
                    WatchSurfaceRefresh.push(this@WatchActivity)
                }
            }
        }
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            connected = nodes.isNotEmpty()
        }
    }

    private fun openOnPhone() {
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            val node = nodes.firstOrNull() ?: return@addOnSuccessListener
            Wearable.getMessageClient(this).sendMessage(node.id, "/yonababy/open", "nur://home".toByteArray())
        }
    }
}
