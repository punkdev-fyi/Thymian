package fyi.punkdev.thymian.widget

import android.content.Context
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fyi.punkdev.thymian.R
import fyi.punkdev.thymian.domain.ClockMode
import fyi.punkdev.thymian.domain.TemperatureUnit
import fyi.punkdev.thymian.domain.WidgetState
import fyi.punkdev.thymian.domain.location.LocationSourceUsed
import fyi.punkdev.thymian.domain.settings.SettingDeclarations
import fyi.punkdev.thymian.domain.settings.WidgetSettings
import fyi.punkdev.thymian.domain.sizing.SizeBucket
import fyi.punkdev.thymian.domain.sizing.SizeLayoutPolicy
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

/**
 * The two sides of the wide layout never overlap, however long the place name,
 * and the temperature is never cut (specification 8.9).
 */
@RunWith(AndroidJUnit4::class)
class WideLayoutFitTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    // The longest name kept, and the widest weather: stale, with three characters of temperature.
    private val widestWeather =
        WeatherSnapshot(
            CurrentWeather(temperatureCelsius = -12.0, condition = WeatherCondition.CLEAR, isDay = true),
            placeName = "Wembley Park and Kingsbury, Middlesex UK",
            locationSource = LocationSourceUsed.DEVICE_RECENT,
            fetchedAt = Instant.now().minusSeconds(2 * 60 * 60),
        )

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()

    private fun laidOut(
        size: WidgetSize,
        settings: WidgetSettings,
        weather: WeatherSnapshot = widestWeather,
    ): ViewGroup {
        val widgetView =
            WidgetRenderer
                .renderForSize(context, WidgetState(settings, listOf(size), weather), Locale.UK, size)
                .apply(context, FrameLayout(context)) as ViewGroup
        // The widest time and a long date, so the result does not depend on when the test runs.
        showAlways(widgetView.findViewById(R.id.clock_digits), "'20:48'")
        showAlways(widgetView.findViewById(R.id.clock_date), "'Wed, 30 September'")
        widgetView.measure(
            View.MeasureSpec.makeMeasureSpec(dp(size.widthDp), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(dp(size.heightDp), View.MeasureSpec.EXACTLY),
        )
        widgetView.layout(0, 0, dp(size.widthDp), dp(size.heightDp))
        return widgetView
    }

    private fun showAlways(
        clockView: TextClock,
        pattern: String,
    ) {
        clockView.format12Hour = pattern
        clockView.format24Hour = pattern
    }

    private fun ViewGroup.leftEdgeOf(descendant: View): Int {
        val bounds = android.graphics.Rect(0, 0, descendant.width, descendant.height)
        offsetDescendantRectToMyCoords(descendant, bounds)
        return bounds.left
    }

    private fun ViewGroup.rightEdgeOf(descendant: View): Int = leftEdgeOf(descendant) + descendant.width

    @Test
    fun `a long place name never reaches the clock at any wide size`() {
        for (twelveHour in listOf(false, true)) {
            for (widthDp in 240..600 step 20) {
                for (heightDp in 40..140 step 20) {
                    val size = WidgetSize(widthDp.toFloat(), heightDp.toFloat())
                    assertEquals(SizeBucket.WIDE, SizeLayoutPolicy.layoutFor(size).bucket)
                    val clockMode = if (twelveHour) ClockMode.TWELVE_HOUR else ClockMode.TWENTY_FOUR_HOUR
                    val widgetView =
                        laidOut(
                            size,
                            WidgetSettings
                                .defaults()
                                .with(SettingDeclarations.CLOCK_MODE, clockMode)
                                .with(SettingDeclarations.TEMPERATURE_UNIT, TemperatureUnit.CELSIUS),
                        )
                    val temperature = widgetView.findViewById<TextView>(R.id.weather_temperature)
                    val place = widgetView.findViewById<TextView>(R.id.weather_place)
                    val clockRight = widgetView.rightEdgeOf(widgetView.findViewById(R.id.clock_block))
                    val where = "$widthDp by $heightDp, twelve hour $twelveHour"

                    assertTrue("overlap at $where", clockRight <= widgetView.leftEdgeOf(widgetView.findViewById(R.id.weather_block)))
                    assertEquals("place name lines at $where", 1, place.lineCount)
                    assertEquals("temperature lines at $where", 1, temperature.lineCount)
                    assertTrue("temperature cut at $where", temperature.layout.getLineWidth(0) <= temperature.width + 1)
                }
            }
        }
    }

    @Test
    fun `a short place name is shown whole at the end of the widget`() {
        val widgetView = laidOut(WidgetSize(360f, 80f), WidgetSettings.defaults(), widestWeather.copy(placeName = "Berlin"))
        val place = widgetView.findViewById<TextView>(R.id.weather_place)

        assertEquals(0, place.layout.getEllipsisCount(0))
        assertEquals(widgetView.width - widgetView.paddingRight, widgetView.rightEdgeOf(place))
    }
}
