package ie.griffith.marioplan.model

import java.util.Calendar
import java.util.Locale
import java.io.Serializable

// A calendar day. month is 0-based, the same as java.util.Calendar.
// Serializable, so the selected day is kept when the phone is rotated.
data class DayKey(val year: Int, val month: Int, val day: Int) : Serializable {
    // Converts the day to a Calendar, which knows the names of months and weekdays.
    private fun toCalendar(): Calendar =
        Calendar.getInstance().apply { clear(); set(year, month, day) }
    fun monthName(): String =
        toCalendar().getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.ENGLISH) ?: ""
    fun weekdayName(): String =
        toCalendar().getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.ENGLISH) ?: ""
}
// Reads today's date from the phone's clock.
fun currentDay(): DayKey {
    val now = Calendar.getInstance()
    return DayKey(
        now.get(Calendar.YEAR),
        now.get(Calendar.MONTH),
        now.get(Calendar.DAY_OF_MONTH)
    )
}