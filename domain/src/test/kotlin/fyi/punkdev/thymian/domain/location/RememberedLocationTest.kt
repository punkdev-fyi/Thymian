package fyi.punkdev.thymian.domain.location

import fyi.punkdev.thymian.domain.settings.InMemoryKeyValueStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

/**
 * The last location used is kept as a fallback (specification 1.3 and 8.2). On
 * 1 January 2027 a background refresh without Allow all the time was given no
 * location, although the phone had one, and Thymian had no copy of its own.
 */
class RememberedLocationTest {
    private val now = Instant.parse("2027-01-01T12:00:00Z")
    private val london = Coordinates(51.5074, -0.1278)
    private val roundedLondon = Coordinates(51.51, -0.13)
    private val berlin = Coordinates(52.52, 13.405)
    private val fixedBerlin = FixedPlace("Berlin", berlin)
    private val keyValueStore = InMemoryKeyValueStore()
    private val rememberedLocationStore = KeyValueRememberedLocationStore(keyValueStore)
    private val withheldLocation = FakeDeviceLocationSource(lastKnown = null, current = null)

    private fun fixAged(minutes: Long) = LocatedFix(london, now.minus(Duration.ofMinutes(minutes)))

    private fun resolve(
        device: FakeDeviceLocationSource,
        preference: LocationPreference = LocationPreference(LocationMode.AUTOMATIC),
    ): LocationResolution = LocationResolver(device, rememberedLocationStore) { now }.resolve(preference)

    @Test
    fun `a location the phone gave is used again when the phone withholds it`() {
        resolve(FakeDeviceLocationSource(lastKnown = fixAged(5)))

        assertEquals(LocationResolution.Resolved(roundedLondon, LocationSourceUsed.DEVICE_REMEMBERED), resolve(withheldLocation))
    }

    @Test
    fun `fresh and older locations from the phone are remembered too`() {
        resolve(FakeDeviceLocationSource(current = fixAged(0)))
        assertEquals(roundedLondon, rememberedLocationStore.load())

        rememberedLocationStore.forget()
        resolve(FakeDeviceLocationSource(lastKnown = fixAged(600)))
        assertEquals(roundedLondon, rememberedLocationStore.load())
    }

    @Test
    fun `the remembered location comes before the fixed place`() {
        rememberedLocationStore.save(london)

        assertEquals(
            LocationResolution.Resolved(roundedLondon, LocationSourceUsed.DEVICE_REMEMBERED),
            resolve(withheldLocation, LocationPreference(LocationMode.AUTOMATIC, fixedBerlin)),
        )
    }

    @Test
    fun `any location from the phone comes before the remembered one`() {
        rememberedLocationStore.save(berlin)

        assertEquals(
            LocationResolution.Resolved(london, LocationSourceUsed.DEVICE_LAST_KNOWN),
            resolve(FakeDeviceLocationSource(lastKnown = fixAged(600))),
        )
    }

    @Test
    fun `refusing location altogether forgets the remembered one`() {
        rememberedLocationStore.save(london)

        assertEquals(
            LocationResolution.Unavailable(LocationUnavailableReason.PERMISSION_DENIED),
            resolve(FakeDeviceLocationSource(permission = LocationPermission.DENIED)),
        )
        assertEquals(null, rememberedLocationStore.load())
    }

    @Test
    fun `a chosen fixed place is not remembered as the location of the phone`() {
        resolve(FakeDeviceLocationSource(), LocationPreference(LocationMode.FIXED, fixedBerlin))

        assertEquals(null, rememberedLocationStore.load())
    }

    @Test
    fun `a damaged remembered location is not used`() {
        rememberedLocationStore.save(london)
        keyValueStore.writeAll(mapOf("remembered_location.latitude" to "123.0"))
        assertEquals(null, rememberedLocationStore.load())

        rememberedLocationStore.save(london)
        keyValueStore.writeAll(mapOf("remembered_location.longitude" to "1".repeat(33)))
        assertEquals(null, rememberedLocationStore.load())

        rememberedLocationStore.save(london)
        keyValueStore.writeAll(mapOf("remembered_location.schema_version" to "7"))
        assertEquals(null, rememberedLocationStore.load())
    }
}
