package com.qawmierp.apk.core

import kotlin.math.roundToInt

/**
 * Attendance rate, identical formula to web `lib/portal/rules.ts`
 * `attendanceStats`: Leave is approved absence — counted in the totals
 * but excluded from the percentage denominator
 * (present + absent + late), rounded to a whole percent.
 * Example: 3 present / 9 absent / 70 leave = 25%.
 */
data class AttendanceStats(
    val present: Int = 0,
    val absent: Int = 0,
    val late: Int = 0,
    val leave: Int = 0
) {
    val total: Int get() = present + absent + late + leave

    /** Null when nothing countable yet (e.g. only Leave rows). */
    val percentage: Int?
        get() {
            val counted = present + absent + late
            return if (counted > 0) (present * 100.0 / counted).roundToInt() else null
        }
}

fun attendanceStats(statuses: Iterable<String>): AttendanceStats {
    var present = 0
    var absent = 0
    var late = 0
    var leave = 0
    for (status in statuses) {
        when (status.trim().lowercase()) {
            "present" -> present++
            "absent" -> absent++
            "late" -> late++
            "leave" -> leave++
        }
    }
    return AttendanceStats(present, absent, late, leave)
}
