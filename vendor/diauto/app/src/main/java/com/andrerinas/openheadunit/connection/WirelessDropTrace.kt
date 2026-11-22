package com.andrerinas.openheadunit.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.NetworkInfo
import android.net.wifi.SupplicantState
import android.net.wifi.WifiManager
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.andrerinas.openheadunit.utils.DiagnosticJournal
import com.andrerinas.openheadunit.utils.AppLog

/** CarLink: observe only, independently of the engine's connection and recovery receivers. */
@Suppress("DEPRECATION")
internal class WirelessDropTrace(private val context: Context, route: String) {
    private val started = SystemClock.elapsedRealtime()
    private val lastRadioState = mutableMapOf<String, String>() // broadcast delivery is on main
    @Volatile private var lastRx = -1L
    @Volatile private var closed = false
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (closed || !AppLog.capturesDiagnostics) return
            val action = intent.action ?: return
            val detail = when (action) {
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    val network = IntentCompat.getParcelableExtra(intent, WifiP2pManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                    val info = IntentCompat.getParcelableExtra(intent, WifiP2pManager.EXTRA_WIFI_P2P_INFO, WifiP2pInfo::class.java)
                    val group = IntentCompat.getParcelableExtra(intent, WifiP2pManager.EXTRA_WIFI_P2P_GROUP, WifiP2pGroup::class.java)
                    val frequency = if (Build.VERSION.SDK_INT >= 29) group?.frequency?.takeIf { it > 0 } else null
                    "p2p link=${network?.detailedState} formed=${info?.groupFormed} owner=${info?.isGroupOwner} " +
                        "peers=${group?.clientList?.size} groupMhz=$frequency ${station()}"
                }
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION ->
                    "p2p radio=${intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)}"
                WifiManager.WIFI_STATE_CHANGED_ACTION ->
                    "wifi radio=${intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, -1)}"
                WifiManager.NETWORK_STATE_CHANGED_ACTION -> {
                    val network = IntentCompat.getParcelableExtra(intent, WifiManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                    "wifi station link=${network?.detailedState} ${station()}"
                }
                BluetoothAdapter.ACTION_STATE_CHANGED ->
                    "bt radio=${intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)}"
                // The system also sends ACL events for other devices. No device identifiers are saved.
                BluetoothDevice.ACTION_ACL_CONNECTED -> "bt acl-connected (device unspecified)"
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> "bt acl-disconnected (device unspecified)"
                Intent.ACTION_SCREEN_OFF -> "screen off"
                Intent.ACTION_SCREEN_ON -> "screen on"
                else -> return
            }
            if (action == BluetoothDevice.ACTION_ACL_CONNECTED || action == BluetoothDevice.ACTION_ACL_DISCONNECTED ||
                lastRadioState.put(action, detail) != detail) {
                record(if (isInitialStickyBroadcast) "$detail initial=true" else detail)
            }
        }
    }

    init {
        record("stream-start route=$route btRadio=${bluetoothState()} ${station()}")
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        // These are protected system broadcasts. On older radios the private receiver permission
        // can exclude P2P sticky data. Bluetooth can also be sent from a separate privileged UID.
        try {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            registered = true
        } catch (e: RuntimeException) {
            record("radio observer unavailable (${e.javaClass.simpleName})")
        }
    }

    fun received() { lastRx = SystemClock.elapsedRealtime() }

    fun record(detail: String) {
        if (closed || !AppLog.capturesDiagnostics) return
        val now = SystemClock.elapsedRealtime()
        val age = lastRx.takeIf { it >= 0 && it <= now }?.let { "${now - it}ms" } ?: "unknown"
        val message = "LinkTrace bootMs=$now stream=$started lastRx=$age $detail"
        Log.i("CarLink-LinkTrace", message)
        DiagnosticJournal.recordTrace(message)
    }

    fun close() {
        closed = true
        if (registered) runCatching { context.unregisterReceiver(receiver) }
    }

    @SuppressLint("MissingPermission")
    private fun bluetoothState(): Int? =
        runCatching { context.getSystemService(BluetoothManager::class.java)?.adapter?.state }.getOrNull()

    @SuppressLint("MissingPermission")
    private fun station(): String {
        val info = runCatching { context.getSystemService(WifiManager::class.java)?.connectionInfo }.getOrNull()
        val frequency = info?.takeIf { it.supplicantState == SupplicantState.COMPLETED }?.frequency?.takeIf { it > 0 }
        return "stationMhz=$frequency"
    }
}
