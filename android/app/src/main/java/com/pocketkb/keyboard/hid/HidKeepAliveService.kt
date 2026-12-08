package com.pocketkb.keyboard.hid

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.pocketkb.keyboard.MainActivity
import com.pocketkb.keyboard.PocketKbApplication
import com.pocketkb.keyboard.R
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Keeps the Bluetooth HID registration alive while the app is in the
 * background.
 *
 * Android unregisters a HID application as soon as it is no longer in the
 * foreground. That removes the keyboard from the pairing list of the tablet
 * at exactly the moment the user switches to the tablet to pair it. A
 * foreground service raises the priority of the process, so the registration
 * survives.
 */
class HidKeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running.set(true)
        createChannel()
    }

    override fun onDestroy() {
        running.set(false)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()
        // The service may be restarted by the system, so the registration is
        // checked on every start.
        (application as? PocketKbApplication)?.hidController?.ensureRegistered()
        return START_STICKY
    }

    // The type constant only exists from API 29 on; ServiceCompat drops it
    // on older releases, where a foreground service has no type at all.
    @SuppressLint("InlinedApi")
    private fun startForegroundCompat() {
        val notification = buildNotification()
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        } catch (_: SecurityException) {
            // The foreground service rules may refuse the promotion. The
            // keyboard still works while the app is in the foreground.
        } catch (_: IllegalStateException) {
        }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.keep_alive_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.keep_alive_channel_description)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_keyboard)
            .setContentTitle(getString(R.string.keep_alive_notification_title))
            .setContentText(getString(R.string.keep_alive_notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()

    companion object {
        private const val CHANNEL_ID = "pocketkb_hid_keep_alive"
        private const val NOTIFICATION_ID = 0x50

        /** True while the service is alive. */
        val running = AtomicBoolean(false)

        /** Starts the foreground service that holds the registration. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, HidKeepAliveService::class.java),
            )
        }

        /** Stops the foreground service. */
        fun stop(context: Context) {
            context.stopService(Intent(context, HidKeepAliveService::class.java))
        }
    }
}
