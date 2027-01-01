package fyi.punkdev.thymian.domain.weather

import fyi.punkdev.thymian.domain.RefreshPolicy
import fyi.punkdev.thymian.domain.location.LocationSourceUsed
import fyi.punkdev.thymian.domain.location.LocationUnavailableReason
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

/** A failed scheduled refresh is tried once more before the next one is due (specification 8.3). */
class RefreshRetryPolicyTest {
    private val refreshed =
        RefreshOutcome.Refreshed(
            WeatherSnapshot(
                CurrentWeather(4.5, WeatherCondition.RAIN, isDay = true),
                "Berlin",
                LocationSourceUsed.DEVICE_RECENT,
                Instant.parse("2027-01-01T12:00:00Z"),
            ),
        )

    private fun failedWith(failure: WeatherFetchFailure) = RefreshOutcome.WeatherUnavailable(failure, LocationSourceUsed.DEVICE_RECENT)

    @Test
    fun `every kind of weather failure is retried once`() {
        WeatherFetchFailure.entries.forEach { failure ->
            assertTrue(RefreshRetryPolicy.shouldRetry(failedWith(failure), retriesSoFar = 0), failure.name)
            assertEquals(false, RefreshRetryPolicy.shouldRetry(failedWith(failure), retriesSoFar = 1), failure.name)
        }
    }

    @Test
    fun `a missing location is retried but a refused permission is not`() {
        assertTrue(RefreshRetryPolicy.shouldRetry(RefreshOutcome.LocationUnavailable(LocationUnavailableReason.NO_FIX), retriesSoFar = 0))
        assertEquals(
            false,
            RefreshRetryPolicy.shouldRetry(
                RefreshOutcome.LocationUnavailable(LocationUnavailableReason.PERMISSION_DENIED),
                retriesSoFar = 0,
            ),
        )
    }

    @Test
    fun `a refresh that worked is not retried`() {
        assertEquals(false, RefreshRetryPolicy.shouldRetry(refreshed, retriesSoFar = 0))
    }

    @Test
    fun `the retry comes after the throttle allows it and before the next scheduled refresh`() {
        assertTrue(RefreshRetryPolicy.RETRY_DELAY >= RefreshThrottle.MINIMUM_AUTOMATIC_GAP)
        assertTrue(RefreshRetryPolicy.RETRY_DELAY < RefreshPolicy.REFRESH_INTERVAL)
    }
}
