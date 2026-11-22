package com.shilapi.xcertplay

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SessionLogCaptureTest {
    @get:Rule val directory = TemporaryFolder()

    @Test fun hostedLogOpensOnFirstEnabledWriteAndStopsWhenDisabled() {
        val file = File(directory.root, "logs/diplay.log")
        var enabled = false
        SessionLogFile(file, { enabled }, { "session header" }).use { log ->
            log.append("disabled")
            assertTrue(log.awaitIdle(5000))
            assertFalse(file.exists())

            enabled = true
            log.append("enabled")
            assertTrue(log.awaitIdle(5000))
            assertEquals(listOf("session header", "enabled"), file.readLines())

            enabled = false
            log.append("disabled again")
            log.appendNow("disabled on the async writer")
            assertTrue(log.awaitIdle(5000))
            assertEquals(listOf("session header", "enabled"), file.readLines())
        }
    }
}
