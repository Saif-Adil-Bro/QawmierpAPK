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

    /** Sorts slots chronologically by parsed start_time (unparseable/missing last). */
    fun sortByStartTime(routines: List<RoutineDto>): List<RoutineDto> =
        routines.sortedWith(
            compareBy<RoutineDto>(
                { RoutineClock.parseMinutes(it.start_time) ?: Int.MAX_VALUE },
                { RoutineClock.parseMinutes(it.end_time) ?: Int.MAX_VALUE },
                { it.start_time?.trim().orEmpty() },
                { it.id }
            )
        )

    fun todayRoutines(
        routines: List<RoutineDto>,
        today: Int = todayIndex()
    ): List<RoutineDto> = sortByStartTime(
        routines.filter { dayIndex(it.day_of_week) == today }
    )

    /**
     * Resolves today's slots for the teacher home carousel:
     * prefers the server-computed `home.today_routine` (or top-level `today_routine`)
     * when present — even if explicitly empty (e.g. Friday off-day) — and falls back
     * to filtering `routines` on older servers. Always sorted chronologically.
     */
    fun resolveTeacherTodayRoutines(
        homeTodayRoutine: List<RoutineDto>?,
        topLevelTodayRoutine: List<RoutineDto>?,
        allRoutines: List<RoutineDto>,
        today: Int = todayIndex()
    ): List<RoutineDto> {
        val serverToday = homeTodayRoutine ?: topLevelTodayRoutine
        return if (serverToday != null) sortByStartTime(serverToday)
        else todayRoutines(allRoutines, today)
    }

    /** Day label (localized) to that day's routines, Saturday-first, empty days omitted. */
    fun groupByDay(routines: List<RoutineDto>): List<Pair<String, List<RoutineDto>>> {
        val grouped = routines.groupBy { dayIndex(it.day_of_week) }
        return grouped.keys
            .sortedWith(compareBy { if (it < 0) Int.MAX_VALUE else it })
            .map { idx ->
                banglaLabel(idx) to sortByStartTime(grouped[idx].orEmpty())
            }
    }
}

/** Where a routine slot sits relative to the current time (carousel). */
enum class RoutineSlotStatus { Past, Live, Next, Upcoming }

/**
 * Running-routine clock math for the home carousel (template): parses
 * server start/end times tolerantly ("06:00", "06:00:00", "6:00 AM",
 * Bangla digits) and classifies each of today's slots as past / live /
 * next / upcoming. Pure and unit-tested; no data is invented — slots
 * whose times do not parse simply never become "live".
 */
object RoutineClock {

    /** Minutes since midnight, or null when [time] cannot be parsed. */
    fun parseMinutes(time: String?): Int? {
        val raw = time?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val ascii = raw.map { c ->
            if (c in '০'..'৯') ('0' + (c - '০')) else c
        }.joinToString("")
        val match = Regex("""(\d{1,2}):(\d{2})(?::\d{2})?\s*([AaPp][Mm])?""")
            .find(ascii) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (minute !in 0..59) return null
        val meridiem = match.groupValues[3].uppercase()
        when (meridiem) {
            "AM" -> if (hour == 12) hour = 0
            "PM" -> if (hour in 1..11) hour += 12
            "" -> {
                // Optional Bangla meridiem words when AM/PM is omitted.
                val hasAfternoon = raw.contains("দুপুর") || raw.contains("বিকাল") ||
                    raw.contains("বিকেল") || raw.contains("সন্ধ্যা") || raw.contains("রাত")
                val hasMorning = raw.contains("সকাল") || raw.contains("ভোর")
                if (hasAfternoon && hour in 1..11) hour += 12
                else if (hasMorning && hour == 12) hour = 0
            }
        }
        if (hour !in 0..23) return null
        return hour * 60 + minute
    }

    /** Index of the slot running at [nowMinutes], or -1 when none is. */
    fun liveIndex(routines: List<RoutineDto>, nowMinutes: Int): Int =
        routines.indexOfFirst { r ->
            val start = parseMinutes(r.start_time)
            val end = parseMinutes(r.end_time)
            start != null && end != null && nowMinutes in start until end
        }

    /** Index the carousel should open on: live, else next, else last. */
    fun focusIndex(routines: List<RoutineDto>, nowMinutes: Int): Int {
        if (routines.isEmpty()) return 0
        val live = liveIndex(routines, nowMinutes)
        if (live >= 0) return live
        val next = routines.indexOfFirst { r ->
            (parseMinutes(r.start_time) ?: Int.MAX_VALUE) > nowMinutes
        }
        return if (next >= 0) next else routines.lastIndex
    }

    fun statusAt(
        routines: List<RoutineDto>,
        index: Int,
        nowMinutes: Int
    ): RoutineSlotStatus {
        val live = liveIndex(routines, nowMinutes)
        val focus = focusIndex(routines, nowMinutes)
        val end = parseMinutes(routines[index].end_time)
        return when {
            index == live -> RoutineSlotStatus.Live
            end != null && end <= nowMinutes -> RoutineSlotStatus.Past
            live >= 0 && index == live + 1 -> RoutineSlotStatus.Next
            live < 0 && index == focus &&
                (parseMinutes(routines[index].start_time) ?: 0) > nowMinutes ->
                RoutineSlotStatus.Next
            index < focus || (live >= 0 && index < live) -> RoutineSlotStatus.Past
            else -> RoutineSlotStatus.Upcoming
        }
    }

    /** Elapsed fraction 0f..1f of a live slot; 0f when times unknown. */
    fun progress(routine: RoutineDto, nowMinutes: Int): Float {
        val start = parseMinutes(routine.start_time) ?: return 0f
        val end = parseMinutes(routine.end_time) ?: return 0f
        if (end <= start) return 0f
        return ((nowMinutes - start).toFloat() / (end - start)).coerceIn(0f, 1f)
    }

    /** Whole minutes until [routine] ends (live) or starts (next). */
    fun minutesUntilBoundary(routine: RoutineDto, nowMinutes: Int): Int? {
        val start = parseMinutes(routine.start_time)
        val end = parseMinutes(routine.end_time)
        return when {
            start != null && end != null && nowMinutes in start until end -> end - nowMinutes
            start != null && nowMinutes < start -> start - nowMinutes
            else -> null
        }
    }

    /** Current local time as minutes since midnight. */
    fun nowMinutes(calendar: Calendar = Calendar.getInstance()): Int =
        calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
}
