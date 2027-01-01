package fyi.punkdev.thymian.domain.location

import fyi.punkdev.thymian.domain.settings.KeyValueStore

/** Port: names the place at some coordinates (specification 2.1); the platform Geocoder in the app (CWD6). */
fun interface PlaceNameSource {
    /** Null when no name is available; blocking, called from background work. */
    fun placeNameFor(coordinates: Coordinates): String?
}

/**
 * Picks the place name from a geocoded address: locality, then sub
 * administrative area, then administrative area, since the locality can be
 * missing (London had none in the Plan spike, section 7.2).
 */
object PlaceNameChoice {
    /** Long enough for any real town; the widget's small text could not show more. */
    const val MAXIMUM_LENGTH = 40

    fun choose(
        locality: String?,
        subAdminArea: String?,
        adminArea: String?,
    ): String? =
        listOf(locality, subAdminArea, adminArea)
            .firstOrNull { candidate -> !candidate.isNullOrBlank() }
            ?.trim()
            ?.take(MAXIMUM_LENGTH)
}

/**
 * Keeps the last name found and its rounded location, so a failed lookup does
 * not blank the name while the phone is still there (specification 8.13). Kept
 * beside the remembered location, and forgotten with it.
 */
class RememberingPlaceNameSource(
    private val placeNameSource: PlaceNameSource,
    private val keyValueStore: KeyValueStore,
) : PlaceNameSource {
    override fun placeNameFor(coordinates: Coordinates): String? {
        val latitude = CoordinateRounding.asText(coordinates.latitudeDegrees)
        val longitude = CoordinateRounding.asText(coordinates.longitudeDegrees)
        val foundName = placeNameSource.placeNameFor(coordinates)
        if (foundName != null) {
            keyValueStore.writeAll(mapOf(NAME_KEY to foundName, LATITUDE_KEY to latitude, LONGITUDE_KEY to longitude))
            return foundName
        }
        val stored = keyValueStore.readAll()
        if (!isSamePlace(stored[LATITUDE_KEY], latitude) || !isSamePlace(stored[LONGITUDE_KEY], longitude)) return null
        return stored[NAME_KEY]?.takeIf { storedName -> storedName.isNotBlank() && storedName.length <= PlaceNameChoice.MAXIMUM_LENGTH }
    }

    // One rounding step apart still counts, because a phone that has not moved can fall either side of a boundary.
    private fun isSamePlace(
        storedDegrees: String?,
        degreesNow: String,
    ): Boolean {
        val stored =
            storedDegrees?.takeIf { storedText -> storedText.length <= MAXIMUM_NUMBER_LENGTH }?.toBigDecimalOrNull() ?: return false
        return (stored - degreesNow.toBigDecimal()).abs() <= ONE_ROUNDING_STEP
    }

    companion object {
        private const val NAME_KEY = "remembered_place.name"
        private const val LATITUDE_KEY = "remembered_place.latitude"
        private const val LONGITUDE_KEY = "remembered_place.longitude"
        private const val MAXIMUM_NUMBER_LENGTH = 32
        private val ONE_ROUNDING_STEP = "0.01".toBigDecimal()
        val STORED_KEYS = setOf(NAME_KEY, LATITUDE_KEY, LONGITUDE_KEY)
    }
}
