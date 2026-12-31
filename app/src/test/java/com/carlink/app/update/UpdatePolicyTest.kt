package com.carlink.app.update

import com.carlink.core.connection.FailureReason
import com.carlink.core.connection.Problem
import com.carlink.core.connection.SessionRequest
import com.carlink.core.connection.SessionState
import com.carlink.core.core.Engine
import com.carlink.core.core.Transport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {
    private val request = SessionRequest(Engine.CARPLAY, Transport.WIRELESS, "AA:BB", "iPhone")

    @Test fun quietOnlyWithoutASession() {
        assertTrue(UpdatePolicy.sessionQuiet(SessionState.Idle, null))
        assertTrue(UpdatePolicy.sessionQuiet(SessionState.Failed(request, null, FailureReason.values().first(), null), null))
        assertFalse("starting", UpdatePolicy.sessionQuiet(
            SessionState.Active(request, null, 1, SessionState.Phase.Starting), null))
        assertFalse("waiting for the driver to fix something", UpdatePolicy.sessionQuiet(
            SessionState.Blocked(request, listOf(Problem.WIFI_OFF)), null))
        assertFalse("a phone switch is asked", UpdatePolicy.sessionQuiet(SessionState.Idle, request))
    }

    @Test fun theOfferWaitsForAFailureAndForOtherQuestions() {
        val failed = SessionState.Failed(request, null, FailureReason.values().first(), null)
        assertTrue(UpdatePolicy.offerNow(SessionState.Idle, null, otherQuestion = false, onHome = true))
        assertFalse("Home shows what failed", UpdatePolicy.offerNow(failed, null, otherQuestion = false, onHome = true))
        assertTrue("the driver checks on About", UpdatePolicy.offerNow(failed, null, otherQuestion = false, onHome = false))
        assertFalse("which phone?", UpdatePolicy.offerNow(SessionState.Idle, null, otherQuestion = true, onHome = true))
        assertFalse("a phone switch is asked", UpdatePolicy.offerNow(SessionState.Idle, request, otherQuestion = false, onHome = true))
    }

    companion object {
        fun release(tag: String): ReleaseInfo {
            val version = AppVersion.parseTag(tag)!!
            return ReleaseInfo(tag, version, "CarLink $version", "notes",
                "${ReleaseRepo.DOWNLOAD_PREFIX}$tag/${ReleaseRepo.apkName(version)}", 1000L,
                "${ReleaseRepo.DOWNLOAD_PREFIX}$tag/${ReleaseRepo.checksumName(version)}")
        }
    }
}
