package fyi.punkdev.thymian.domain.weather

import fyi.punkdev.thymian.domain.location.LocationUnavailableReason
import java.time.Duration

/**
 * Whether a failed scheduled refresh is tried again before the next one is due
 * (specification 8.3). One retry only: growing waits would soon be longer than
 * the schedule itself, so a phone back online would wait longer for its weather.
 */
object RefreshRetryPolicy {
    /** As long as the throttle holds back automatic refreshes, so the retry is never refused for being too soon. */
    val RETRY_DELAY: Duration = RefreshThrottle.MINIMUM_AUTOMATIC_GAP

    private const val MAXIMUM_RETRIES = 1

    fun shouldRetry(
        outcome: RefreshOutcome,
        retriesSoFar: Int,
    ): Boolean =
        retriesSoFar < MAXIMUM_RETRIES &&
            when (outcome) {
                is RefreshOutcome.Refreshed -> false

                // Trying again cannot change a refused permission.
                is RefreshOutcome.LocationUnavailable -> outcome.reason != LocationUnavailableReason.PERMISSION_DENIED

                is RefreshOutcome.WeatherUnavailable -> true
            }
}
