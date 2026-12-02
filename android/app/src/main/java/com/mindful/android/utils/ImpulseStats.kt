/*
 *
 *  *
 *  *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  *  * Author : Pawan Nagar (https://github.com/akaMrNagar/Mindful)
 *  *  *
 *  *  * This source code is licensed under the GPL-2.0 license license found in the
 *  *  * LICENSE file in the root directory of this source tree.
 *  *
 *
 */
package com.mindful.android.utils

/**
 * Daily counters of the mindful pause (conscious-opening overlay): how many
 * times it was shown, and how many impulses were resisted (Cancel or a
 * suggestion) versus continued.
 *
 * Stored as `date|opens|resisted|continued` rows joined by `;`, oldest first,
 * so it needs nothing beyond plain strings (and is testable on the JVM).
 */
object ImpulseStats {
    /** Enough for the weekly review, with room for the previous week. */
    const val KEPT_DAYS = 35

    /// Pause length by opening of the day: the brain stops noticing a
    /// constant delay, so each new opening waits a bit longer.
    private val DELAY_STEPS_SEC = intArrayOf(10, 15, 25, 35)

    enum class Event { OPEN, RESISTED, CONTINUED }

    data class Day(
        val date: String,
        val opens: Int = 0,
        val resisted: Int = 0,
        val continued: Int = 0,
    )

    /** Pause length for the [opensToday]-th opening of the day (1-based). */
    fun delaySecondsFor(opensToday: Int): Int =
        DELAY_STEPS_SEC[(opensToday - 1).coerceIn(0, DELAY_STEPS_SEC.lastIndex)]

    fun decode(raw: String): List<Day> = raw.split(';').mapNotNull { row ->
        val parts = row.split('|')
        if (parts.size != 4 || parts[0].isBlank()) return@mapNotNull null
        Day(
            date = parts[0],
            opens = parts[1].toIntOrNull() ?: return@mapNotNull null,
            resisted = parts[2].toIntOrNull() ?: return@mapNotNull null,
            continued = parts[3].toIntOrNull() ?: return@mapNotNull null,
        )
    }

    fun encode(days: List<Day>): String = days.joinToString(";") {
        "${it.date}|${it.opens}|${it.resisted}|${it.continued}"
    }

    /** [raw] with [event] counted on [today] (`yyyy-MM-dd`). */
    fun record(raw: String, today: String, event: Event): String {
        val days = decode(raw).toMutableList()
        val index = days.indexOfFirst { it.date == today }
        val current = if (index >= 0) days[index] else Day(today)
        val updated = when (event) {
            Event.OPEN -> current.copy(opens = current.opens + 1)
            Event.RESISTED -> current.copy(resisted = current.resisted + 1)
            Event.CONTINUED -> current.copy(continued = current.continued + 1)
        }
        if (index >= 0) days[index] = updated else days.add(updated)
        return encode(days.takeLast(KEPT_DAYS))
    }

    fun opensOn(raw: String, date: String): Int =
        decode(raw).firstOrNull { it.date == date }?.opens ?: 0
}
