package com.pocketkb.keyboard

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.pocketkb.keyboard.ui.KeyboardScreen
import com.pocketkb.keyboard.ui.KeyboardViewModel
import com.pocketkb.keyboard.ui.theme.PocketKbTheme

/**
 * The single activity of the app.
 *
 * It keeps the screen on while the keyboard is visible and drives the runtime
 * Bluetooth permission and the Bluetooth enable request.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: KeyboardViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            grants[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            // Before Android 12 the connect permission is granted at install
            // time and is not part of the request.
            true
        }
        viewModel.onPermissionResult(granted)
    }

    private val scanPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> viewModel.onScanPermissionResult(granted) }

    private val bluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.onHostStart() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The Bluetooth HID registration only survives while the app is in the
        // foreground, so the screen must not go to sleep.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            PocketKbTheme {
                KeyboardScreen(
                    viewModel = viewModel,
                    onRequestPermission = {
                        permissionLauncher.launch(requiredPermissions())
                    },
                    onEnableBluetooth = {
                        bluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    },
                    onOpenAppSettings = { openAppSettings() },
                    onOpenBluetoothSettings = { openBluetoothSettings() },
                    onRequestScanPermission = { requestScanPermission() },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The controller has to know that the app is visible, otherwise the
        // foreground service that holds the registration cannot start.
        viewModel.onHostStart()
        ensureBluetoothPermission()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onHostStop()
    }

    /** Opens the system page of this app so that permissions can be reviewed. */
    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ),
        )
    }

    /** Opens the Bluetooth page of the system settings. */
    private fun openBluetoothSettings() {
        startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    private fun ensureBluetoothPermission() {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    /**
     * Starts the scan for nearby devices.
     *
     * Before Android 12 a scan is only possible with the location permission,
     * so it is asked for at the moment the user starts the quick pairing.
     */
    private fun requestScanPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            viewModel.startQuickPair()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startQuickPair()
        } else {
            scanPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    /**
     * The permissions that the app needs.
     *
     * The notification permission is only used to show the foreground service
     * that keeps the keyboard registered; the app works without it. The scan
     * permission is only needed for the quick pairing.
     */
    private fun requiredPermissions(): Array<String> {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions += Manifest.permission.BLUETOOTH_CONNECT
            permissions += Manifest.permission.BLUETOOTH_SCAN
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        return permissions.toTypedArray()
    }
}
