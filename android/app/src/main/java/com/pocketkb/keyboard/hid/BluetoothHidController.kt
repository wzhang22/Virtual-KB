package com.pocketkb.keyboard.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.pocketkb.keyboard.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Drives the Bluetooth HID keyboard profile.
 *
 * The controller registers this app as a Bluetooth HID keyboard, tracks the
 * keys that are currently held down and serialises every input report onto a
 * single background coroutine so that the host always receives them in order.
 *
 * All public methods must be called from the main thread.
 */
class BluetoothHidController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val executor = ContextCompat.getMainExecutor(context)
    private val reportChannel = Channel<ByteArray>(Channel.UNLIMITED)

    /**
     * Finds the nearby devices, so that the pairing can be started from this
     * side instead of looking for the phone in the list of the tablet.
     */
    private val hostScanner = HostScanner(context).apply {
        onBonded = { address ->
            scope.launch {
                delay(BOND_SETTLE_MILLIS)
                tryConnectToHost(address)
            }
        }
    }

    @Volatile
    private var hidDevice: BluetoothHidDevice? = null

    @Volatile
    private var hostDevice: BluetoothDevice? = null
    private var registered = false
    private var proxyRequested = false
    private var listeningForBluetoothState = false
    private var connectWatchdog: Job? = null

    private val registrationLock = Any()
    private val keyState = HidKeyState()

    private val _stickyModifiers = MutableStateFlow(0)

    /** The modifier bits that are currently latched. */
    val stickyModifiers: StateFlow<Int> = _stickyModifiers.asStateFlow()

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var keepAliveEnabled = prefs.getBoolean(KEY_KEEP_ALIVE, true)
    private var appForeground = false
    private var registrationWatchdog: Job? = null

    /**
     * True while an unregister is on its way and the keyboard must not be
     * registered again before the stack has confirmed it.
     */
    @Volatile
    private var pendingReRegister = false
    private var reRegisterJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) {
            for (report in reportChannel) {
                deliver(report)
            }
        }
        // The watchdog is the backstop for the case where the system drops
        // the registration while the app is in the background.
        if (keepAliveEnabled) startRegistrationWatchdog()
    }

    /** True when the runtime `BLUETOOTH_CONNECT` permission has been granted. */
    fun hasConnectPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Connects to the local HID profile proxy and registers the keyboard.
     *
     * Safe to call repeatedly; the profile proxy is only requested once.
     */
    fun connect() {
        if (!hasConnectPermission()) {
            _state.value = ConnectionState.NeedsPermission
            return
        }
        val adapter = defaultAdapter()
        if (adapter == null) {
            _state.value = ConnectionState.Error(context.getString(R.string.error_no_bluetooth))
            return
        }
        if (!adapter.isEnabled) {
            _state.value = ConnectionState.BluetoothOff
            return
        }
        listenForBluetoothState()
        ensureKeepAliveService()
        if (hidDevice != null) {
            register()
            return
        }
        // The proxy is requested once; a second request with the same listener
        // makes the system deliver the callback twice.
        if (proxyRequested) return
        val started = adapter.getProfileProxy(
            context,
            serviceListener,
            BluetoothProfile.HID_DEVICE,
        )
        proxyRequested = started
        if (!started) {
            _state.value = ConnectionState.Error(context.getString(R.string.error_profile_proxy))
        }
    }

    /**
     * The hosts this phone is already paired with.
     *
     * The UI uses the list to let the user pick the tablet that should
     * receive the key strokes; only devices that expose a name are listed.
     */
    @SuppressLint("MissingPermission")
    fun pairedHosts(): List<PairedHost> {
        if (!hasConnectPermission()) return emptyList()
        val adapter = defaultAdapter() ?: return emptyList()
        return adapter.bondedDevices
            .mapNotNull { device ->
                val name = device.name ?: return@mapNotNull null
                PairedHost(device.address, name)
            }
            .sortedBy { it.name.lowercase() }
    }

    /**
     * Asks the paired host with [address] to open a HID connection.
     *
     * A host has to be bonded with this phone before it can be reached this
     * way; the pairing itself is always started from the tablet.
     *
     * @return true when the request was handed over to the Bluetooth stack.
     */
    @SuppressLint("MissingPermission")
    fun connectToHost(address: String): Boolean {
        val proxy = hidDevice
        if (proxy == null || !registered) {
            _state.value = ConnectionState.Error(context.getString(R.string.error_not_registered))
            return false
        }
        if (!hasConnectPermission()) {
            _state.value = ConnectionState.NeedsPermission
            return false
        }
        val host = defaultAdapter()?.bondedDevices?.firstOrNull { it.address == address }
        if (host == null) {
            _state.value = ConnectionState.Error(context.getString(R.string.error_host_not_paired))
            return false
        }
        val name = deviceName(host) ?: DEFAULT_HOST_NAME
        return try {
            if (proxy.connect(host)) {
                _state.value = ConnectionState.Connecting(name)
                startConnectWatchdog(name)
                true
            } else {
                _state.value = ConnectionState.Error(context.getString(R.string.error_connect_failed))
                false
            }
        } catch (_: SecurityException) {
            _state.value = ConnectionState.NeedsPermission
            false
        } catch (_: IllegalStateException) {
            _state.value = ConnectionState.Error(context.getString(R.string.error_connect_failed))
            false
        }
    }

    /**
     * The devices that the phone found while scanning.
     */
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = hostScanner.devices

    /**
     * The state of the scan for nearby devices.
     */
    val scanState: StateFlow<HostScanState> = hostScanner.state

    /**
     * Starts a scan for nearby devices.
     *
     * This is the quick way to pair: the user taps the tablet in the list and
     * the tablet only has to confirm the code that its own system dialog
     * shows. The keyboard opens the HID connection right afterwards.
     */
    fun startQuickPair() = hostScanner.start()

    /**
     * Stops the scan for nearby devices.
     */
    fun stopQuickPair() = hostScanner.stop()

    /**
     * Asks the device with [address] to pair with this phone.
     *
     * @return true when the request reached the Bluetooth stack.
     */
    fun bondWithHost(address: String): Boolean = hostScanner.bond(address)

    /**
     * Unregisters the keyboard and registers it again.
     *
     * Android only allows one HID application at a time, so a fresh
     * registration is the way out of a stuck state. The new registration waits
     * for the stack to confirm the old one is gone, because a stale
     * `onAppStatusChanged` would otherwise mark the fresh registration as lost.
     */
    fun reRegister() {
        val device = hidDevice
        if (device == null) {
            connect()
            return
        }
        synchronized(registrationLock) {
            if (pendingReRegister) return
            pendingReRegister = true
            registered = false
            hostDevice = null
            try {
                device.unregisterApp()
            } catch (_: SecurityException) {
            } catch (_: IllegalArgumentException) {
            }
            reRegisterJob?.cancel()
            // The backstop for the case where the stack never confirms the
            // unregister.
            reRegisterJob = scope.launch {
                delay(RE_REGISTER_TIMEOUT_MILLIS)
                completePendingReRegister()
            }
        }
    }

    private fun completePendingReRegister() {
        synchronized(registrationLock) {
            if (!pendingReRegister) return
            pendingReRegister = false
            reRegisterJob = null
        }
        register()
    }

    /**
     * The name that the HID service broadcasts to the host.
     */
    fun advertisedName(): String =
        prefs.getString(KEY_ADVERTISED_NAME, DEVICE_NAME) ?: DEVICE_NAME

    /**
     * Changes the name that the HID service broadcasts.
     *
     * The host shows the Bluetooth name of this phone in its list of
     * available devices, so the keyboard name mostly shows up in the
     * details of the paired device.
     */
    fun setAdvertisedName(name: String): Boolean {
        val trimmed = HidDeviceName.normalize(name) ?: return false
        if (trimmed == advertisedName()) return true
        prefs.edit { putString(KEY_ADVERTISED_NAME, trimmed) }
        reRegister()
        return true
    }

    /**
     * The Bluetooth name of this phone.
     *
     * This is the name that the tablet shows in its list of available
     * devices, which is usually not the name of the HID service.
     */
    @SuppressLint("MissingPermission")
    fun phoneBluetoothName(): String? =
        if (hasConnectPermission()) defaultAdapter()?.name else null

    /**
     * Renames the Bluetooth adapter of this phone so that the tablet shows a
     * friendly name in its device list.
     *
     * @return true when the name was accepted.
     */
    @SuppressLint("MissingPermission")
    fun renamePhoneBluetooth(newName: String): Boolean {
        val adapter = defaultAdapter() ?: return false
        if (!hasConnectPermission()) return false
        val trimmed = HidDeviceName.normalize(newName) ?: return false
        val current = try {
            adapter.name
        } catch (_: SecurityException) {
            null
        }
        if (current != null && current != trimmed) {
            prefs.edit { putString(KEY_ORIGINAL_PHONE_NAME, current) }
        }
        return try {
            adapter.name = trimmed
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Restores the Bluetooth name that this phone had before it was renamed.
     */
    @SuppressLint("MissingPermission")
    fun restorePhoneBluetoothName(): Boolean {
        val adapter = defaultAdapter() ?: return false
        val original = prefs.getString(KEY_ORIGINAL_PHONE_NAME, null) ?: return false
        return try {
            adapter.name = original
            prefs.edit { remove(KEY_ORIGINAL_PHONE_NAME) }
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /** True when this app changed the Bluetooth name of the phone. */
    fun isPhoneNameRenamed(): Boolean = prefs.contains(KEY_ORIGINAL_PHONE_NAME)

    /** A snapshot of the state that the settings screen shows. */
    @SuppressLint("MissingPermission")
    fun diagnostics(): HidDiagnostics {
        val adapter = if (hasConnectPermission()) defaultAdapter() else null
        return HidDiagnostics(
            permissionGranted = hasConnectPermission(),
            adapterPresent = adapter != null,
            adapterEnabled = adapter?.isEnabled == true,
            profileConnected = hidDevice != null,
            registered = registered,
            advertisedName = advertisedName(),
            phoneBluetoothName = adapter?.name,
            pairedHostCount = adapter?.bondedDevices?.size ?: 0,
            keepAliveEnabled = keepAliveEnabled,
            keepAliveRunning = HidKeepAliveService.running.get(),
        )
    }

    /**
     * Tells the controller whether the app is visible.
     *
     * A foreground service may only be started while the app is in the
     * foreground.
     */
    fun setAppForeground(foreground: Boolean) {
        appForeground = foreground
        if (foreground) ensureKeepAliveService()
    }

    /** Turns the foreground service that holds the registration on or off. */
    fun setKeepAliveEnabled(enabled: Boolean) {
        keepAliveEnabled = enabled
        prefs.edit { putBoolean(KEY_KEEP_ALIVE, enabled) }
        if (enabled) {
            startRegistrationWatchdog()
            ensureKeepAliveService()
        } else {
            stopRegistrationWatchdog()
            HidKeepAliveService.stop(context)
        }
    }

    /** True when the foreground service is allowed to run. */
    fun isKeepAliveEnabled(): Boolean = keepAliveEnabled

    /**
     * Registers the keyboard when it is not registered yet.
     *
     * Android drops the registration as soon as the app leaves the
     * foreground, so the registration is checked again by the watchdog.
     */
    fun ensureRegistered() {
        if (!hasConnectPermission()) return
        val adapter = defaultAdapter() ?: return
        if (!adapter.isEnabled) return
        if (hidDevice == null) {
            connect()
            return
        }
        if (!registered) register()
    }

    private fun ensureKeepAliveService() {
        if (!keepAliveEnabled) return
        if (!appForeground) return
        try {
            HidKeepAliveService.start(context)
        } catch (_: IllegalStateException) {
            // The foreground service rules may refuse the start.
        } catch (_: SecurityException) {
        }
    }

    private fun startRegistrationWatchdog() {
        if (registrationWatchdog?.isActive == true) return
        registrationWatchdog = scope.launch {
            while (isActive) {
                delay(WATCHDOG_INTERVAL_MILLIS)
                if (!keepAliveEnabled) continue
                ensureRegistered()
            }
        }
    }

    private fun stopRegistrationWatchdog() {
        registrationWatchdog?.cancel()
        registrationWatchdog = null
    }

    /** Removes the registration so that other apps can use the HID profile. */
    fun unregister() {
        synchronized(registrationLock) {
            releaseAllKeys()
            connectWatchdog?.cancel()
            connectWatchdog = null
            reRegisterJob?.cancel()
            reRegisterJob = null
            pendingReRegister = false
            val device = hidDevice
            registered = false
            hostDevice = null
            if (device != null) {
                try {
                    device.unregisterApp()
                } catch (_: SecurityException) {
                } catch (_: IllegalArgumentException) {
                }
            }
            stopListeningForBluetoothState()
            _state.value = if (defaultAdapter()?.isEnabled == false) {
                ConnectionState.BluetoothOff
            } else {
                ConnectionState.Idle
            }
        }
    }

    /** Presses [usage]; [extraModifiers] holds extra modifier bits while the key is down. */
    fun pressUsage(usage: Int, extraModifiers: Int = 0) {
        if (usage == HidUsage.NONE) return
        send(keyState.press(usage, extraModifiers))
    }

    /** Releases [usage]. */
    fun releaseUsage(usage: Int) {
        if (usage == HidUsage.NONE) return
        keyState.release(usage).forEach(::send)
    }

    /**
     * Latches or unlatches the sticky modifier [bit].
     *
     * @return true when the modifier is latched after the call.
     */
    fun toggleStickyModifier(bit: Int): Boolean {
        val active = keyState.toggleSticky(bit)
        send(keyState.report())
        return active
    }

    /** Removes the sticky modifier [bit] from the latched modifiers. */
    fun clearStickyModifier(bit: Int) {
        keyState.clearSticky(bit)
        send(keyState.report())
    }

    /** True when the sticky modifier [bit] is currently latched. */
    fun isStickyModifierActive(bit: Int): Boolean = keyState.isStickyActive(bit)

    /** Releases every key and every sticky modifier. */
    fun releaseAllKeys() {
        keyState.releaseAll()
        send(keyState.report())
    }

    /** Releases every key that is down but keeps the sticky modifiers active. */
    fun releasePressedKeys() {
        keyState.releasePressed()
        send(keyState.report())
    }

    /** Queues [report] and publishes the latched modifiers for the UI. */
    private fun send(report: ByteArray) {
        _stickyModifiers.value = keyState.stickyMask
        reportChannel.trySend(report)
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun defaultAdapter(): BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    /**
     * Opens the HID connection to a host that just finished pairing.
     *
     * The request is skipped when the keyboard is not registered yet; the host
     * opens the connection on its own as soon as the user types.
     */
    private fun tryConnectToHost(address: String) {
        if (hidDevice == null || !registered) return
        connectToHost(address)
    }

    @SuppressLint("MissingPermission")
    private fun bondedHostName(): String? =
        if (hasConnectPermission()) defaultAdapter()?.bondedDevices?.firstOrNull()?.name else null

    @SuppressLint("MissingPermission")
    private fun deviceName(device: BluetoothDevice?): String? =
        if (hasConnectPermission()) device?.name else null

    private fun listenForBluetoothState() {
        if (listeningForBluetoothState) return
        ContextCompat.registerReceiver(
            context,
            bluetoothStateReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        listeningForBluetoothState = true
    }

    private fun stopListeningForBluetoothState() {
        if (!listeningForBluetoothState) return
        listeningForBluetoothState = false
        try {
            context.unregisterReceiver(bluetoothStateReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    /**
     * Falls back to [ConnectionState.Registered] when the host does not answer
     * the connection request in time.
     */
    private fun startConnectWatchdog(name: String) {
        connectWatchdog?.cancel()
        connectWatchdog = scope.launch {
            delay(CONNECT_TIMEOUT_MILLIS)
            if (_state.value is ConnectionState.Connecting) {
                _state.value = ConnectionState.Registered(name)
            }
        }
    }

    private fun register() {
        synchronized(registrationLock) {
            val device = hidDevice ?: return
            if (registered || pendingReRegister) return
            if (!hasConnectPermission()) {
                _state.value = ConnectionState.NeedsPermission
                return
            }
            val sdp = BluetoothHidDeviceAppSdpSettings(
                advertisedName(),
                DEVICE_DESCRIPTION,
                DEVICE_PROVIDER,
                BluetoothHidDevice.SUBCLASS1_KEYBOARD,
                HidDescriptor.BOOT_KEYBOARD,
            )
            try {
                val success = device.registerApp(sdp, null, null, executor, callback)
                registered = success
                _state.value = if (success) {
                    ConnectionState.Registered(bondedHostName())
                } else {
                    ConnectionState.Error(context.getString(R.string.error_register_failed))
                }
            } catch (e: SecurityException) {
                _state.value = ConnectionState.NeedsPermission
            } catch (e: IllegalArgumentException) {
                _state.value = ConnectionState.Error(
                    context.getString(R.string.error_invalid_sdp, e.message.orEmpty()),
                )
            }
        }
    }

    private fun deliver(report: ByteArray) {
        val device = hostDevice ?: return
        val proxy = hidDevice ?: return
        try {
            proxy.sendReport(device, REPORT_ID, report)
        } catch (_: SecurityException) {
        } catch (_: IllegalStateException) {
        }
    }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context?, intent: Intent?) {
            if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_ON -> connect()
                BluetoothAdapter.STATE_OFF -> _state.value = ConnectionState.BluetoothOff
            }
        }
    }

    private val serviceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (proxy is BluetoothHidDevice) {
                hidDevice = proxy
                register()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            hidDevice = null
            hostDevice = null
            registered = false
            // A later connect() has to ask for the proxy again.
            proxyRequested = false
            _state.value = ConnectionState.Idle
        }
    }

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            // The confirmation of a pending unregister; the fresh registration
            // follows as soon as the stack is ready for it.
            if (!registered && pendingReRegister) {
                reRegisterJob?.cancel()
                reRegisterJob = scope.launch {
                    delay(RE_REGISTER_DELAY_MILLIS)
                    completePendingReRegister()
                }
                return
            }
            this@BluetoothHidController.registered = registered
            // A pending connection request must not be overwritten by the
            // registration status; the host answers on its own.
            if (_state.value is ConnectionState.Connecting) return
            _state.value = if (registered) {
                ConnectionState.Registered(deviceName(pluggedDevice) ?: bondedHostName())
            } else {
                ConnectionState.Idle
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    hostDevice = device
                    _state.value = ConnectionState.Connected(
                        deviceName(device) ?: bondedHostName() ?: DEFAULT_HOST_NAME,
                    )
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    hostDevice = null
                    _state.value = if (registered) {
                        ConnectionState.Registered(bondedHostName())
                    } else {
                        ConnectionState.Idle
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            if (!hasConnectPermission()) return
            hidDevice?.replyReport(
                device,
                type,
                id,
                ByteArray(bufferSize.coerceIn(0, MAX_REPLY_SIZE)),
            )
        }

        @SuppressLint("MissingPermission")
        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            if (!hasConnectPermission()) return
            hidDevice?.replyReport(device, type, id, data ?: ByteArray(0))
        }

        override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) = Unit

        override fun onInterruptData(device: BluetoothDevice?, reportId: Byte, data: ByteArray?) = Unit

        override fun onVirtualCableUnplug(device: BluetoothDevice?) = Unit
    }

    companion object {
        const val DEVICE_NAME = "随身键盘"
        const val DEVICE_NAME_ASCII = "PocketKB"
        const val DEVICE_DESCRIPTION = "随身键盘 无线键盘"
        const val DEVICE_PROVIDER = "PocketKB"
        const val DEFAULT_HOST_NAME = "已连接"

        private const val REPORT_ID = 0
        private const val MAX_REPLY_SIZE = 64
        private const val CONNECT_TIMEOUT_MILLIS = 10_000L
        private const val BOND_SETTLE_MILLIS = 800L
        private const val RE_REGISTER_DELAY_MILLIS = 400L
        private const val RE_REGISTER_TIMEOUT_MILLIS = 2_000L
        private const val WATCHDOG_INTERVAL_MILLIS = 1_500L

        private const val PREFS_NAME = "pocketkb_settings"
        private const val KEY_ADVERTISED_NAME = "advertised_name"
        private const val KEY_ORIGINAL_PHONE_NAME = "original_phone_name"
        private const val KEY_KEEP_ALIVE = "keep_alive"
    }
}
