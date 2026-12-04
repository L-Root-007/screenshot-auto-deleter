package com.example.screenshotautodeleter

data class TimeOption(val label: String, val minutes: Long)

object TimeOptions {
    // Matches the "Mark" popup: 45 minutes, 2 hours, 3 days, Keep.
    val all = listOf(
        TimeOption("45 minutes", 45),
        TimeOption("2 hours", 120),
        TimeOption("3 days", 3 * 24 * 60),
        TimeOption("Keep", -1)
    )
}
