package io.github.feliperce.aabtoapk.utils.date

import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

fun getCurrentInstant(): Instant =
    Clock.System.now()

fun Instant.addHour(hour: Int): Instant =
    plus(hour.hours)
