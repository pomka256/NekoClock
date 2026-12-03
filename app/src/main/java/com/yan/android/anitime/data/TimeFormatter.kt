package com.yan.android.anitime.data

import java.util.Calendar

data class ClockDigits(
    val h1: Int?,
    val h2: Int,
    val m1: Int,
    val m2: Int,
    val amPm: String?
)

object TimeFormatter {
    fun format(
        is24Hour: Boolean,
        showLeadingZero: Boolean,
        calendar: Calendar = Calendar.getInstance()
    ): ClockDigits {
        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val displayHour: Int
        val amPm: String?
        if (is24Hour) {
            displayHour = hour24
            amPm = null
        } else {
            val h12 = hour24 % 12
            displayHour = if (h12 == 0) 12 else h12
            amPm = if (hour24 < 12) "AM" else "PM"
        }

        val h1 = if (!showLeadingZero && displayHour < 10) null else displayHour / 10
        val h2 = displayHour % 10
        val m1 = minute / 10
        val m2 = minute % 10

        return ClockDigits(
            h1 = h1,
            h2 = h2,
            m1 = m1,
            m2 = m2,
            amPm = amPm
        )
    }
}
