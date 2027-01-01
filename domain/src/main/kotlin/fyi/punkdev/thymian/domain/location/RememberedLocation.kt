package fyi.punkdev.thymian.domain.location

import fyi.punkdev.thymian.domain.settings.KeyValueStore

/** Port: the last location the phone gave, for when it withholds one (specification 8.2). */
interface RememberedLocationStore {
    fun load(): Coordinates?

    fun save(coordinates: Coordinates)

    fun forget()
}

/**
 * Keeps one rounded location under `remembered_location.*` with a schema
 * version, replaced each time. Read back defensively (datum 0.10): a missing,
 * oversized or out of range part means nothing is remembered.
 */
class KeyValueRememberedLocationStore(
    private val keyValueStore: KeyValueStore,
) : RememberedLocationStore {
    override fun load(): Coordinates? {
        val stored = keyValueStore.readAll()
        if (stored[SCHEMA_VERSION_KEY] != SCHEMA_VERSION) return null
        val latitude = stored.degreesAt(LATITUDE_KEY) ?: return null
        val longitude = stored.degreesAt(LONGITUDE_KEY) ?: return null
        return Coordinates.orNull(latitude, longitude)
    }

    override fun save(coordinates: Coordinates) {
        keyValueStore.writeAll(
            mapOf(
                SCHEMA_VERSION_KEY to SCHEMA_VERSION,
                LATITUDE_KEY to CoordinateRounding.asText(coordinates.latitudeDegrees),
                LONGITUDE_KEY to CoordinateRounding.asText(coordinates.longitudeDegrees),
            ),
        )
    }

    // The remembered place name says where the phone was as well, so both go together.
    override fun forget() =
        keyValueStore.removeAll(setOf(SCHEMA_VERSION_KEY, LATITUDE_KEY, LONGITUDE_KEY) + RememberingPlaceNameSource.STORED_KEYS)

    private fun Map<String, String>.degreesAt(storedKey: String): Double? =
        this[storedKey]?.takeIf { storedText -> storedText.length <= MAXIMUM_NUMBER_LENGTH }?.toDoubleOrNull()

    private companion object {
        const val SCHEMA_VERSION_KEY = "remembered_location.schema_version"
        const val SCHEMA_VERSION = "1"
        const val LATITUDE_KEY = "remembered_location.latitude"
        const val LONGITUDE_KEY = "remembered_location.longitude"
        const val MAXIMUM_NUMBER_LENGTH = 32
    }
}
