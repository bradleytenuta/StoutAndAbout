package com.bradleytenuta.stoutandabout.util

import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

/**
 * Injectable local-clock provider used for forced Day/Night theming (21:00-05:59 Night Mode)
 * and recording visit timestamps / local dates (`YYYY-MM-DD`).
 */
object AppClock {
    @Volatile
    var clock: Clock = Clock.systemDefaultZone()
        private set

    fun currentEpochMs(targetClock: Clock = clock): Long = targetClock.millis()

    fun currentLocalDate(targetClock: Clock = clock): LocalDate = LocalDate.now(targetClock)

    fun currentLocalTime(targetClock: Clock = clock): LocalTime = LocalTime.now(targetClock)

    /**
     * Night Mode runs from 21:00 through 05:59 local device time; Day Mode runs 06:00 through 20:59.
     */
    fun isNightTime(targetClock: Clock = clock): Boolean {
        val hour = LocalTime.now(targetClock).hour
        return hour >= NIGHT_START_HOUR || hour < DAY_START_HOUR
    }

    fun setClockForTesting(testClock: Clock) {
        clock = testClock
    }

    fun reset() {
        clock = Clock.systemDefaultZone()
    }

    const val DAY_START_HOUR = 6
    const val NIGHT_START_HOUR = 21
}
