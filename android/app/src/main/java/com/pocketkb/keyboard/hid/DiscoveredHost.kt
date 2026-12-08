package com.pocketkb.keyboard.hid

import android.bluetooth.BluetoothDevice

/**
 * A device that the phone found while scanning for nearby hosts.
 *
 * @param address the Bluetooth address of the device.
 * @param name the friendly name that the device advertises. Empty when the
 *   device did not send one.
 * @param rssi the signal strength in dBm, or null when it is unknown.
 * @param bondState one of the `BluetoothDevice.BOND_*` constants.
 * @param deviceClass the Bluetooth device class, for example a tablet.
 * @param bondFailed true when the last pairing attempt with this device
 *   was refused or timed out.
 */
data class DiscoveredHost(
    val address: String,
    val name: String,
    val rssi: Int? = null,
    val bondState: Int = BluetoothDevice.BOND_NONE,
    val deviceClass: Int = 0,
    val bondFailed: Boolean = false,
) {
    /** The name that is shown to the user. */
    val displayName: String get() = name.ifBlank { address }

    /** True when the device is already paired with this phone. */
    val isBonded: Boolean get() = bondState == BluetoothDevice.BOND_BONDED

    /** True while the pairing dialog is open on the device. */
    val isBonding: Boolean get() = bondState == BluetoothDevice.BOND_BONDING
}
