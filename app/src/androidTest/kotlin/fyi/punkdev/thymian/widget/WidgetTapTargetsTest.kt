package fyi.punkdev.thymian.widget

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fyi.punkdev.thymian.R
import fyi.punkdev.thymian.composition.CompositionRoot
import fyi.punkdev.thymian.domain.WidgetState
import fyi.punkdev.thymian.domain.location.LocationSourceUsed
import fyi.punkdev.thymian.domain.settings.SettingDeclarations
import fyi.punkdev.thymian.domain.settings.WidgetSettings
import fyi.punkdev.thymian.domain.sizing.WidgetSize
import fyi.punkdev.thymian.domain.weather.CurrentWeather
import fyi.punkdev.thymian.domain.weather.WeatherCondition
import fyi.punkdev.thymian.domain.weather.WeatherSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.util.Locale

/** Specification 1.3 and CWD12: the clock opens alarms, the weather refreshes. */
@RunWith(AndroidJUnit4::class)
class WidgetTapTargetsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val wide = WidgetSize(360f, 80f)
    private val snapshot =
        WeatherSnapshot(
            CurrentWeather(4.5, WeatherCondition.CLEAR, isDay = true),
            "Berlin",
            LocationSourceUsed.DEVICE_RECENT,
            Instant.now(),
        )

    private fun applied(): View =
        WidgetRenderer
            .renderForSize(context, WidgetState(WidgetSettings.defaults(), listOf(wide), snapshot), Locale.UK, wide)
            .apply(context, FrameLayout(context))

    @Test
    fun `the clock and the weather each have a tap action`() {
        val widgetView = applied()

        assertTrue(widgetView.findViewById<View>(R.id.clock_block).hasOnClickListeners())
        assertTrue(widgetView.findViewById<View>(R.id.weather_block).hasOnClickListeners())
    }

    @Test
    fun `a chosen app that is not installed is still tried so the failure is recorded`() {
        // Specification 8.15: dropping it while drawing the widget left no trace of the failure.
        val settings =
            WidgetSettings
                .defaults()
                .with(SettingDeclarations.WEATHER_TAP_OPENS_APP, true)
                .with(SettingDeclarations.WEATHER_TAP_APP_PACKAGE, "fyi.punkdev.thymian.no.such.app")
        val widgetView =
            WidgetRenderer
                .renderForSize(context, WidgetState(settings, listOf(wide), snapshot), Locale.UK, wide)
                .apply(context, FrameLayout(context))
        val tappedFrom = Instant.now()

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            widgetView.findViewById<View>(R.id.weather_block).performClick()
        }

        assertEquals(
            listOf("side=weather action=refresh_and_open", "side=weather reason=app_not_found"),
            tapEventsSince(tappedFrom),
        )
    }

    private fun tapEventsSince(tappedFrom: Instant): List<String> {
        fun recorded() =
            CompositionRoot
                .diagnosticsHistory(context)
                .events()
                .filter { event -> !event.occurredAt.isBefore(tappedFrom) && event.kind in setOf("tapped", "tap_failed") }
                .map { event -> event.detail }
        repeat(50) {
            if (recorded().size >= 2) return recorded()
            Thread.sleep(100)
        }
        return recorded()
    }
}
