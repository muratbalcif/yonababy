package com.yonababy.wear

import com.yonababy.core.watchface.WatchDisk
import com.yonababy.core.watchface.WatchEnvelope
import com.yonababy.core.watchface.WatchFaceCodec
import com.yonababy.core.watchface.WatchFaceRules
import java.io.File

class WatchDiskStore(private val directory: File) {
    fun read(): WatchDisk = file().takeIf { it.exists() }?.readText()?.let(WatchFaceCodec::decodeDisk)
        ?: WatchDisk(null, false)

    fun apply(envelope: WatchEnvelope): WatchDisk {
        val next = WatchFaceRules.receive(read().face, envelope)
        file().writeText(WatchFaceCodec.encodeDisk(next))
        return next
    }

    private fun file(): File = File(directory, "watch-face.json")
}
