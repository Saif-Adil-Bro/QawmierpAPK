package com.qawmierp.apk.ui.portal

import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.RoutineDto
import java.util.Calendar

/**
 * Weekly routine grouping. Server day_of_week arrives in English or Bangla
 * (web lib/routine-helper.ts DAY_TRANSLATIONS); order is Saturday-first,
 * matching the madrasa week. Unknown days sort last under "অন্যান্য".
 */
object RoutineDays {
    // English server value to localized display label (Saturday-first).
    val ORDER: List<Pair<String, Int>> = listOf(
        "Saturday" to R.string.portal_day_saturday,
        "Sunday" to R.string.portal_day_sunday,
        "Monday" to R.string.portal_day_monday,
        "Tuesday" to R.string.portal_day_tuesday,
        "Wednesday" to R.string.portal_day_wednesday,
        "Thursday" to R.string.portal_day_thursday,
        "Friday" to R.string.portal_day_friday
    )

    // Bangla day names as the server may send them in day_of_week; these are
    // matching keys (not display text), kept so Bangla values still resolve
    // when the UI language is English. Also the fallback label when
    // AppStrings is not initialized (unit tests).
    private val SERVER_BN_DAYS = listOf(
        "শনিবার", "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার"
    )

    /** Saturday=0 .. Friday=6, unknown = -1. Accepts English or Bangla names. */
    fun dayIndex(day: String?): Int {
        val d = day?.trim() ?: return -1
        return ORDER.indices.firstOrNull { i ->
            d.equals(ORDER[i].first, ignoreCase = true) || d == SERVER_BN_DAYS[i]
        } ?: -1
    }

    fun banglaLabel(index: Int): String {
        val resId = ORDER.getOrNull(index)?.second ?: R.string.portal_other
        return runCatching { AppStrings.get(resId) }
            .getOrElse { SERVER_BN_DAYS.getOrNull(index) ?: "অন্যান্য" }
    }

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
