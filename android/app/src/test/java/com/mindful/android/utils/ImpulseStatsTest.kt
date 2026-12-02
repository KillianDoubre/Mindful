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

import com.mindful.android.utils.ImpulseStats.Event
import org.junit.Assert.assertEquals
import org.junit.Test

class ImpulseStatsTest {

    @Test
    fun `delay grows with the number of openings of the day`() {
        assertEquals(10, ImpulseStats.delaySecondsFor(1))
        assertEquals(15, ImpulseStats.delaySecondsFor(2))
        assertEquals(25, ImpulseStats.delaySecondsFor(3))
        assertEquals(35, ImpulseStats.delaySecondsFor(4))
        assertEquals(35, ImpulseStats.delaySecondsFor(40))
        // Defensive: never below the first step
        assertEquals(10, ImpulseStats.delaySecondsFor(0))
    }

    @Test
    fun `records events on today's row`() {
        var raw = ""
        raw = ImpulseStats.record(raw, "2026-12-01", Event.OPEN)
        raw = ImpulseStats.record(raw, "2026-12-01", Event.OPEN)
        raw = ImpulseStats.record(raw, "2026-12-01", Event.RESISTED)
        raw = ImpulseStats.record(raw, "2026-12-01", Event.CONTINUED)

        assertEquals(
            listOf(ImpulseStats.Day("2026-12-01", opens = 2, resisted = 1, continued = 1)),
            ImpulseStats.decode(raw),
        )
        assertEquals(2, ImpulseStats.opensOn(raw, "2026-12-01"))
        assertEquals(0, ImpulseStats.opensOn(raw, "2026-12-02"))
    }

    @Test
    fun `a new day starts its own row and old days are kept`() {
        var raw = ImpulseStats.record("", "2026-11-30", Event.RESISTED)
        raw = ImpulseStats.record(raw, "2026-12-01", Event.OPEN)

        assertEquals(
            listOf(
                ImpulseStats.Day("2026-11-30", resisted = 1),
                ImpulseStats.Day("2026-12-01", opens = 1),
            ),
            ImpulseStats.decode(raw),
        )
    }

    @Test
    fun `keeps only the most recent days`() {
        var raw = ""
        for (day in 1..40) {
            raw = ImpulseStats.record(raw, "2026-01-%02d".format(day), Event.OPEN)
        }
        val days = ImpulseStats.decode(raw)
        assertEquals(ImpulseStats.KEPT_DAYS, days.size)
        assertEquals("2026-01-40", days.last().date)
    }

    @Test
    fun `garbage is ignored instead of crashing the overlay`() {
        assertEquals(emptyList<ImpulseStats.Day>(), ImpulseStats.decode("nope;;1|2"))
        assertEquals(
            listOf(ImpulseStats.Day("2026-12-01", opens = 1)),
            ImpulseStats.decode(ImpulseStats.record("broken|x", "2026-12-01", Event.OPEN)),
        )
    }
}
