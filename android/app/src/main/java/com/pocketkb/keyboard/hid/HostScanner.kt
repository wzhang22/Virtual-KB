package com.pocketkb.keyboard.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.pocketkb.keyboard.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The state of a scan for nearby hosts.
 */
sealed interface HostScanState {

    /** No scan is running. */
    data object Idle : HostScanState

    /** The phone is looking for nearby devices. */
    data object Scanning : HostScanState

    /** The scan finished on its own. */
    data object Complete : HostScanState

    /** The scan could not be started; [messageRes] explains why. */
    data class Failed(val messageRes: Int) : HostScanState
}

/**
 * Finds the devices around the phone, so that the pairing can be started from
 * this side.
 *
 * Classic Bluetooth pairing is normally started by the host, because only the
 * host knows which profile it wants. The scanner makes the phone able to
 * propose a pairing instead: the user taps the tablet in the list, and the
 * tablet only has to confirm the code that its own system dialog shows.
 */
class HostScanner(private val context: Context) {

    private val _devices = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val devices: StateFlow<List<DiscoveredHost>> = _devices.asStateFlow()

    private val _state = MutableStateFlow<HostScanState>(HostScanState.Idle)
    val state: StateFlow<HostScanState> = _state.asStateFlow()

    /** Called with the address of a device that finished pairing. */
    var onBonded: ((String) -> Unit)? = null

    /** Called with the address of a device whose pairing failed. */
    var onBondFailed: ((String) -> Unit)? = null

    private val known = LinkedHashMap<String, DiscoveredHost>()
    private val deviceCache = HashMap<String, BluetoothDevice>()
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> handleFoundDevice(intent)
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> handleBondStateChanged(intent)
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    if (_state.value == HostScanState.Scanning) {
                        _state.value = HostScanState.Complete
                    }
                }
            }
        }
    }

    /**
     * Starts a scan for nearby devices.
     *
     * The previous results are dropped, because the tablet may have moved.
     */
    fun start() {
        val adapter = adapter()
        if (adapter == null) {
            _state.value = HostScanState.Failed(R.string.quick_pair_error_no_adapter)
            return
        }
        if (!hasScanPermission()) {
            _state.value = HostScanState.Failed(R.string.quick_pair_error_scan_permission)
            return
        }
        if (!adapter.isEnabled) {
            _state.value = HostScanState.Failed(R.string.quick_pair_error_bluetooth_off)
            return
        }
        if (!isLocationUsable()) {
            _state.value = HostScanState.Failed(R.string.quick_pair_error_location_off)
            return
        }
        known.clear()
        deviceCache.clear()
        _devices.value = emptyList()
        registerReceiver()
        cancelDiscovery(adapter)
        val started = try {
            adapter.startDiscovery()
        } catch (_: SecurityException) {
            false
        }
        _state.value = if (started) {
            HostScanState.Scanning
        } else {
            HostScanState.Failed(R.string.quick_pair_error_discovery)
        }
        if (!started) unregisterReceiver()
    }

    /** Stops the scan and releases the receiver. */
    fun stop() {
        cancelDiscovery(adapter())
        unregisterReceiver()
        if (_state.value == HostScanState.Scanning) {
            _state.value = HostScanState.Idle
        }
    }

    /**
     * Asks the device with [address] to pair with this phone.
     *
     * @return true when the request reached the Bluetooth stack.
     */
    @SuppressLint("MissingPermission")
    fun bond(address: String): Boolean {
        if (!hasConnectPermission()) return false
        val device = deviceCache[address] ?: return false
        return try {
            device.createBond()
        } catch (_: SecurityException) {
            false
        }
    }

    /** True when the phone is allowed to scan for devices. */
    fun hasScanPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN,
            ) == PackageManager.PERMISSION_GRANTED
        }
        // Before Android 12 a scan is only possible with the location
        // permission.
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    /** True when the phone is allowed to talk to paired devices. */
    private fun hasConnectPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Before Android 12 the scan is refused when the location is switched off.
     *
     * From Android 12 on the scan is bound to the `BLUETOOTH_SCAN` permission
     * and no longer needs the location at all.
     */
    private fun isLocationUsable(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(LocationManager::class.java) ?: return true
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    private fun handleFoundDevice(intent: Intent) {
        val device = IntentCompat.getParcelableExtra(
            intent,
            BluetoothDevice.EXTRA_DEVICE,
            BluetoothDevice::class.java,
        ) ?: return
        val name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME)
            ?: device.name
            ?: ""
        val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
            .takeIf { it != Short.MIN_VALUE }
            ?.toInt()
        val deviceClass = intent.getIntExtra(BluetoothDevice.EXTRA_CLASS, 0)
        deviceCache[device.address] = device
        val host = DiscoveredHost(
            address = device.address,
            name = name,
            rssi = rssi,
            bondState = device.bondState,
            deviceClass = deviceClass,
        )
        known[device.address] = host
        _devices.value = HostScanResults.sort(known.values)
    }

    @SuppressLint("MissingPermission")
    private fun handleBondStateChanged(intent: Intent) {
        val device = IntentCompat.getParcelableExtra(
            intent,
            BluetoothDevice.EXTRA_DEVICE,
            BluetoothDevice::class.java,
        ) ?: return
        val bondState = intent.getIntExtra(
            BluetoothDevice.EXTRA_BOND_STATE,
            BluetoothDevice.BOND_NONE,
        )
        val previous = intent.getIntExtra(
            BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE,
            BluetoothDevice.BOND_NONE,
        )
        val existing = known[device.address]
        val failed = bondState == BluetoothDevice.BOND_NONE &&
            previous == BluetoothDevice.BOND_BONDING
        val updated = (existing ?: DiscoveredHost(address = device.address, name = device.name ?: ""))
            .copy(bondState = bondState, bondFailed = failed)
        known[device.address] = updated
        _devices.value = HostScanResults.sort(known.values)
        when (bondState) {
            BluetoothDevice.BOND_BONDED -> onBonded?.invoke(device.address)
            BluetoothDevice.BOND_NONE -> if (previous == BluetoothDevice.BOND_BONDING) {
                onBondFailed?.invoke(device.address)
            }
        }
    }

    private fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            // The action is the same as the hidden
            // `BluetoothAdapter.ACTION_FOUND_DEVICE`, but the public constant
            // lives on `BluetoothDevice`.
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        // These broadcasts come from the Bluetooth stack, which runs in its own
        // process, so the receiver has to be exported.
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        receiverRegistered = true
    }

    private fun unregisterReceiver() {
        if (!receiverRegistered) return
        receiverRegistered = false
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun cancelDiscovery(adapter: BluetoothAdapter?) {
        if (adapter == null) return
        try {
            adapter.cancelDiscovery()
        } catch (_: SecurityException) {
        }
    }

    private fun adapter(): BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
}
