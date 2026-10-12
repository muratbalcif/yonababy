package com.yonababy.core.watchface

interface WatchFaceRelay {
    fun send(envelope: WatchEnvelope)
}

class NoOpWatchFaceRelay : WatchFaceRelay {
    override fun send(envelope: WatchEnvelope) = Unit
}

class MemoryWatchRelay : WatchFaceRelay {
    val sent = mutableListOf<WatchEnvelope>()
    override fun send(envelope: WatchEnvelope) {
        sent += envelope
    }
}

private data class PendingDaily(
    val userId: String,
    val title: String,
    val summary: String,
)

private data class PendingSpirit(
    val userId: String,
    val intention: String,
    val prayer: String,
    val verse: String,
    val thought: String,
    val spiritDay: String,
)

class WatchFaceBook(
    private val relay: WatchFaceRelay,
) {
    private val lock = Any()
    private var face: WatchFace? = null
    private var pendingDaily: PendingDaily? = null
    private var pendingSpirit: PendingSpirit? = null

    fun clear() {
        synchronized(lock) {
            face = null
            pendingDaily = null
            pendingSpirit = null
            relay.send(WatchEnvelope(clear = true))
        }
    }

    fun fail(userId: String) {
        synchronized(lock) {
            if (userId.isBlank()) return
            relay.send(WatchEnvelope(failed = true, userId = userId))
        }
    }

    fun publishPregnancy(
        userId: String,
        accountStatus: String,
        week: Int?,
        day: Int?,
        weekLine: String?,
        dueLine: String?,
        daysRemaining: Int?,
        development: String,
        developmentMissing: Boolean,
        syncedAt: String,
        syncedLabel: String,
        pregnancyStatus: String = "",
        length: String = "",
        weight: String = "",
    ) {
        synchronized(lock) {
        if (userId.isBlank()) return
        val previous = face?.takeIf { it.userId == userId }
        val pending = pendingDaily?.takeIf { it.userId == userId }
        val spirit = pendingSpirit?.takeIf { it.userId == userId }
        val next = WatchFace(
            userId = userId,
            accountStatus = accountStatus,
            week = week,
            day = day,
            weekLine = weekLine,
            dueLine = dueLine,
            daysRemaining = daysRemaining,
            development = if (developmentMissing) "" else WatchFaceRules.clip(development, WatchFaceRules.DEVELOPMENT_LIMIT),
            developmentMissing = developmentMissing || development.isBlank(),
            dailyTitle = pending?.title ?: previous?.dailyTitle.orEmpty(),
            dailySummary = pending?.summary ?: previous?.dailySummary.orEmpty(),
            dailyMissing = pending?.let { it.title.isBlank() } ?: previous?.dailyMissing ?: true,
            syncedAt = syncedAt,
            syncedLabel = syncedLabel,
            pregnancyStatus = pregnancyStatus,
            intention = spirit?.intention ?: previous?.intention.orEmpty(),
            prayer = spirit?.prayer ?: previous?.prayer.orEmpty(),
            verse = spirit?.verse ?: previous?.verse.orEmpty(),
            thought = spirit?.thought ?: previous?.thought.orEmpty(),
            spiritDay = spirit?.spiritDay ?: previous?.spiritDay.orEmpty(),
            length = length.ifBlank { previous?.takeIf { it.week == week && it.day == day }?.length.orEmpty() },
            weight = weight.ifBlank { previous?.takeIf { it.week == week && it.day == day }?.weight.orEmpty() },
        )
        pendingDaily = null
        pendingSpirit = null
        if (previous != null && WatchFaceRules.sameStory(previous, next)) return
        face = next
        relay.send(WatchEnvelope(userId = userId, face = next))
        }
    }

    fun publishDaily(userId: String, title: String, summary: String, syncedAt: String, syncedLabel: String) {
        synchronized(lock) {
            if (userId.isBlank()) return
            val clippedTitle = WatchFaceRules.clip(title, 80)
            val clippedSummary = WatchFaceRules.clip(summary, WatchFaceRules.DAILY_LIMIT)
            val current = face
            if (current == null || current.userId != userId) {
                pendingDaily = PendingDaily(userId, clippedTitle, clippedSummary)
                return
            }
            val next = current.copy(
                dailyTitle = clippedTitle,
                dailySummary = clippedSummary,
                dailyMissing = clippedTitle.isBlank(),
                syncedAt = syncedAt,
                syncedLabel = syncedLabel,
            )
            if (WatchFaceRules.sameStory(current, next)) return
            face = next
            relay.send(WatchEnvelope(userId = userId, face = next))
        }
    }

    fun publishSpirit(
        userId: String,
        intention: String,
        prayer: String,
        verse: String,
        thought: String,
        spiritDay: String,
        syncedAt: String,
        syncedLabel: String,
    ) {
        synchronized(lock) {
            if (userId.isBlank() || spiritDay.isBlank()) return
            val current = face
            if (current == null || current.userId != userId) {
                pendingSpirit = PendingSpirit(userId, intention, prayer, verse, thought, spiritDay)
                return
            }
            val next = current.copy(
                intention = intention,
                prayer = prayer,
                verse = verse,
                thought = thought,
                spiritDay = spiritDay,
                syncedAt = syncedAt,
                syncedLabel = syncedLabel,
            )
            if (WatchFaceRules.sameStory(current, next)) return
            face = next
            relay.send(WatchEnvelope(userId = userId, face = next))
        }
    }
}
