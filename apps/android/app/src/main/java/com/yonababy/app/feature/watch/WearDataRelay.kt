package com.yonababy.app.feature.watch

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.yonababy.app.logging.CrashSignals
import com.yonababy.core.watchface.WatchEnvelope
import com.yonababy.core.watchface.WatchFaceCodec
import com.yonababy.core.watchface.WatchFaceRelay
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WearDataRelay @Inject constructor(
    @ApplicationContext private val context: Context,
) : WatchFaceRelay {
    override fun send(envelope: WatchEnvelope) {
        runCatching {
            val request = PutDataMapRequest.create("/yonababy/watch-face").apply {
                dataMap.putString("payload", WatchFaceCodec.encode(envelope))
                dataMap.putLong("sentAt", System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context).putDataItem(request)
        }.onFailure { error ->
            if (error !is ApiException) CrashSignals.sync("watch")
        }
    }
}
