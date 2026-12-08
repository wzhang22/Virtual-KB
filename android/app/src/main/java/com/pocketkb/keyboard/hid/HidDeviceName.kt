package com.pocketkb.keyboard.hid

/**
 * The rules for the names that the app advertises.
 *
 * The Bluetooth specification limits a device name to 50 characters and the
 * HID service rejects an empty name, so both the keyboard name and the name
 * of the phone are validated with the same rule.
 */
object HidDeviceName {

    /** The longest name that the Bluetooth stack accepts. */
    const val MAX_LENGTH = 50

    /**
     * Trims [name] and checks that it can be used as a device name.
     *
     * @return the cleaned name, or null when the name is empty or too long.
     */
    fun normalize(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) return null
        return trimmed
    }
}
