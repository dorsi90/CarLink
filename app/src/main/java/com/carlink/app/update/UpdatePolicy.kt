package com.carlink.app.update

import com.carlink.core.connection.SessionRequest
import com.carlink.core.connection.SessionState

/** What the updater remembers (stored with CarLink's screen preferences, ui/UiPreferences). */
interface UpdatePrefs {
    /** Wall-clock time of the last check attempt, 0 for never. */
    var lastUpdateCheckMillis: Long
    /** "Include Beta versions": GitHub pre-releases are offered too; off by default. */
    var testVersions: Boolean
}

/** Decide when projection is idle enough to offer or install an update. */
object UpdatePolicy {
    /**
     * No projection session is starting, running or waiting for the driver.
     */
    fun sessionQuiet(state: SessionState, pendingSwitch: SessionRequest?): Boolean =
        pendingSwitch == null && (state is SessionState.Idle || state is SessionState.Failed)
}
