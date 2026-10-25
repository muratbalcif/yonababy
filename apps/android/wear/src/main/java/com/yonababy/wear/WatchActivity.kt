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
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.yonababy.core.watchface.DhikrClock
import com.yonababy.core.watchface.DhikrClockCodec
import com.yonababy.core.watchface.DhikrClockRules
import com.yonababy.core.watchface.WatchDisk
import com.yonababy.core.watchface.WatchFaceCodec

private enum class WatchPage { Home, Dhikr, Spirit }

class WatchActivity : ComponentActivity(), DataClient.OnDataChangedListener {
    private val store by lazy { WatchDiskStore(filesDir) }
    private val dhikrStore by lazy { WatchDhikrStore(filesDir) }
    private var disk by mutableStateOf(WatchDisk(null, false))
    private var clock by mutableStateOf<DhikrClock?>(null)
    private var connected by mutableStateOf(false)
    private var page by mutableStateOf(WatchPage.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disk = store.read()
        clock = dhikrStore.visible(dhikrStore.read(), disk.face?.userId)
        setContent {
            when (page) {
                WatchPage.Home -> WatchApp(
                    disk = disk,
                    connected = connected,
                    onOpenPhone = { openOnPhone() },
                    onOpenDhikr = { page = WatchPage.Dhikr },
                    onOpenSpirit = { page = WatchPage.Spirit },
                )
                WatchPage.Dhikr -> {
                    val shown = clock ?: freshClock()
                    WatchDhikrScreen(
                        clock = shown,
                        onTick = { tick(shown) },
                        onTarget = { target(shown, it) },
                        onName = { name(shown, it) },
                        onReset = { reset(shown) },
                        onBack = { page = WatchPage.Home },
                    )
                }
                WatchPage.Spirit -> WatchSpiritScreen(
                    face = disk.face,
                    connected = connected,
                    onOpenPhone = { openOnPhone() },
                    onBack = { page = WatchPage.Home },
                )
            }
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
                val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                when (item.uri.path) {
                    "/yonababy/watch-face" -> {
                        val envelope = WatchFaceCodec.decode(raw) ?: return@forEach
                        val next = store.apply(envelope)
                        if (next != disk) disk = next
                        if (envelope.clear) clock = dhikrStore.apply(DhikrClockCodec.encodeClear(), next.face?.userId)
                        else clock = dhikrStore.visible(clock, next.face?.userId)
                        WatchSurfaceRefresh.push(this)
                    }
                    "/yonababy/dhikr" -> clock = dhikrStore.apply(raw, disk.face?.userId)
                }
            }
        }
    }

    private fun refresh() {
        disk = store.read()
        clock = dhikrStore.visible(dhikrStore.read(), disk.face?.userId)
        Wearable.getDataClient(this).dataItems.addOnSuccessListener { items ->
            items.use { buffer ->
                buffer.forEach { item ->
                    val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                    when (item.uri.path) {
                        "/yonababy/watch-face" -> {
                            val envelope = WatchFaceCodec.decode(raw) ?: return@forEach
                            disk = store.apply(envelope)
                            if (envelope.clear) clock = dhikrStore.apply(DhikrClockCodec.encodeClear(), disk.face?.userId)
                        }
                        "/yonababy/dhikr" -> clock = dhikrStore.apply(raw, disk.face?.userId)
                    }
                }
            }
            WatchSurfaceRefresh.push(this@WatchActivity)
        }
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            connected = nodes.isNotEmpty()
        }
    }

    private fun freshClock(): DhikrClock {
        val userId = disk.face?.userId.orEmpty()
        val next = DhikrClockRules.fresh(userId, System.currentTimeMillis())
        clock = if (userId.isBlank()) next else dhikrStore.write(next)
        return clock ?: next
    }

    private fun tick(current: DhikrClock) {
        val next = DhikrClockRules.tick(current, DhikrClockRules.WATCH, System.currentTimeMillis())
        if (next == current) return
        clock = dhikrStore.write(next)
        send(next)
        if (next.haptic && next.completed && !current.completed) buzz(this, true)
    }

    private fun target(current: DhikrClock, value: Int) {
        val next = DhikrClockRules.retarget(current, value, System.currentTimeMillis())
        if (next == current) return
        clock = dhikrStore.write(next)
        send(next)
    }

    private fun name(current: DhikrClock, value: String) {
        val next = DhikrClockRules.choose(current, value, System.currentTimeMillis())
        if (next == current) return
        clock = dhikrStore.write(next)
        send(next)
    }

    private fun reset(current: DhikrClock) {
        val next = DhikrClockRules.reset(current, System.currentTimeMillis())
        clock = dhikrStore.write(next)
        send(next)
    }

    private fun send(next: DhikrClock) {
        if (next.userId.isBlank()) return
        runCatching {
            val request = PutDataMapRequest.create("/yonababy/dhikr").apply {
                dataMap.putString("payload", DhikrClockCodec.encode(next))
                dataMap.putLong("sentAt", next.updatedAt)
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(this).putDataItem(request)
        }
    }

    private fun openOnPhone() {
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            val node = nodes.firstOrNull() ?: return@addOnSuccessListener
            Wearable.getMessageClient(this).sendMessage(node.id, "/yonababy/open", "nur://home".toByteArray())
        }
    }
}
