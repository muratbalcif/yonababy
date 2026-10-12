package com.yonababy.app.feature.watch

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.yonababy.core.watchface.DhikrClockCodec
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

interface DhikrSync {
    fun publish(raw: String)
    fun clear()
}

object NoDhikrSync : DhikrSync {
    override fun publish(raw: String) = Unit
    override fun clear() = Unit
}

object DhikrInbox {
    private val saved = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 8)
    val updates: SharedFlow<Pair<String, String>> = saved

    fun offer(userId: String, raw: String) {
        saved.tryEmit(userId to raw)
    }
}

@Singleton
class WearDhikrSync @Inject constructor(
    @ApplicationContext private val context: Context,
) : DhikrSync {
    override fun publish(raw: String) {
        put(raw)
    }

    override fun clear() {
        put(DhikrClockCodec.encodeClear())
        runCatching {
            Wearable.getDataClient(context).deleteDataItems(Uri.parse("wear:/yonababy/dhikr"))
        }
    }

    private fun put(raw: String) {
        runCatching {
            val request = PutDataMapRequest.create("/yonababy/dhikr").apply {
                dataMap.putString("payload", raw)
                dataMap.putLong("sentAt", System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context).putDataItem(request)
        }
    }
}
