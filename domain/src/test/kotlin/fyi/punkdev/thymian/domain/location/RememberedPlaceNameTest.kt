package fyi.punkdev.thymian.domain.location

import fyi.punkdev.thymian.domain.settings.InMemoryKeyValueStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** A place whose name was found before keeps it when finding it fails (specification 8.13). */
class RememberedPlaceNameTest {
    private val berlin = Coordinates(52.52, 13.405)
    private val nearbyInBerlin = Coordinates(52.5201, 13.4049)
    private val munich = Coordinates(48.1374, 11.5755)
    private val keyValueStore = InMemoryKeyValueStore()
    private var found: String? = null
    private val placeNames = RememberingPlaceNameSource({ found }, keyValueStore)

    private fun nameAt(
        coordinates: Coordinates,
        nameFound: String?,
    ): String? {
        found = nameFound
        return placeNames.placeNameFor(coordinates)
    }

    @Test
    fun `the last name stands while the phone is in the same place`() {
        assertEquals("Berlin", nameAt(berlin, nameFound = "Berlin"))

        assertEquals("Berlin", nameAt(berlin, nameFound = null))
        assertEquals("Berlin", nameAt(nearbyInBerlin, nameFound = null))
    }

    @Test
    fun `another place is never shown under the last name`() {
        nameAt(berlin, nameFound = "Berlin")

        assertEquals(null, nameAt(munich, nameFound = null))
        assertEquals(null, nameAt(Coordinates(52.55, 13.405), nameFound = null))
        assertEquals("Berlin", nameAt(berlin, nameFound = null))
    }

    @Test
    fun `a new name replaces the last one`() {
        nameAt(berlin, nameFound = "Berlin")
        nameAt(munich, nameFound = "München")

        assertEquals("München", nameAt(munich, nameFound = null))
        assertEquals(null, nameAt(berlin, nameFound = null))
    }

    @Test
    fun `refusing location forgets the name and its place`() {
        nameAt(berlin, nameFound = "Berlin")

        KeyValueRememberedLocationStore(keyValueStore).forget()

        assertEquals(null, nameAt(berlin, nameFound = null))
        assertEquals(emptyMap<String, String>(), keyValueStore.readAll())
    }

    @Test
    fun `a damaged name is not used`() {
        nameAt(berlin, nameFound = "Berlin")
        val nameKey =
            keyValueStore
                .readAll()
                .entries
                .single { (_, storedText) -> storedText == "Berlin" }
                .key

        keyValueStore.writeAll(mapOf(nameKey to "x".repeat(41)))
        assertEquals(null, nameAt(berlin, nameFound = null))

        keyValueStore.writeAll(mapOf(nameKey to " "))
        assertEquals(null, nameAt(berlin, nameFound = null))

        nameAt(berlin, nameFound = "Berlin")
        keyValueStore.writeAll(mapOf("remembered_place.latitude" to "not a number"))
        assertEquals(null, nameAt(berlin, nameFound = null))
    }
}
