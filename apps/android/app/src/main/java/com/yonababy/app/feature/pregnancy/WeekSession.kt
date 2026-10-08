package com.yonababy.app.feature.pregnancy

import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload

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

fun offlineWeekPayload(week: Int, content: WeekContent): WeekPayload =
    WeekPayload(week, null, "unknown", content, null)
