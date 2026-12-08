package com.pocketkb.keyboard.hid

/**
 * State of the Bluetooth HID registration and of the link to the host device.
 */
sealed interface ConnectionState {

    /** Nothing is registered yet. */
    data object Idle : ConnectionState

    /** `BLUETOOTH_CONNECT` has not been granted yet. */
    data object NeedsPermission : ConnectionState

    /** Bluetooth is switched off on the phone. */
    data object BluetoothOff : ConnectionState

    /** The HID service is registered and waiting for a host to pair. */
    data class Registered(val bondedDeviceName: String?) : ConnectionState

    /** A connection request to [deviceName] is in flight. */
    data class Connecting(val deviceName: String) : ConnectionState

    /** A host device is connected and reports are being delivered. */
    data class Connected(val deviceName: String) : ConnectionState

    /** Something went wrong; [message] is safe to show to the user. */
    data class Error(val message: String) : ConnectionState
}
