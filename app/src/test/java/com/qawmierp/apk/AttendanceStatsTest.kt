package com.qawmierp.apk

import com.qawmierp.apk.core.attendanceStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Same formula as web lib/portal/rules.ts attendanceStats. */
class AttendanceStatsTest {

    @Test
    fun `3 present 9 absent 70 leave is 25 percent`() {
        val statuses = List(3) { "Present" } + List(9) { "Absent" } + List(70) { "Leave" }
        val stats = attendanceStats(statuses)
        assertEquals(3, stats.present)
        assertEquals(9, stats.absent)
        assertEquals(70, stats.leave)
        assertEquals(82, stats.total)
        assertEquals(25, stats.percentage)
    }

    @Test
    fun `late counts in denominator and result rounds`() {
        // 1 / (1 present + 1 late + 1 absent) = 33.33 -> 33
        val stats = attendanceStats(listOf("Present", "Late", "Absent", "Leave"))
        assertEquals(33, stats.percentage)
    }

    @Test
    fun `only leave has no percentage`() {
        assertNull(attendanceStats(listOf("Leave", "leave")).percentage)
        assertNull(attendanceStats(emptyList()).percentage)
    }
}
