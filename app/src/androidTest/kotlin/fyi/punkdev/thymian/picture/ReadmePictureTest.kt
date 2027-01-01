package fyi.punkdev.thymian.picture

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.format.DateFormat
import android.util.DisplayMetrics
import android.view.View
import android.widget.FrameLayout
import android.widget.TextClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fyi.punkdev.thymian.R
import fyi.punkdev.thymian.domain.ClockMode
import fyi.punkdev.thymian.domain.WidgetState
import fyi.punkdev.thymian.domain.location.LocationSourceUsed
import fyi.punkdev.thymian.domain.settings.SettingDeclarations
import fyi.punkdev.thymian.domain.settings.WidgetSettings
import fyi.punkdev.thymian.domain.sizing.WidgetSize
import fyi.punkdev.thymian.domain.weather.CurrentWeather
import fyi.punkdev.thymian.domain.weather.WeatherCondition
import fyi.punkdev.thymian.domain.weather.WeatherSnapshot
import fyi.punkdev.thymian.widget.WidgetRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Draws the README's picture: the real widget, with its default look, on
 * DrawnHomeScreen. The time, place and weather are invented. Every run checks
 * that the home screen shows through; scripts/make-picture.sh also keeps the picture.
 */
@RunWith(AndroidJUnit4::class)
class ReadmePictureTest {
    private val invented: Calendar = GregorianCalendar(2027, Calendar.JULY, 13, 10, 24)

    private val weather =
        WeatherSnapshot(
            CurrentWeather(temperatureCelsius = 21.0, condition = WeatherCondition.CLEAR, isDay = true),
            placeName = "Thymeford",
            locationSource = LocationSourceUsed.FIXED_CHOSEN,
            fetchedAt = Instant.now(),
        )

    /** The drawn phone's own density, language and text size, whatever device this runs on. */
    private fun drawnPhone(): Context {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(context.resources.configuration)
        configuration.densityDpi = (DrawnHomeScreen.DENSITY * DisplayMetrics.DENSITY_DEFAULT).roundToInt()
        configuration.fontScale = 1f
        configuration.setLocale(Locale.UK)
        return context.createConfigurationContext(configuration)
    }

    private fun widget(): View {
        val phone = drawnPhone()
        val bounds = DrawnHomeScreen.widgetBounds
        val size = WidgetSize(bounds.width() / DrawnHomeScreen.DENSITY, bounds.height() / DrawnHomeScreen.DENSITY)
        val settings = WidgetSettings.defaults().with(SettingDeclarations.CLOCK_MODE, ClockMode.TWENTY_FOUR_HOUR)
        val widgetView =
            WidgetRenderer
                .renderForSize(phone, WidgetState(settings, listOf(size), weather), Locale.UK, size)
                .apply(phone, FrameLayout(phone))
        for (clockViewId in listOf(R.id.clock_date, R.id.clock_digits, R.id.clock_suffix)) {
            showInventedTime(widgetView.findViewById(clockViewId))
        }
        widgetView.measure(
            View.MeasureSpec.makeMeasureSpec(bounds.width().roundToInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(bounds.height().roundToInt(), View.MeasureSpec.EXACTLY),
        )
        widgetView.layout(0, 0, widgetView.measuredWidth, widgetView.measuredHeight)
        return widgetView
    }

    /** What the widget's own format says for the invented time, in place of the device's. */
    private fun showInventedTime(clockView: TextClock) {
        val shown = DateFormat.format(clockView.format24Hour, invented)
        val fixed = if (shown.isEmpty()) "" else "'$shown'"
        clockView.format12Hour = fixed
        clockView.format24Hour = fixed
    }

    @Test
    fun `the home screen shows through the widget everywhere but its text and icon`() {
        val homeScreen = DrawnHomeScreen.draw(DateFormat.format("HH:mm", invented).toString())
        val picture = homeScreen.copy(Bitmap.Config.ARGB_8888, true)
        val bounds = DrawnHomeScreen.widgetBounds
        val canvas = Canvas(picture)
        canvas.translate(bounds.left, bounds.top)
        widget().draw(canvas)

        var insideCount = 0
        var coveredCount = 0
        for (y in 0 until picture.height) {
            for (x in 0 until picture.width) {
                val covered = picture.getPixel(x, y) != homeScreen.getPixel(x, y)
                if (bounds.contains(x.toFloat(), y.toFloat())) {
                    insideCount++
                    if (covered) coveredCount++
                } else {
                    assertEquals("drawn outside the widget at $x, $y", false, covered)
                }
            }
        }
        val coveredShare = coveredCount.toDouble() / insideCount
        assertTrue("the widget drew on $coveredShare of its area", coveredShare in 0.05..0.5)

        keepIfAsked(picture)
    }

    private fun keepIfAsked(picture: Bitmap) {
        val fileName = InstrumentationRegistry.getArguments().getString("keepPictureAs") ?: return
        ApplicationProvider.getApplicationContext<Context>().openFileOutput(fileName, Context.MODE_PRIVATE).use { file ->
            assertTrue("the picture was not written", picture.compress(Bitmap.CompressFormat.PNG, 100, file))
        }
    }
}
