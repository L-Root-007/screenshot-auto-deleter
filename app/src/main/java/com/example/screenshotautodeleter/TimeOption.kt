package com.example.screenshotautodeleter

data class TimeOption(val label: String, val minutes: Long)

object TimeOptions {
    val all = listOf(
        TimeOption("45 min", 45),
        TimeOption("1 hour", 60),
        TimeOption("2 hours", 120),
        TimeOption("24 hours", 24 * 60),
        TimeOption("Keep", -1)
    )
}
