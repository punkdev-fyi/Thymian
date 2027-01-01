package fyi.punkdev.thymian.frontdoor

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fyi.punkdev.thymian.settings.WidgetSettingsActivity
import fyi.punkdev.thymian.widget.TestWidgetHost
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Coming back to the add widget screen after adding one by hand opens its
 * settings (specification 8.6). Skipped on a phone with its own Thymian widget,
 * where that screen never shows.
 */
@RunWith(AndroidJUnit4::class)
class FrontDoorReturnTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val widgetHost = TestWidgetHost(context)

    // Catches the settings screen instead of opening it.
    private val settingsMonitor =
        Instrumentation.ActivityMonitor(
            WidgetSettingsActivity::class.java.name,
            Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null),
            true,
        )

    @Before
    fun startWithNoWidget() {
        // First, because the clean up runs even when the check below skips the test.
        instrumentation.addMonitor(settingsMonitor)
        widgetHost.removeAll()
        assumeTrue("the phone has its own widget", widgetHost.placedWidgetCount() == 0)
    }

    @After
    fun cleanUp() {
        instrumentation.removeMonitor(settingsMonitor)
        widgetHost.removeAll()
    }

    private fun FrontDoorActivity.leaveAndReturn() {
        instrumentation.callActivityOnPause(this)
        instrumentation.callActivityOnResume(this)
    }

    @Test
    fun `returning after adding a widget by hand opens its settings`() {
        ActivityScenario.launch(FrontDoorActivity::class.java).use { scenario ->
            widgetHost.place()
            scenario.onActivity { frontDoor ->
                frontDoor.leaveAndReturn()

                assertTrue(frontDoor.isFinishing)
            }
            assertEquals(1, settingsMonitor.hits)
        }
    }

    @Test
    fun `returning with no widget keeps the add widget screen`() {
        ActivityScenario.launch(FrontDoorActivity::class.java).use { scenario ->
            scenario.onActivity { frontDoor ->
                frontDoor.leaveAndReturn()

                assertFalse(frontDoor.isFinishing)
            }
            assertEquals(0, settingsMonitor.hits)
        }
    }
}
