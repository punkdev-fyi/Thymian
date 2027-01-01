package fyi.punkdev.thymian.domain.location

import java.math.BigDecimal
import java.math.RoundingMode

/** How precisely a location is sent to Open-Meteo or kept on the phone. */
object CoordinateRounding {
    // Two decimal places is about a kilometre: enough for the weather, and no more precise than needed.
    private const val DECIMAL_PLACES = 2

    fun asText(degrees: Double): String = BigDecimal(degrees.toString()).setScale(DECIMAL_PLACES, RoundingMode.HALF_UP).toPlainString()
}
