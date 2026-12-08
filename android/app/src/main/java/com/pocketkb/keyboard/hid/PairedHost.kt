package com.pocketkb.keyboard.hid

/**
 * A host device this phone is paired with.
 *
 * @param address the Bluetooth address of the device.
 * @param name the friendly name that the device advertises.
 */
data class PairedHost(val address: String, val name: String)
