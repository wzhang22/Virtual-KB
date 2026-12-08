package com.pocketkb.keyboard.hid

/**
 * A snapshot of everything that has to be true for the keyboard to work.
 *
 * The settings screen shows these values so that a failed pairing can be
 * narrowed down without guessing.
 *
 * @param permissionGranted the runtime Bluetooth permission was granted.
 * @param adapterPresent the phone has a Bluetooth adapter.
 * @param adapterEnabled the Bluetooth radio is switched on.
 * @param profileConnected the Bluetooth HID service proxy is available.
 * @param registered the HID keyboard is registered with the Bluetooth stack.
 * @param advertisedName the name that the HID service broadcasts.
 * @param phoneBluetoothName the Bluetooth name of this phone, which is the
 *   name that the tablet shows in its device list.
 * @param pairedHostCount the number of devices this phone is paired with.
 * @param keepAliveEnabled the foreground service is allowed to run.
 * @param keepAliveRunning the foreground service is running right now.
 */
data class HidDiagnostics(
    val permissionGranted: Boolean,
    val adapterPresent: Boolean,
    val adapterEnabled: Boolean,
    val profileConnected: Boolean,
    val registered: Boolean,
    val advertisedName: String,
    val phoneBluetoothName: String?,
    val pairedHostCount: Int,
    val keepAliveEnabled: Boolean,
    val keepAliveRunning: Boolean,
)
