package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.RoutineDto
import com.qawmierp.apk.ui.portal.RoutineClock
import com.qawmierp.apk.ui.portal.RoutineSlotStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoutineClockTest {

    private fun slot(start: String, end: String) =
        RoutineDto(id = start, start_time = start, end_time = end)

    private val day = listOf(
        slot("06:00", "08:00"),
        slot("09:30", "11:30"),
        slot("11:30", "13:00")
    )

    @Test
    fun `parses server time formats tolerantly`() {
        assertEquals(360, RoutineClock.parseMinutes("06:00"))
        assertEquals(360, RoutineClock.parseMinutes("06:00:00"))
        assertEquals(360, RoutineClock.parseMinutes("6:00 AM"))
        assertEquals(780, RoutineClock.parseMinutes("1:00 PM"))
        assertEquals(0, RoutineClock.parseMinutes("12:00 AM"))
        assertEquals(570, RoutineClock.parseMinutes("৯:৩০"))
        assertNull(RoutineClock.parseMinutes(null))
        assertNull(RoutineClock.parseMinutes(""))
        assertNull(RoutineClock.parseMinutes("not-a-time"))
    }

    @Test
    fun `live next and past follow the clock`() {
        val now = 10 * 60 + 54 // inside the second slot
        assertEquals(1, RoutineClock.liveIndex(day, now))
        assertEquals(1, RoutineClock.focusIndex(day, now))
        assertEquals(RoutineSlotStatus.Past, RoutineClock.statusAt(day, 0, now))
        assertEquals(RoutineSlotStatus.Live, RoutineClock.statusAt(day, 1, now))
        assertEquals(RoutineSlotStatus.Next, RoutineClock.statusAt(day, 2, now))
        assertEquals(36, RoutineClock.minutesUntilBoundary(day[1], now))
    }

    @Test
    fun `between classes focus is the next slot`() {
        val now = 8 * 60 + 30
        assertEquals(-1, RoutineClock.liveIndex(day, now))
        assertEquals(1, RoutineClock.focusIndex(day, now))
        assertEquals(RoutineSlotStatus.Next, RoutineClock.statusAt(day, 1, now))
        assertEquals(RoutineSlotStatus.Upcoming, RoutineClock.statusAt(day, 2, now))
        assertEquals(60, RoutineClock.minutesUntilBoundary(day[1], now))
    }

    @Test
    fun `after the last class focus stays on it as past`() {
        val now = 20 * 60
        assertEquals(2, RoutineClock.focusIndex(day, now))
        assertEquals(RoutineSlotStatus.Past, RoutineClock.statusAt(day, 2, now))
    }

    @Test
    fun `progress is the elapsed fraction of a live slot`() {
        val p = RoutineClock.progress(day[1], 10 * 60 + 30)
        assertEquals(0.5f, p, 0.001f)
        assertEquals(0f, RoutineClock.progress(slot("x", "y"), 600), 0.001f)
    }
}
