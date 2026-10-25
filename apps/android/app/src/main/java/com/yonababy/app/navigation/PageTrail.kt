package com.yonababy.app.navigation

data class PageTrail(val page: String = "hub", val behind: String = "") {
    fun open(next: String): PageTrail {
        if (next.isBlank() || next == page) return this
        val nextBehind = if (behind.isEmpty()) page else "$behind|$page"
        return PageTrail(next, nextBehind)
    }

    fun pop(): PageTrail? {
        if (behind.isEmpty()) return null
        val parts = behind.split('|')
        return PageTrail(parts.last(), parts.dropLast(1).joinToString("|"))
    }

    fun replace(next: String): PageTrail = PageTrail(if (next.isBlank()) page else next, "")
}
