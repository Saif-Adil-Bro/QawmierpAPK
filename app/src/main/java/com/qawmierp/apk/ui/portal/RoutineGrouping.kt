package com.qawmierp.apk.ui.portal

import com.qawmierp.apk.core.network.dto.RoutineDto
import java.util.Calendar

/**
 * Weekly routine grouping. Server day_of_week arrives in English or Bangla
 * (web lib/routine-helper.ts DAY_TRANSLATIONS); order is Saturday-first,
 * matching the madrasa week. Unknown days sort last under "অন্যান্য".
 */
object RoutineDays {
    val ORDER: List<Pair<String, String>> = listOf(
        "Saturday" to "শনিবার",
        "Sunday" to "রবিবার",
        "Monday" to "সোমবার",
        "Tuesday" to "মঙ্গলবার",
        "Wednesday" to "বুধবার",
        "Thursday" to "বৃহস্পতিবার",
        "Friday" to "শুক্রবার"
    )

    /** Saturday=0 .. Friday=6, unknown = -1. Accepts English or Bangla names. */
    fun dayIndex(day: String?): Int {
        val d = day?.trim() ?: return -1
        return ORDER.indexOfFirst { (en, bn) ->
            d.equals(en, ignoreCase = true) || d == bn
        }
    }

    fun banglaLabel(index: Int): String =
        ORDER.getOrNull(index)?.second ?: "অন্যান্য"

    /** Calendar.DAY_OF_WEEK (Sun=1..Sat=7) -> Saturday-first index. */
    fun todayIndex(calendarDayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)): Int =
        when (calendarDayOfWeek) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> -1
        }

    fun todayRoutines(
        routines: List<RoutineDto>,
        today: Int = todayIndex()
    ): List<RoutineDto> = routines
        .filter { dayIndex(it.day_of_week) == today }
        .sortedBy { it.start_time ?: "" }

    /** Day label (Bangla) to that day's routines, Saturday-first, empty days omitted. */
    fun groupByDay(routines: List<RoutineDto>): List<Pair<String, List<RoutineDto>>> {
        val grouped = routines.groupBy { dayIndex(it.day_of_week) }
        return grouped.keys
            .sortedWith(compareBy { if (it < 0) Int.MAX_VALUE else it })
            .map { idx ->
                banglaLabel(idx) to grouped[idx].orEmpty().sortedBy { it.start_time ?: "" }
            }
    }
}
