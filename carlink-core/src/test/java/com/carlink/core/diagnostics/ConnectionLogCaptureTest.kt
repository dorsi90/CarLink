package com.carlink.core.diagnostics

import android.app.Application
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], application = Application::class)
class ConnectionLogCaptureTest {
    @Test fun startsOffAndOnlyRecordsWhileEnabled() {
        runBlocking {
            val app: Application = RuntimeEnvironment.getApplication()
            ConnectionLogCapture.install(app, androidAutoProcess = false)
            EventLog.clear()
            try {
                assertFalse(ConnectionLogCapture.enabled.value)
                EventLog.add("test", "off by default")
                assertTrue(EventLog.entries.value.isEmpty())

                assertTrue(ConnectionLogCapture.setEnabled(app, true))
                ConnectionLogCapture.install(app, androidAutoProcess = false)
                assertTrue(ConnectionLogCapture.enabled.value)
                EventLog.add("test", "enabled")

                assertTrue(ConnectionLogCapture.setEnabled(app, false))
                EventLog.add("test", "disabled again")
                assertEquals(listOf("enabled"), EventLog.entries.value.map { it.message })
            } finally {
                ConnectionLogCapture.setEnabled(app, false)
                EventLog.clear()
                EventLog.setCapture(true)
            }
        }
    }
}
