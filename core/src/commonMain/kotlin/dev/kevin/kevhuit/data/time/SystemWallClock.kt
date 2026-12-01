package dev.kevin.kevhuit.data.time

import dev.kevin.kevhuit.domain.repository.WallClock
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Heure du téléphone. */
class SystemWallClock : WallClock {
    @OptIn(ExperimentalTime::class)
    override fun millis(): Long = Clock.System.now().toEpochMilliseconds()
}
