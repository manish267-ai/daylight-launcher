package com.daylight.hub.data

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat

// Monitors real hardware/OS state changes in real time so every Home toggle icon
// stays 100% in sync even when changed from Quick Settings, hardware keys, or other apps.
class SystemStatusMonitor(
    private val context: Context,
    private val onStatusChanged: (DeviceStatusSnapshot) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isStarted = false
    private var torchCameraId: String? = null

    private val refreshRunnable = Runnable {
        val snapshot = DeviceHelper.readDeviceStatus(appContext)
        onStatusChanged(snapshot)
    }

    private fun scheduleRefresh(delayMs: Long = 0L) {
        mainHandler.removeCallbacks(refreshRunnable)
        if (delayMs > 0L) {
            mainHandler.postDelayed(refreshRunnable, delayMs)
        } else {
            mainHandler.post(refreshRunnable)
        }
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // Short delay for Bluetooth/Airplane/Ringer transitions so OEM services finish updating
            val delay = when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED,
                Intent.ACTION_AIRPLANE_MODE_CHANGED,
                AudioManager.RINGER_MODE_CHANGED_ACTION -> 80L
                else -> 0L
            }
            scheduleRefresh(delay)
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (torchCameraId == null || cameraId == torchCameraId) {
                DeviceHelper.setTorchStateFromCallback(enabled)
                scheduleRefresh()
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (torchCameraId == null || cameraId == torchCameraId) {
                DeviceHelper.setTorchStateFromCallback(false)
                scheduleRefresh()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = scheduleRefresh()
        override fun onLost(network: Network) = scheduleRefresh(120L)
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) =
            scheduleRefresh()
    }

    private val settingsObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) = scheduleRefresh()
        override fun onChange(selfChange: Boolean, uri: Uri?) = scheduleRefresh()
    }

    fun start() {
        if (isStarted) {
            scheduleRefresh()
            return
        }
        isStarted = true

        // 1. Hardware torch state (fires immediately with real current state!)
        runCatching {
            val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            if (cm != null) {
                torchCameraId = DeviceHelper.findTorchCameraId(cm)
                cm.registerTorchCallback(torchCallback, mainHandler)
            }
        }

        // 2. System broadcasts (battery, Wi-Fi, Bluetooth, airplane, ringer, volume, DND filter)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                statusReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }

        // 3. Real-time Wi-Fi & Cellular network callbacks
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val req = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .build()
            cm?.registerNetworkCallback(req, networkCallback)
        }

        // 4. Settings ContentObservers (airplane mode, mobile data, brightness mode)
        val cr = appContext.contentResolver
        runCatching {
            cr.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON),
                false,
                settingsObserver
            )
        }
        runCatching {
            cr.registerContentObserver(
                Settings.Global.getUriFor("mobile_data"),
                false,
                settingsObserver
            )
        }
        runCatching {
            cr.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
                false,
                settingsObserver
            )
        }

        scheduleRefresh()
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        mainHandler.removeCallbacks(refreshRunnable)

        runCatching {
            val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cm?.unregisterTorchCallback(torchCallback)
        }
        runCatching {
            appContext.unregisterReceiver(statusReceiver)
        }
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.unregisterNetworkCallback(networkCallback)
        }
        runCatching {
            appContext.contentResolver.unregisterContentObserver(settingsObserver)
        }
    }
}
