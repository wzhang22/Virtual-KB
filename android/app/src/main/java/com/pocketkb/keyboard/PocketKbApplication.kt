package com.pocketkb.keyboard

import android.app.Application
import com.pocketkb.keyboard.hid.BluetoothHidController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Owns the Bluetooth HID controller.
 *
 * The controller has to outlive the activity. Android unregisters a HID
 * application as soon as the process leaves the foreground, so the
 * registration is kept alive by a foreground service and the controller
 * itself lives in an application wide scope.
 */
class PocketKbApplication : Application() {

    /** The scope that keeps the HID registration alive for the whole process. */
    val applicationScope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The single HID controller of this app. */
    val hidController: BluetoothHidController by lazy {
        BluetoothHidController(this, applicationScope)
    }

    override fun onCreate() {
        super.onCreate()
        // Touch the controller early so that the profile proxy is requested
        // as soon as the process starts.
        hidController
    }
}
