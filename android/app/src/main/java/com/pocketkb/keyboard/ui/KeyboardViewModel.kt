package com.pocketkb.keyboard.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pocketkb.keyboard.PocketKbApplication
import com.pocketkb.keyboard.hid.BluetoothHidController
import com.pocketkb.keyboard.hid.ConnectionState
import com.pocketkb.keyboard.hid.HidDiagnostics
import com.pocketkb.keyboard.hid.HidModifier
import com.pocketkb.keyboard.hid.PairedHost
import com.pocketkb.keyboard.layout.KeyAction
import com.pocketkb.keyboard.layout.KeySpec
import com.pocketkb.keyboard.layout.KeyboardLayer
import com.pocketkb.keyboard.layout.KeyboardLayouts
import kotlinx.coroutines.launch

/**
 * Holds the state of the on screen keyboard and forwards every key event to
 * the Bluetooth HID controller.
 */
class KeyboardViewModel(application: Application) : AndroidViewModel(application) {

    // The controller lives in the application scope. It has to outlive the
    // activity, because the registration must survive a rotation and the
    // trip to the tablet that is used to pair the keyboard.
    private val controller: BluetoothHidController =
        (application as PocketKbApplication).hidController

    /** The state of the Bluetooth HID registration. */
    val connectionState = controller.state

    /** The layer that is currently shown. */
    var layer by mutableStateOf(KeyboardLayer.LETTERS)
        private set

    private val pressedKeys = mutableStateMapOf<String, Boolean>()

    /**
     * The latched modifiers, mirrored from the controller.
     *
     * The controller drops a latched modifier on its own once the last key is
     * released, so the mirror keeps the highlight of the key in step with what
     * is really sent to the host.
     */
    private var stickyMask by mutableStateOf(0)

    init {
        viewModelScope.launch {
            controller.stickyModifiers.collect { stickyMask = it }
        }
    }

    /** True while the key with [id] is held down. */
    fun isPressed(id: String): Boolean = pressedKeys[id] == true

    /** True when the sticky modifier identified by [bit] is latched. */
    fun isModifierActive(bit: Int): Boolean = stickyMask and bit != 0

    /** Called when the hosting activity becomes visible. */
    fun onHostStart() {
        controller.setAppForeground(true)
        controller.connect()
    }

    /** Called when the hosting activity is no longer visible. */
    fun onHostStop() {
        // The registration has to survive the app going to the background,
        // otherwise the tablet cannot see the keyboard while it is pairing.
        controller.setAppForeground(false)
    }

    /** Called after the runtime permission dialog has been answered. */
    fun onPermissionResult(granted: Boolean) {
        if (granted) onHostStart()
    }

    /** The hosts this phone is already paired with. */
    fun pairedHosts(): List<PairedHost> = controller.pairedHosts()

    /** Asks the paired host with [address] to open a HID connection. */
    fun connectToHost(address: String): Boolean = controller.connectToHost(address)

    /**
     * The devices that the phone found while scanning for a quick pairing.
     */
    val discoveredHosts = controller.discoveredHosts

    /**
     * The state of the scan for nearby devices.
     */
    val scanState = controller.scanState

    /**
     * Starts a scan for nearby devices, so that the pairing can be started
     * from the phone instead of from the tablet.
     */
    fun startQuickPair() = controller.startQuickPair()

    /**
     * Stops the scan for nearby devices.
     */
    fun stopQuickPair() = controller.stopQuickPair()

    /**
     * Asks the device with [address] to pair with this phone.
     */
    fun bondWithHost(address: String): Boolean = controller.bondWithHost(address)

    /**
     * Called after the runtime scan permission has been answered.
     */
    fun onScanPermissionResult(granted: Boolean) {
        if (granted) controller.startQuickPair()
    }

    /** Unregisters the keyboard and registers it again. */
    fun reRegister() = controller.reRegister()

    /**
     * Starts the keyboard.
     *
     * The foreground service is switched on again, because the keyboard
     * disappears from the pairing list of the tablet as soon as the app
     * leaves the foreground.
     */
    fun startKeyboard() {
        controller.setKeepAliveEnabled(true)
        controller.reRegister()
    }

    /** The name that the HID service broadcasts to the host. */
    fun advertisedName(): String = controller.advertisedName()

    /** Changes the name that the HID service broadcasts to the host. */
    fun setAdvertisedName(name: String): Boolean = controller.setAdvertisedName(name)

    /** The Bluetooth name of this phone, which is the name the tablet shows. */
    fun phoneBluetoothName(): String? = controller.phoneBluetoothName()

    /** Renames the Bluetooth adapter of this phone. */
    fun renamePhoneBluetooth(name: String): Boolean = controller.renamePhoneBluetooth(name)

    /** Restores the Bluetooth name that this phone had before it was renamed. */
    fun restorePhoneBluetoothName(): Boolean = controller.restorePhoneBluetoothName()

    /** True when this app changed the Bluetooth name of the phone. */
    fun isPhoneNameRenamed(): Boolean = controller.isPhoneNameRenamed()

    /** A snapshot of the state of the Bluetooth stack. */
    fun diagnostics(): HidDiagnostics = controller.diagnostics()

    /** True when the foreground service is allowed to run. */
    fun isKeepAliveEnabled(): Boolean = controller.isKeepAliveEnabled()

    /** Turns the foreground service that holds the registration on or off. */
    fun setKeepAliveEnabled(enabled: Boolean) = controller.setKeepAliveEnabled(enabled)

    /** Stops the keyboard and removes the registration. */
    fun stopKeyboard() {
        controller.setKeepAliveEnabled(false)
        controller.unregister()
    }

    /** Handles the press of [key]. */
    fun onKeyDown(key: KeySpec) {
        when (val action = key.action) {
            KeyAction.None -> Unit

            is KeyAction.Layer -> switchLayer(action.target)

            is KeyAction.Modifier -> {
                controller.toggleStickyModifier(action.bit)
            }

            is KeyAction.Press -> {
                pressedKeys[key.id] = true
                val extraModifiers = if (action.shifted) HidModifier.LEFT_SHIFT else 0
                // The key stays in the report while it is held down, so the host
                // repeats it on its own, exactly like a physical keyboard.
                controller.pressUsage(action.usage, extraModifiers)
            }
        }
    }

    /** Handles the release of [key]. */
    fun onKeyUp(key: KeySpec) {
        val action = key.action
        if (action is KeyAction.Press) {
            pressedKeys[key.id] = false
            controller.releaseUsage(action.usage)
        }
    }

    private fun switchLayer(target: KeyboardLayer) {
        pressedKeys.clear()
        controller.releasePressedKeys()
        // A latched shift would turn the plain symbols of the symbol layers
        // into their shifted variants, so it is dropped when switching.
        controller.clearStickyModifier(HidModifier.LEFT_SHIFT)
        layer = target
    }

    /** The layout of the layer that is currently shown. */
    fun currentLayout() = KeyboardLayouts.forLayer(layer)

    override fun onCleared() {
        // The controller belongs to the application, so it stays alive and
        // keeps the keyboard registered.
        super.onCleared()
    }
}
