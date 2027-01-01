package fyi.punkdev.thymian.weather

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fyi.punkdev.thymian.composition.CompositionRoot
import fyi.punkdev.thymian.domain.weather.RefreshTrigger
import fyi.punkdev.thymian.widget.TestWidgetHost
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** A refused refresh says what asked for it (specification 7.6 and 8.15). Skipped on a phone with its own widget. */
@RunWith(AndroidJUnit4::class)
class ThrottledCauseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val widgetHost = TestWidgetHost(context)

    @Before
    fun placeAWidget() {
        widgetHost.removeAll()
        assumeTrue("the phone has its own widget", widgetHost.placedWidgetCount() == 0)
        widgetHost.place()
    }

    @After
    fun removeTestWidgets() {
        widgetHost.removeAll()
        WeatherRefreshWorker.cancelAll(context)
    }

    private fun refusalAfter(broadcastAction: String): String? {
        WeatherRefreshWorker.cancelAll(context)
        // An attempt just now, so the refresh the broadcast asks for is refused before any location is used.
        CompositionRoot.refreshThrottle(context).tryStart(RefreshTrigger.USER_REQUESTED)
        val askedAt = Instant.now()
        RefreshScheduleReceiver().onReceive(context, Intent(broadcastAction))
        repeat(50) {
            val refusals =
                CompositionRoot
                    .diagnosticsHistory(context)
                    .events()
                    .filter { event -> event.kind == "throttled" && !event.occurredAt.isBefore(askedAt) }
                    // The schedule starts with the broadcast too, and may be refused first.
                    .filter { event -> event.detail != "trigger=SCHEDULE" }
            if (refusals.isNotEmpty()) return refusals.first().detail
            Thread.sleep(100)
        }
        return null
    }

    @Test
    fun `a refresh refused after an app update says so`() {
        assertEquals("trigger=APP_UPDATE", refusalAfter(Intent.ACTION_MY_PACKAGE_REPLACED))
    }

    @Test
    fun `a refresh refused after a reboot says so`() {
        assertEquals("trigger=REBOOT", refusalAfter(Intent.ACTION_BOOT_COMPLETED))
    }
}
