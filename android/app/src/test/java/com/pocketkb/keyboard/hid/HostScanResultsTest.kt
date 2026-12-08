package com.pocketkb.keyboard.hid

import android.bluetooth.BluetoothDevice
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Checks the order in which the discovered devices are shown.
 */
class HostScanResultsTest {

    @Test
    fun bondedDevicesComeFirst() {
        val hosts = listOf(
            DiscoveredHost("AA:BB", "Tablet", rssi = -70),
            DiscoveredHost(
                "CC:DD",
                "Phone",
                rssi = -40,
                bondState = BluetoothDevice.BOND_BONDED,
            ),
        )

        val sorted = HostScanResults.sort(hosts)

        assertEquals(listOf("CC:DD", "AA:BB"), sorted.map { it.address })
    }

    @Test
    fun theStrongerSignalComesFirst() {
        val hosts = listOf(
            DiscoveredHost("AA:BB", "Far", rssi = -80),
            DiscoveredHost("CC:DD", "Near", rssi = -35),
        )

        val sorted = HostScanResults.sort(hosts)

        assertEquals(listOf("CC:DD", "AA:BB"), sorted.map { it.address })
    }

    @Test
    fun anUnknownSignalComesLast() {
        val hosts = listOf(
            DiscoveredHost("AA:BB", "Unknown", rssi = null),
            DiscoveredHost("CC:DD", "Known", rssi = -90),
        )

        val sorted = HostScanResults.sort(hosts)

        assertEquals(listOf("CC:DD", "AA:BB"), sorted.map { it.address })
    }

    @Test
    fun theNameBreaksTheTie() {
        val hosts = listOf(
            DiscoveredHost("AA:BB", "Zulu", rssi = -50),
            DiscoveredHost("CC:DD", "Alpha", rssi = -50),
        )

        val sorted = HostScanResults.sort(hosts)

        assertEquals(listOf("CC:DD", "AA:BB"), sorted.map { it.address })
    }

    @Test
    fun anEmptyListStaysEmpty() {
        assertEquals(emptyList<DiscoveredHost>(), HostScanResults.sort(emptyList()))
    }

    @Test
    fun anUnknownNameFallsBackToTheAddress() {
        assertEquals("AA:BB", DiscoveredHost("AA:BB", "").displayName)
    }

    @Test
    fun aBondingDeviceIsMarkedAsSuch() {
        val host = DiscoveredHost("AA:BB", "Tablet", bondState = BluetoothDevice.BOND_BONDING)

        assertEquals(true, host.isBonding)
        assertEquals(false, host.isBonded)
    }
}
