package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object WeekUtils {
    private val polishLocale = Locale.forLanguageTag("pl-PL")

    private fun mondayFirstCalendar(): Calendar =
        Calendar.getInstance(polishLocale).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }

    fun currentWeekKey(): String {
        val cal = mondayFirstCalendar()
        return calendarToWeekKey(cal)
    }

    fun todayDayOfWeek(): Int {
        val cal = mondayFirstCalendar()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun shiftWeekKey(weekKey: String, deltaWeeks: Int): String {
        val cal = weekKeyToMondayCalendar(weekKey)
        cal.add(Calendar.WEEK_OF_YEAR, deltaWeeks)
        return calendarToWeekKey(cal)
    }

    fun weekTitleLabel(weekKey: String): String {
        val current = currentWeekKey()
        return when (weekKey) {
            current -> "Ten tydzień"
            shiftWeekKey(current, 1) -> "Następny tydzień"
            shiftWeekKey(current, -1) -> "Poprzedni tydzień"
            else -> "Tydzień ${weekKey.substringAfter("-W", weekKey)}"
        }
    }

    fun weekDateRangeLabel(weekKey: String): String {
        val start = weekKeyToMondayCalendar(weekKey)
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 6) }
        val startFmt = SimpleDateFormat("d MMM", polishLocale)
        val endFmt = SimpleDateFormat("d MMM yyyy", polishLocale)
        return "${startFmt.format(start.time)} – ${endFmt.format(end.time)}"
    }

    fun dayDateShort(weekKey: String, dayOfWeek: Int): String {
        val cal = weekKeyToMondayCalendar(weekKey)
        cal.add(Calendar.DAY_OF_MONTH, (dayOfWeek - 1).coerceIn(0, 6))
        val fmt = SimpleDateFormat("dd.MM", polishLocale)
        return fmt.format(cal.time)
    }

    fun dayNamePl(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Poniedziałek"
        2 -> "Wtorek"
        3 -> "Środa"
        4 -> "Czwartek"
        5 -> "Piątek"
        6 -> "Sobota"
        7 -> "Niedziela"
        else -> "Poniedziałek"
    }

    fun dayShortPl(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Pon"
        2 -> "Wt"
        3 -> "Śr"
        4 -> "Czw"
        5 -> "Pt"
        6 -> "Sob"
        7 -> "Nie"
        else -> "Pon"
    }

    private fun calendarToWeekKey(cal: Calendar): String {
        val weekYear = cal.weekYear
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", weekYear, week)
    }

    private fun weekKeyToMondayCalendar(weekKey: String): Calendar {
        val parts = weekKey.split("-W")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: mondayFirstCalendar().weekYear
        val week = parts.getOrNull(1)?.toIntOrNull() ?: mondayFirstCalendar().get(Calendar.WEEK_OF_YEAR)
        return mondayFirstCalendar().apply {
            clear()
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            setWeekDate(year, week, Calendar.MONDAY)
        }
    }
}
