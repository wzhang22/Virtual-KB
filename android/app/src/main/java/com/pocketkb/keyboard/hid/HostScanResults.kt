package com.pocketkb.keyboard.hid

/**
 * The rules that decide how the discovered devices are presented.
 *
 * The logic lives outside of the scanner so that it can be checked without a
 * Bluetooth stack.
 */
object HostScanResults {

    /**
     * Sorts the discovered devices so that the most likely host comes first.
     *
     * Devices that are already paired come first, then the ones with the
     * strongest signal. The name is the last tie breaker, so that the order
     * stays stable when two devices are equally close.
     */
    fun sort(devices: Collection<DiscoveredHost>): List<DiscoveredHost> =
        devices.sortedWith(
            compareByDescending<DiscoveredHost> { it.isBonded }
                .thenByDescending { it.rssi ?: Int.MIN_VALUE }
                .thenBy { it.displayName.lowercase() },
        )
}
