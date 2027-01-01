package fyi.punkdev.thymian.domain.sizing

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** In the wide layout the weather shrinks only when what it shows would not fit beside the clock (specification 8.9). */
class WeatherWidthTest {
    private val pixelFourByOne = WidgetSize(276f, 94f)

    private fun temperatureDpAt(
        size: WidgetSize,
        temperatureText: String,
        iconShown: Boolean = true,
        staleShown: Boolean = false,
    ): Int = checkNotNull(SizeLayoutPolicy.weatherFor(size, temperatureText, iconShown, staleShown)).temperatureDp

    @Test
    fun `everyday weather keeps the size of the clock digits`() {
        val clockDigits = SizeLayoutPolicy.layoutFor(pixelFourByOne).clock.digitsDp

        assertEquals(clockDigits, temperatureDpAt(pixelFourByOne, "5°"))
        assertEquals(clockDigits, temperatureDpAt(pixelFourByOne, "21°"))
        assertEquals(clockDigits, temperatureDpAt(pixelFourByOne, "5°", staleShown = true))
    }

    @Test
    fun `a wide temperature with the stale symbol shrinks with its icon and keeps the place name size`() {
        val unchanged = checkNotNull(SizeLayoutPolicy.layoutFor(pixelFourByOne).weather)
        val fitted = checkNotNull(SizeLayoutPolicy.weatherFor(pixelFourByOne, "-12°", iconShown = true, staleShown = true))

        assertTrue(fitted.temperatureDp < unchanged.temperatureDp)
        assertEquals(fitted.temperatureDp, fitted.iconDp)
        assertEquals(unchanged.placeDp, fitted.placeDp)
    }

    @Test
    fun `without the icon there is room again`() {
        val clockDigits = SizeLayoutPolicy.layoutFor(pixelFourByOne).clock.digitsDp

        assertEquals(clockDigits, temperatureDpAt(pixelFourByOne, "-12°", iconShown = false, staleShown = true))
    }

    @Test
    fun `the temperature stays readable at the narrowest wide size`() {
        assertTrue(temperatureDpAt(WidgetSize(240f, 94f), "102°", staleShown = true) >= 24)
    }

    @Test
    fun `other layouts are unchanged`() {
        val tall = WidgetSize(280f, 170f)

        assertEquals(
            SizeLayoutPolicy.layoutFor(tall).weather,
            SizeLayoutPolicy.weatherFor(tall, "-12°", iconShown = true, staleShown = true),
        )
        assertEquals(null, SizeLayoutPolicy.weatherFor(WidgetSize(130f, 94f), "5°", iconShown = true, staleShown = false))
    }
}
