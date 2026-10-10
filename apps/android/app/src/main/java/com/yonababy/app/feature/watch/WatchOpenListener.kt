package com.yonababy.app.feature.watch

import android.content.Intent
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.yonababy.app.MainActivity

class WatchOpenListener : WearableListenerService() {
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
}
