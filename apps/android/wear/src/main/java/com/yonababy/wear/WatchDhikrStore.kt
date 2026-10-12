package com.yonababy.wear

import com.yonababy.core.watchface.DhikrClock
import com.yonababy.core.watchface.DhikrClockCodec
import com.yonababy.core.watchface.DhikrClockRules
import java.io.File

class WatchDhikrStore(directory: File) {
    private val file = File(directory, "dhikr-clock.json")

    fun read(): DhikrClock? {
        if (!file.exists()) return null
        return DhikrClockCodec.decode(file.readText())
    }

    fun write(clock: DhikrClock): DhikrClock {
        file.writeText(DhikrClockCodec.encode(clock))
        return clock
    }

    fun apply(raw: String, faceUserId: String?): DhikrClock? {
        if (DhikrClockCodec.isClear(raw)) {
            file.delete()
            return null
        }
        val remote = DhikrClockCodec.decode(raw) ?: return visible(read(), faceUserId)
        if (faceUserId != null && faceUserId.isNotBlank() && remote.userId != faceUserId) {
            return visible(read(), faceUserId)
        }
        val next = DhikrClockRules.accept(read(), remote) ?: return null
        return write(next)
    }

    fun visible(clock: DhikrClock?, faceUserId: String?): DhikrClock? {
        if (clock == null) return null
        if (faceUserId.isNullOrBlank()) return clock
        if (clock.userId != faceUserId) {
            file.delete()
            return null
        }
        return clock
    }
}
