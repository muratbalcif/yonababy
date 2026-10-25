package com.yonababy.app.feature.watch

import android.content.Intent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.yonababy.app.MainActivity
import com.yonababy.app.feature.dhikr.model.absorbWatchDhikr
import com.yonababy.app.feature.dhikr.model.decodeDhikr
import com.yonababy.app.feature.dhikr.model.encodeDhikr
import com.yonababy.app.feature.dhikr.model.exportDhikrClock
import com.yonababy.app.session.LocalCache
import com.yonababy.app.session.SessionManager
import com.yonababy.core.watchface.DhikrClockCodec
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class WatchOpenListener : WearableListenerService() {
    @Inject lateinit var cache: LocalCache
    @Inject lateinit var sessions: SessionManager
    @Inject lateinit var dhikr: DhikrSync

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != "/yonababy/open") return
        val link = event.data.toString(Charsets.UTF_8)
        if (!link.startsWith("nur://")) return
        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("deepLink", link)
        }
        startActivity(open)
    }

    override fun onDataChanged(events: DataEventBuffer) {
        events.use { buffer ->
            buffer.forEach { event ->
                val item = event.dataItem
                if (item.uri.path != "/yonababy/dhikr") return@forEach
                val raw = DataMapItem.fromDataItem(item).dataMap.getString("payload") ?: return@forEach
                if (DhikrClockCodec.isClear(raw)) return@forEach
                val remote = DhikrClockCodec.decode(raw) ?: return@forEach
                val userId = sessions.userId()
                if (userId.isBlank() || remote.userId != userId) return@forEach
                val now = System.currentTimeMillis()
                val saved = decodeDhikr(cache.readDhikr(userId), now)
                val next = absorbWatchDhikr(saved, remote, LocalDate.now(ZoneId.of("Europe/Istanbul")).toString(), now)
                val encoded = encodeDhikr(next)
                if (encoded == cache.readDhikr(userId)) return@forEach
                cache.writeDhikr(userId, encoded)
                DhikrInbox.offer(userId, encoded)
                dhikr.publish(DhikrClockCodec.encode(exportDhikrClock(userId, next, now)))
            }
        }
    }
}
