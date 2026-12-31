package com.carlink.app.i18n

import android.content.Context
import com.carlink.app.diagnostics.LogSummaryReader
import com.carlink.app.ui.diagnostics.factLines
import com.carlink.app.ui.diagnostics.hostReason
import com.carlink.app.ui.diagnostics.hostTitle
import com.carlink.app.ui.diagnostics.logHeader
import com.carlink.core.core.PhoneKind
import com.carlink.core.detect.Confidence
import com.carlink.core.detect.Fact
import com.carlink.core.detect.FactSource
import com.carlink.core.detect.HostFacts
import com.carlink.core.detect.HostKind
import com.carlink.core.detect.HostReason
import com.carlink.core.detect.HostSign
import com.carlink.core.detect.PhoneFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The log and the log summary are read by the developers: English in every language ([PseudoContext]). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class DeveloperTextsTest {
    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val other = PseudoContext(RuntimeEnvironment.getApplication())

    @Test fun theLogHeaderAndTheSettingsInTheSummaryStayEnglish() {
        assertEquals(logHeader(app), logHeader(other))
        val rows = LogSummaryReader.settingRows(other, null)
        assertEquals(LogSummaryReader.settingRows(app, null), rows)
        assertTrue(rows.toString(), rows.any { it.first == "Appearance" || it.first == "Picture" })
    }

    /** DiPlay's session log takes a loss's English reason; the translated one is for its screen only. */
    @Test fun carPlaysLogTakesTheEnglishReason() {
        val root = java.io.File(System.getProperty("carlink.repoRoot") ?: "..")
        val code = java.io.File(root, "vendor/diplay/common/src/main/java/com/shilapi/xcertplay/CarPlayHostActivity.kt").readText()
        for (name in listOf("reconnectAfterLoss", "restartCarPlay")) {
            val body = code.substringAfter("private fun $name(").substringBefore("\n    }\n")
            val logged = Regex("""(appendLog|Log\.\w)\(.*""").findAll(body).map { it.value }.toList()
            assertTrue(name, logged.any { "englishReason" in it })
            assertEquals(emptyList<String>(), logged.filter { Regex("[$]reason|[(]reason").containsMatchIn(it) })
        }
    }

    /** Diagnostics › Detected kept its words when they moved to the resources. */
    @Test fun whatDiagnosticsDetectedSays() {
        val host = HostFacts(HostKind.HEAD_UNIT, Confidence.HIGH, listOf(HostReason(HostSign.SMALLEST_WIDTH, "600"), HostReason(HostSign.STEREO_FIRMWARE, "FYT")))
        assertEquals("This device: head unit (high confidence)", hostTitle(app, host))
        assertEquals(listOf("smallest width 600 dp", "FYT stereo firmware"), host.evidence.map { hostReason(app, it) })
        val facts = PhoneFacts(kind = Fact(PhoneKind.IPHONE, FactSource.DRIVER), maker = Fact("Apple", FactSource.BLUETOOTH_UUID),
            model = Fact("iPhone99,9", FactSource.SESSION), name = Fact("Mia", FactSource.NAME), session = PhoneKind.IPHONE)
        assertEquals(listOf("Type: iPhone (you chose)", "Has run: CarPlay", "Maker: Apple (Bluetooth services)",
            "Model: iPhone99,9 (phone's own report, not in the table yet)", "Name: Mia (name guess)"), factLines(app, facts))
    }
}
