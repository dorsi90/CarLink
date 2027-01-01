package com.carlink.core.connection

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.carlink.core.diagnostics.EventLog
import com.carlink.core.settings.CarLinkPreferences

/**
 * Settings › Connection › "Turn on Wi-Fi automatically": for stereos that start with Wi-Fi off.
 * When a phone connects (or a wireless start needs it) CarLink turns this screen's Wi-Fi on if it is
 * off, and turns it off again when the phone's Bluetooth disconnects. Only where Android lets apps
 * switch Wi-Fi: Android 10 and later refuse it, so the setting is hidden there. The ownership marker
 * is kept apart from the setting so a Wi-Fi the driver already had on is never turned off; it also
 * lists the phones that claimed the Wi-Fi, so one phone disconnecting does not turn it off under
 * another that is still connected.
 *
 * Ownership lives only in this process: a process that was killed cannot know whether the Wi-Fi it
 * sees on is the one it switched on or one the driver switched on later, so it never turns it off.
 */
object WifiPower {
    private const val TAG = "CarLink-WifiPower"
    private const val POLL_MILLIS = 150L
    private const val ENABLE_TIMEOUT_MILLIS = 12_000L

    private var owned = false
    private var owners = mutableSetOf<String>()
    private var anyOwner = false

    /** Android 10 (API 29) deprecates and refuses WifiManager.setWifiEnabled() for apps. */
    @Suppress("DEPRECATION")
    fun possible(sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk < Build.VERSION_CODES.Q

    /**
     * Turns Wi-Fi on where the driver asked for it and it is off. Returns true when Wi-Fi is already
     * on or Android accepted the request (or an earlier request is still enabling it). When CarLink
     * already owns the Wi-Fi, [phoneAddress] joins the phones that keep it on.
     */
    @SuppressLint("MissingPermission") // ACCESS_WIFI_STATE and CHANGE_WIFI_STATE are install-time permissions.
    @Synchronized
    fun turnOnIfWanted(context: Context, why: String, phoneAddress: String? = null): Boolean {
        val app = context.applicationContext
        if (!possible() || !CarLinkPreferences(app).turnWifiOn) return false
        val wifi = app.getSystemService(WifiManager::class.java) ?: return false
        val state = runCatching { wifi.wifiState }.getOrDefault(WifiManager.WIFI_STATE_UNKNOWN)
        when (state) {
            WifiManager.WIFI_STATE_ENABLED -> {
                if (owned) addOwnerLocked(phoneAddress)
                return true
            }
            WifiManager.WIFI_STATE_ENABLING -> {
                if (owned) addOwnerLocked(phoneAddress)
                return true
            }
            WifiManager.WIFI_STATE_DISABLING -> return false
        }
        val result = runCatching { wifi.setWifiEnabled(true) }
        val asked = result.getOrDefault(false)
        if (asked) {
            owned = true
            owners.clear()
            anyOwner = phoneAddress == null
            if (phoneAddress != null) owners += phoneAddress.uppercase()
            EventLog.add(TAG, "Wi-Fi is off at $why; turning it on: asked Android")
        } else {
            val detail = result.exceptionOrNull()?.let { "failed: ${it.javaClass.simpleName}" } ?: "Android refused"
            EventLog.add(TAG, "Wi-Fi is off at $why; turning it on: $detail")
        }
        return asked
    }

    /**
     * Like [turnOnIfWanted], but calls [done] once Wi-Fi is actually enabled (or reports false on
     * failure/timeout). Returns false when it cannot try at all (setting off, Android too new, no
     * Wi-Fi manager).
     */
    @Synchronized
    fun turnOnAndWait(context: Context, why: String, phoneAddress: String? = null,
                      timeoutMillis: Long = ENABLE_TIMEOUT_MILLIS, done: (Boolean) -> Unit): Boolean {
        val app = context.applicationContext
        if (!possible() || !CarLinkPreferences(app).turnWifiOn) return false
        val wifi = app.getSystemService(WifiManager::class.java) ?: return false
        val main = Handler(Looper.getMainLooper())
        if (wifi.isWifiEnabled) {
            if (owned) addOwnerLocked(phoneAddress)
            main.post { done(true) }
            return true
        }
        if (!turnOnIfWanted(app, why, phoneAddress)) return false
        val deadline = SystemClock.uptimeMillis() + timeoutMillis
        var finished = false
        lateinit var poll: Runnable
        fun finish(enabled: Boolean) {
            if (finished) return
            finished = true
            main.removeCallbacks(poll)
            if (!enabled) EventLog.add(TAG, "Wi-Fi did not turn on after $why")
            done(enabled)
        }
        poll = object : Runnable {
            override fun run() {
                val state = runCatching { wifi.wifiState }.getOrDefault(WifiManager.WIFI_STATE_UNKNOWN)
                when {
                    state == WifiManager.WIFI_STATE_ENABLED || wifi.isWifiEnabled -> finish(true)
                    SystemClock.uptimeMillis() >= deadline -> finish(false)
                    else -> main.postDelayed(this, POLL_MILLIS)
                }
            }
        }
        main.postDelayed(poll, POLL_MILLIS)
        return true
    }

    /**
     * Bluetooth disconnected: forget [address] (null: Bluetooth itself went off) as a phone that
     * keeps CarLink's Wi-Fi on. Returns true when CarLink owns the Wi-Fi and no owner phone is left,
     * so [turnOffIfUnclaimed] may switch it off.
     */
    @Synchronized
    fun noteBluetoothDisconnected(context: Context, address: String?): Boolean {
        val app = context.applicationContext
        if (!owned) return false
        if (!possible() || !CarLinkPreferences(app).turnWifiOn) {
            forgetOwnership(app)
            return false
        }
        if (address == null || anyOwner) {
            owners.clear()
            anyOwner = false
        } else {
            val had = owners.any { it.equals(address, ignoreCase = true) }
            if (!had) return owners.isEmpty()
            owners.removeAll { it.equals(address, ignoreCase = true) }
        }
        return owners.isEmpty()
    }

    /**
     * Turns Wi-Fi off after a Bluetooth disconnect, but only if CarLink still owns it and no phone
     * has reconnected (or another owner phone remains) since [noteBluetoothDisconnected]. Returns
     * true when Android accepted it; ownership is kept when Android refuses, so a later event retries.
     */
    @Synchronized
    fun turnOffIfUnclaimed(context: Context, why: String = "Bluetooth disconnected"): Boolean {
        val app = context.applicationContext
        if (!possible() || !CarLinkPreferences(app).turnWifiOn) {
            forgetOwnership(app)
            return false
        }
        if (!owned || anyOwner || owners.isNotEmpty()) return false
        val wifi = app.getSystemService(WifiManager::class.java) ?: return false
        val result = runCatching { wifi.setWifiEnabled(false) }
        val asked = result.getOrDefault(false)
        val detail = if (asked) "asked Android" else result.exceptionOrNull()?.let { "failed: ${it.javaClass.simpleName}" } ?: "Android refused"
        EventLog.add(TAG, "Wi-Fi was turned on automatically; turning it off after $why: $detail")
        if (asked) forgetOwnership(app)
        return asked
    }

    /** The two steps at once, for callers with no session to wait for. */
    fun onBluetoothDisconnected(context: Context, address: String?, why: String = "Bluetooth disconnected"): Boolean {
        val app = context.applicationContext
        return noteBluetoothDisconnected(app, address) && turnOffIfUnclaimed(app, why)
    }

    /** Whether CarLink turned Wi-Fi on in this process and [address] (null: any) may switch it off again. */
    @Synchronized
    fun ownsWifi(context: Context, address: String? = null): Boolean {
        if (!owned) return false
        if (address == null || anyOwner) return true
        return owners.any { it.equals(address, ignoreCase = true) }
    }

    /** Wi-Fi was switched off elsewhere (or turned off by us, or the setting changed): stop owning it. */
    @Synchronized
    fun forgetOwnership(@Suppress("UNUSED_PARAMETER") context: Context) {
        owned = false
        owners.clear()
        anyOwner = false
    }

    private fun addOwnerLocked(address: String?) {
        if (address == null) anyOwner = true else owners += address.uppercase()
    }
}
