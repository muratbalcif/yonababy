package com.yonababy.app.feature.pregnancy

import com.yonababy.app.api.apiGson
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.model.WeekSizeView
import com.yonababy.app.feature.pregnancy.model.WeekSource
import com.yonababy.app.feature.pregnancy.model.sourcedNote

import kotlinx.coroutines.CompletableDeferred

data class WeekTicket(
    val week: Int,
    val ticket: Int,
    val epoch: Int,
    val deferred: CompletableDeferred<WeekPayload>,
)

class WeekSession @javax.inject.Inject constructor() {
    private val memory = mutableMapOf<Int, WeekPayload>()
    private val inflight = mutableMapOf<Int, CompletableDeferred<WeekPayload>>()
    private val tickets = mutableMapOf<Int, Int>()
    private var epoch = 0

    fun cached(week: Int): WeekPayload? = memory[week]

    fun remember(week: Int, payload: WeekPayload) {
        if (inflight[week] == null) {
            memory[week] = payload
        }
    }

    fun current(week: Int): CompletableDeferred<WeekPayload>? = inflight[week]

    fun begin(week: Int, force: Boolean): WeekTicket {
        if (force) {
            inflight.remove(week)?.cancel()
            memory.remove(week)
        }
        val ticket = (tickets[week] ?: 0) + 1
        tickets[week] = ticket
        val deferred = CompletableDeferred<WeekPayload>()
        inflight[week] = deferred
        return WeekTicket(week, ticket, epoch, deferred)
    }

    fun complete(ticket: WeekTicket, payload: WeekPayload): Boolean {
        if (inflight[ticket.week] === ticket.deferred) {
            inflight.remove(ticket.week)
        }
        val accepted = ticket.epoch == epoch && tickets[ticket.week] == ticket.ticket
        if (!accepted) {
            return false
        }
        memory[payload.week] = payload
        ticket.deferred.complete(payload)
        return true
    }

    fun fail(ticket: WeekTicket, error: Throwable) {
        if (inflight[ticket.week] === ticket.deferred) {
            inflight.remove(ticket.week)
        }
        if (!ticket.deferred.isCompleted) {
            ticket.deferred.completeExceptionally(error)
        }
    }

    fun invalidate() {
        epoch += 1
        memory.clear()
        val pending = inflight.values.toList()
        inflight.clear()
        pending.forEach { deferred ->
            if (!deferred.isCompleted) {
                deferred.cancel()
            }
        }
    }
}

fun offlineWeekPayload(week: Int, content: WeekContent, size: WeekSizeView? = null): WeekPayload =
    WeekPayload(week, null, "unknown", content, size)

internal const val WEEK_CACHE_VERSION = 2

internal fun weekCacheJson(payload: WeekPayload): String {
    val content = payload.content
    val size = payload.size
    return apiGson.toJson(
        StoredWeek(
            cacheVersion = WEEK_CACHE_VERSION,
            currentWeek = payload.currentWeek,
            timing = payload.timing,
            title = content?.title,
            summary = content?.summary,
            babyDevelopment = content?.babyDevelopment,
            motherChanges = content?.motherChanges,
            notes = content?.notes,
            sources = content?.sources,
            size = size?.let {
                StoredSize(it.comparisonName, it.lengthCm, it.measurementType, it.weightGrams, it.imageKey, it.sourceName)
            },
        ),
    )
}

internal fun weekCachePayload(raw: String, week: Int): WeekPayload? {
    val stored = storedWeek(raw) ?: return null
    if (stored.cacheVersion != WEEK_CACHE_VERSION) {
        return null
    }
    return WeekPayload(week, stored.currentWeek, stored.timing ?: "unknown", weekContent(stored), stored.size?.toView())
}

internal fun weekCacheContent(raw: String): WeekContent? = storedWeek(raw)?.let { weekContent(it) }

private fun storedWeek(raw: String): StoredWeek? =
    try {
        apiGson.fromJson(raw, StoredWeek::class.java)
    } catch (_: Exception) {
        null
    }

private fun weekContent(stored: StoredWeek): WeekContent? = sourcedNote(
    title = stored.title.orEmpty(),
    summary = stored.summary.orEmpty(),
    babyDevelopment = stored.babyDevelopment.orEmpty(),
    motherChanges = stored.motherChanges.orEmpty(),
    notes = stored.notes.orEmpty(),
    sources = stored.sources.orEmpty(),
)

private data class StoredWeek(
    val cacheVersion: Int? = null,
    val currentWeek: Int? = null,
    val timing: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val babyDevelopment: String? = null,
    val motherChanges: String? = null,
    val notes: String? = null,
    val sources: List<WeekSource>? = null,
    val size: StoredSize? = null,
)

private data class StoredSize(
    val comparisonName: String? = null,
    val lengthCm: Double? = null,
    val measurementType: String? = null,
    val weightGrams: Double? = null,
    val imageKey: String? = null,
    val sourceName: String? = null,
) {
    fun toView(): WeekSizeView? {
        val name = comparisonName?.trim().orEmpty()
        val length = lengthCm
        val measurement = measurementType
        val source = sourceName?.trim().orEmpty()
        if (name.isEmpty() || length == null || length <= 0.0 || source.isEmpty() || measurement == null) {
            return null
        }
        if (measurement != "crown_rump" && measurement != "crown_heel") {
            return null
        }
        val weight = weightGrams?.takeIf { it > 0.0 }
        return WeekSizeView(name, length, measurement, weight, imageKey?.takeIf { it.isNotBlank() }, source)
    }
}
