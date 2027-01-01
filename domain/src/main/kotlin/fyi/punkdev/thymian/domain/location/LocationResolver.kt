package fyi.punkdev.thymian.domain.location

import fyi.punkdev.thymian.domain.TimeSource
import java.time.Duration

/**
 * The location fallback chain (specification 1.3, CWD25). A recent last known
 * fix is used as it is: the Plan spike got no fresh approximate fix within 30
 * seconds on either device, and a town level fix an hour old is still right for
 * the weather. Each location the phone gives is remembered, because in the
 * background it gives none without Allow all the time (specification 8.2).
 */
class LocationResolver(
    private val deviceLocationSource: DeviceLocationSource,
    private val rememberedLocationStore: RememberedLocationStore,
    private val timeSource: TimeSource,
) {
    fun resolve(preference: LocationPreference): LocationResolution {
        val fixedPlace = preference.fixedPlace
        if (preference.mode == LocationMode.FIXED && fixedPlace != null) {
            return LocationResolution.Resolved(fixedPlace.coordinates, LocationSourceUsed.FIXED_CHOSEN)
        }
        if (deviceLocationSource.permission() == LocationPermission.DENIED) {
            // Refusing location withdraws the copy as well.
            rememberedLocationStore.forget()
            return fixedPlace?.let { place -> LocationResolution.Resolved(place.coordinates, LocationSourceUsed.FIXED_FALLBACK) }
                ?: LocationResolution.Unavailable(LocationUnavailableReason.PERMISSION_DENIED)
        }
        val lastKnown = deviceLocationSource.lastKnownFix()
        if (lastKnown != null && Duration.between(lastKnown.capturedAt, timeSource.now()) <= RECENT_FIX_MAXIMUM_AGE) {
            return fromPhone(lastKnown, LocationSourceUsed.DEVICE_RECENT)
        }
        deviceLocationSource.requestCurrentFix()?.let { currentFix ->
            return fromPhone(currentFix, LocationSourceUsed.DEVICE_CURRENT)
        }
        if (lastKnown != null) return fromPhone(lastKnown, LocationSourceUsed.DEVICE_LAST_KNOWN)
        rememberedLocationStore.load()?.let { remembered ->
            return LocationResolution.Resolved(remembered, LocationSourceUsed.DEVICE_REMEMBERED)
        }
        return fixedPlace?.let { place -> LocationResolution.Resolved(place.coordinates, LocationSourceUsed.FIXED_FALLBACK) }
            ?: LocationResolution.Unavailable(LocationUnavailableReason.NO_FIX)
    }

    private fun fromPhone(
        fix: LocatedFix,
        source: LocationSourceUsed,
    ): LocationResolution {
        rememberedLocationStore.save(fix.coordinates)
        return LocationResolution.Resolved(fix.coordinates, source)
    }

    companion object {
        val RECENT_FIX_MAXIMUM_AGE: Duration = Duration.ofMinutes(60)
    }
}
