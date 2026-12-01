package com.example.fittrack.data.model

/**
 * Daily workout reminder chosen in Settings.
 * The reminder fires once a day at [hour]:[minute] (24-hour local time) when [enabled].
 */
data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = DEFAULT_MINUTE
) {
    init {
        require(hour in 0..23) { "Hour must be between 0 and 23" }
        require(minute in 0..59) { "Minute must be between 0 and 59" }
    }

    companion object {
        const val DEFAULT_HOUR = 18
        const val DEFAULT_MINUTE = 0
    }
}
