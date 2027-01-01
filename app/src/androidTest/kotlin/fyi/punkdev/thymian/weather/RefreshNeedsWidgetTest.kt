package fyi.punkdev.thymian.weather

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import fyi.punkdev.thymian.composition.CompositionRoot
import fyi.punkdev.thymian.domain.weather.RefreshTrigger
import fyi.punkdev.thymian.widget.TestWidgetHost
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * With no widget left, nothing may find the location or contact Open-Meteo
 * (specification 8.4). Skipped on a phone with its own Thymian widget, where the
 * last widget cannot be removed.
 */
@RunWith(AndroidJUnit4::class)
class RefreshNeedsWidgetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val workManager = WorkManager.getInstance(context)
    private val widgetHost = TestWidgetHost(context)

    @Before
    fun startWithNoWidget() {
        widgetHost.removeAll()
        assumeTrue("the phone has its own widget", widgetHost.placedWidgetCount() == 0)
    }

    @After
    fun removeTestWidgets() = widgetHost.removeAll()

    private fun isScheduled(): Boolean =
        workManager
            .getWorkInfosForUniqueWork(WeatherRefreshWorker.PERIODIC_WORK_NAME)
            .get()
            .any { workInfo -> !workInfo.state.isFinished }

    private fun waitUntil(condition: () -> Boolean): Boolean {
        repeat(50) {
            if (condition()) return true
            Thread.sleep(100)
        }
        return condition()
    }

    @Test
    fun `removing the last widget stops the schedule`() {
        val appWidgetId = widgetHost.place()
        WeatherRefreshWorker.ensurePeriodic(context)
        assertTrue(waitUntil { isScheduled() })

        widgetHost.remove(appWidgetId)

        assertTrue("still scheduled", waitUntil { !isScheduled() })
    }

    @Test
    fun `removing one of two widgets keeps the schedule`() {
        val removedWidgetId = widgetHost.place()
        widgetHost.place()
        WeatherRefreshWorker.ensurePeriodic(context)
        assertTrue(waitUntil { isScheduled() })

        widgetHost.remove(removedWidgetId)
        // Long enough for the removal to have been handled, as the test above shows it is.
        Thread.sleep(2_000)

        assertTrue(isScheduled())
    }

    @Test
    fun `an app update with no widget stops a schedule left behind`() {
        WeatherRefreshWorker.ensurePeriodic(context)
        assertTrue(waitUntil { isScheduled() })

        RefreshScheduleReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))

        assertTrue("still scheduled", waitUntil { !isScheduled() })
    }

    @Test
    fun `a refresh that runs with no widget does nothing`() {
        val startedAt = Instant.now()

        WeatherRefreshWorker.refreshNow(context, RefreshTrigger.USER_REQUESTED)

        assertTrue(
            waitUntil {
                workManager.getWorkInfosForUniqueWork(WeatherRefreshWorker.REFRESH_NOW_WORK_NAME).get().all { workInfo ->
                    workInfo.state.isFinished
                }
            },
        )
        val recorded = CompositionRoot.diagnosticsHistory(context).events().filter { event -> !event.occurredAt.isBefore(startedAt) }
        assertEquals(emptyList<String>(), recorded.map { event -> event.kind })
    }
}
