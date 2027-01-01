package com.carlink.core.connection

import android.app.Application
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Looper
import com.carlink.core.settings.CarLinkPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** "Turn on Wi-Fi automatically": only when asked, only where Android allows it, and only our own Wi-Fi off again. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [27], application = Application::class)
class WifiPowerTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val wifi get() = app.getSystemService(Context.WIFI_SERVICE) as WifiManager

    @Before fun clearOwnership() = WifiPower.forgetOwnership(app)

    @Suppress("DEPRECATION")
    private fun wifiEnabled(): Boolean = wifi.wifiState == WifiManager.WIFI_STATE_ENABLED || wifi.isWifiEnabled

    private fun after(wanted: Boolean): Boolean {
        wifi.isWifiEnabled = false
        CarLinkPreferences(app).turnWifiOn = wanted
        WifiPower.turnOnIfWanted(app, "a test", "AA:BB")
        return wifiEnabled()
    }

    @Test fun offByDefault() = assertFalse(CarLinkPreferences(app).turnWifiOn)

    @Test fun turnsWifiOnOnlyWhenAsked() {
        assertFalse(after(false))
        assertTrue(after(true))
        assertTrue(WifiPower.ownsWifi(app, "AA:BB"))
    }

    @Test fun wifiThatWasAlreadyOnIsNotOursToTurnOff() {
        CarLinkPreferences(app).turnWifiOn = true
        wifi.isWifiEnabled = true
        assertTrue(WifiPower.turnOnIfWanted(app, "a test", "AA:BB"))
        assertFalse(WifiPower.ownsWifi(app))
        assertFalse(WifiPower.onBluetoothDisconnected(app, "AA:BB"))
        assertTrue(wifiEnabled())
    }

    @Test fun turnsOurWifiOffOnlyForThePhoneItWasTurnedOnFor() {
        assertTrue(after(true))
        assertFalse(WifiPower.onBluetoothDisconnected(app, "CC:DD"))
        assertTrue(wifiEnabled())
        assertTrue(WifiPower.ownsWifi(app, "AA:BB"))
        assertTrue(WifiPower.onBluetoothDisconnected(app, "aa:bb"))
        assertFalse(wifiEnabled())
        assertFalse(WifiPower.ownsWifi(app))
    }

    @Test fun aSecondConnectedPhoneKeepsOurWifiOn() {
        assertTrue(after(true))
        assertTrue(WifiPower.turnOnIfWanted(app, "second phone", "CC:DD"))
        assertFalse("the first phone leaving leaves it on for the second", WifiPower.onBluetoothDisconnected(app, "AA:BB"))
        assertTrue(wifiEnabled())
        assertTrue(WifiPower.ownsWifi(app, "CC:DD"))
        assertTrue("the last phone leaving turns it off", WifiPower.onBluetoothDisconnected(app, "CC:DD"))
        assertFalse(wifiEnabled())
        assertFalse(WifiPower.ownsWifi(app))
    }

    @Test fun aReconnectCancelsThePendingTurnOff() {
        assertTrue(after(true))
        assertTrue("the owner disconnected", WifiPower.noteBluetoothDisconnected(app, "AA:BB"))
        // While a session kept the turn-off waiting, the phone reconnected:
        assertTrue(WifiPower.turnOnIfWanted(app, "reconnected", "AA:BB"))
        assertFalse(WifiPower.turnOffIfUnclaimed(app))
        assertTrue(wifiEnabled())
        assertTrue(WifiPower.ownsWifi(app, "AA:BB"))
    }

    @Test fun aNullAddressAcceptsAnyDisconnect() {
        assertTrue(after(true))
        assertTrue(WifiPower.onBluetoothDisconnected(app, null))
        assertFalse(wifiEnabled())
    }

    @Test fun nothingHappensWithTheSettingOff() {
        assertTrue(after(true))
        assertTrue(WifiPower.ownsWifi(app))
        CarLinkPreferences(app).turnWifiOn = false
        assertFalse(WifiPower.onBluetoothDisconnected(app, "AA:BB"))
        assertTrue(wifiEnabled())
        assertFalse(WifiPower.ownsWifi(app))
    }

    @Test fun forgetOwnershipLeavesWifiOn() {
        assertTrue(after(true))
        WifiPower.forgetOwnership(app)
        assertFalse(WifiPower.ownsWifi(app))
        assertTrue(wifiEnabled())
        assertFalse(WifiPower.onBluetoothDisconnected(app, "AA:BB"))
        assertTrue(wifiEnabled())
    }

    @Test fun anUnclaimedWifiIsRetriedByALaterDisconnect() {
        assertTrue(after(true))
        assertTrue("the owner disconnected", WifiPower.noteBluetoothDisconnected(app, "AA:BB"))
        // Android refused the turn-off, so ownership stays with no owner left; any later disconnect retries.
        assertTrue(WifiPower.noteBluetoothDisconnected(app, "CC:DD"))
        assertTrue(WifiPower.turnOffIfUnclaimed(app))
        assertFalse(wifiEnabled())
        assertFalse(WifiPower.ownsWifi(app))
    }

    @Test @Config(sdk = [29]) fun android10RefusesItSoNothingIsTried() {
        CarLinkPreferences(app).turnWifiOn = true
        wifi.isWifiEnabled = false
        assertFalse(WifiPower.turnOnIfWanted(app, "a test", "AA:BB"))
        assertFalse(wifiEnabled())
    }

    @Test fun offeredOnlyBeforeAndroid10() {
        assertEquals(listOf(true, true, false, false), listOf(27, 28, 29, 33).map(WifiPower::possible))
    }

    @Test fun turnOnAndWaitReportsEnabled() {
        wifi.isWifiEnabled = false
        CarLinkPreferences(app).turnWifiOn = true
        var answer: Boolean? = null
        val trying = WifiPower.turnOnAndWait(app, "a test", "AA:BB", done = { answer = it })
        assertTrue(trying)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        assertEquals(true, answer)
    }

    @Test fun turnOnAndWaitCannotTryWithTheSettingOff() {
        wifi.isWifiEnabled = false
        CarLinkPreferences(app).turnWifiOn = false
        var answer: Boolean? = null
        assertFalse(WifiPower.turnOnAndWait(app, "a test", "AA:BB", done = { answer = it }))
        assertEquals(null, answer)
    }
}
