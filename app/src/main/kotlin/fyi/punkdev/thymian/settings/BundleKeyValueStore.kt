package fyi.punkdev.thymian.settings

import android.os.Bundle
import fyi.punkdev.thymian.domain.settings.KeyValueStore

/** Adapter: the domain's key value port over a Bundle, so unsaved choices use the same encoding and checks as saved ones. */
class BundleKeyValueStore(
    private val bundle: Bundle,
) : KeyValueStore {
    override fun readAll(): Map<String, String> =
        bundle.keySet().mapNotNull { storedKey -> bundle.getString(storedKey)?.let { storedText -> storedKey to storedText } }.toMap()

    override fun writeAll(entriesToWrite: Map<String, String>) =
        entriesToWrite.forEach { (entryKey, entryValue) -> bundle.putString(entryKey, entryValue) }

    override fun removeAll(keysToRemove: Set<String>) = keysToRemove.forEach { keyToRemove -> bundle.remove(keyToRemove) }
}
