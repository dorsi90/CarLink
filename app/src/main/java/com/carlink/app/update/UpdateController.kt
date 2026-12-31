package com.carlink.app.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.CoroutineContext

/** Where the updater is; the update dialog and About's update row are drawn from it. */
sealed interface UpdateState {
    data object Idle : UpdateState
    /** A check requested from Settings. */
    data object Checking : UpdateState
    /** The answer to a check the driver asked for. */
    data object UpToDate : UpdateState
    data class CheckFailed(val rateLimited: Boolean) : UpdateState

    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val bytes: Long, val total: Long?) : UpdateState
    data class Verifying(val release: ReleaseInfo) : UpdateState
    /** Android must allow CarLink to install apps first ("Install unknown apps"). */
    data class NeedsPermission(val release: ReleaseInfo) : UpdateState
    data class Installing(val release: ReleaseInfo) : UpdateState
    data class Failed(val release: ReleaseInfo, val error: UpdateError, val detail: String? = null) : UpdateState
}

/** The update dialog is open in these states. */
val UpdateState.showsDialog: Boolean
    get() = this is UpdateState.Available || this is UpdateState.Downloading || this is UpdateState.Verifying ||
        this is UpdateState.NeedsPermission || this is UpdateState.Installing || this is UpdateState.Failed ||
        this is UpdateState.UpToDate || this is UpdateState.CheckFailed

/**
 * Why an update did not install. The downloaded file is deleted in every case but [keepsApk]: an
 * install that did not finish leaves the checked APK for [UpdateController.installManually].
 */
enum class UpdateError(val canRetry: Boolean) {
    DOWNLOAD(true),
    CHECKSUM_MISSING(true),
    CHECKSUM_MISMATCH(false),
    UNREADABLE(false),
    WRONG_PACKAGE(false),
    NOT_NEWER(false),
    WRONG_SIGNER(false),
    INSTALL(true),
    INSTALL_CANCELLED(true),
    ;

    val keepsApk: Boolean get() = this == INSTALL || this == INSTALL_CANCELLED
}

/** The dialog offers "Install manually" (the checked APK is kept in these states). */
val UpdateState.offersManualInstall: Boolean
    get() = this is UpdateState.Installing || (this is UpdateState.Failed && error.keepsApk)

private fun VerifyFailure.toError(): UpdateError = when (this) {
    VerifyFailure.CHECKSUM_MISMATCH -> UpdateError.CHECKSUM_MISMATCH
    VerifyFailure.UNREADABLE -> UpdateError.UNREADABLE
    VerifyFailure.WRONG_PACKAGE -> UpdateError.WRONG_PACKAGE
    VerifyFailure.NOT_NEWER -> UpdateError.NOT_NEWER
    VerifyFailure.WRONG_SIGNER -> UpdateError.WRONG_SIGNER
}

/**
 * The updater: check GitHub, offer a newer release, download it into [downloadDir], verify it
 * ([UpdateVerifier]) and hand it to [installer]. UI-free; call it on the main thread. Every
 * dependency is an interface, so a launcher can reuse it and tests can drive it.
 *
 */
class UpdateController(
    private val scope: CoroutineScope,
    private val io: CoroutineContext,
    private val source: ReleaseSource,
    private val http: UpdateHttp,
    private val verifier: UpdateVerifier,
    private val installer: UpdateInstaller,
    private val prefs: UpdatePrefs,
    val current: AppVersion,
    /** Release build signed with the release key: the only build that checks and installs. */
    val supported: Boolean,
    private val downloadDir: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val log: (String) -> Unit = {},
    /**
     * Suspends until no CarPlay or Android Auto session runs: Android's install screen must never
     * cover a projection while driving, and installing ends both engines (lifecycle audit #7).
     */
    private val awaitSessionQuiet: suspend () -> Unit = {},
    /** Prevents new automatic sessions while the manual update flow is on screen. */
    private val holdAutomaticStarts: (Boolean) -> Unit = {},
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private fun show(next: UpdateState) {
        holdAutomaticStarts(next !is UpdateState.Idle)
        _state.value = next
    }

    private val _lastCheck = MutableStateFlow(prefs.lastUpdateCheckMillis)
    /** Wall-clock time of the last check, 0 for never. */
    val lastCheck: StateFlow<Long> = _lastCheck.asStateFlow()

    private val _latestBetaVersion = MutableStateFlow<AppVersion?>(null)
    /** Filled only by a manual check with beta versions included. */
    val latestBetaVersion: StateFlow<AppVersion?> = _latestBetaVersion.asStateFlow()

    private var job: Job? = null
    private var verifiedFile: File? = null

    init {
        // An APK left from an earlier run (the update installed, or the app was closed mid-way).
        downloadDir.listFiles()?.forEach { it.delete() }
    }

    private val _testVersions = MutableStateFlow(prefs.testVersions)
    /** "Include Beta versions" (GitHub pre-releases). */
    val testVersions: StateFlow<Boolean> = _testVersions.asStateFlow()

    fun setTestVersions(enabled: Boolean) {
        if (enabled == _testVersions.value) return
        prefs.testVersions = enabled
        _testVersions.value = enabled
    }

    /** Check only when requested from Settings › About. */
    fun checkNow() {
        if (!supported || job?.isActive == true || _state.value.showsDialog) return
        show(UpdateState.Checking)
        job = scope.launch {
            val outcome = withContext(io) { source.latest() }
            _latestBetaVersion.value = (source as? GitHubReleaseSource)?.latestBetaVersion
            log("manual check: $outcome")
            // Only an answer updates the "last checked" time: a failed check is not a check.
            if (outcome is CheckOutcome.Newer || outcome is CheckOutcome.UpToDate) {
                val now = clock()
                prefs.lastUpdateCheckMillis = now
                _lastCheck.value = now
            }
            show(when (outcome) {
                is CheckOutcome.Newer ->
                    if (outcome.release.version > current) UpdateState.Available(outcome.release)
                    else UpdateState.UpToDate
                CheckOutcome.UpToDate -> UpdateState.UpToDate
                CheckOutcome.RateLimited -> UpdateState.CheckFailed(rateLimited = true)
                is CheckOutcome.Failed -> UpdateState.CheckFailed(rateLimited = false)
            })
        }
    }

    /** Decline the offer until the next manual check. */
    fun later() {
        if (_state.value is UpdateState.Available) show(UpdateState.Idle)
    }

    /** Close an answer or a failure. */
    fun dismiss() {
        when (_state.value) {
            UpdateState.UpToDate, is UpdateState.CheckFailed -> show(UpdateState.Idle)
            is UpdateState.Failed -> { deleteVerified(); show(UpdateState.Idle) }
            // Android's install screen is up (or never came); closing ours leaves the decision there.
            is UpdateState.Installing -> show(UpdateState.Idle)
            is UpdateState.Available -> later()
            else -> Unit
        }
    }

    /** "Download & install" (and "Try again" after a failure that allows it). */
    fun download() {
        val release = when (val s = _state.value) {
            is UpdateState.Available -> s.release
            is UpdateState.Failed -> s.release.takeIf { s.error.canRetry }
            else -> null
        } ?: return
        if (job?.isActive == true) return
        // Each attempt gets its own file. A cancelled attempt's thread can sit in a blocking read
        // for up to the read timeout and then deletes its file; with one shared name it deleted the
        // file of the attempt the driver started after Cancel, which then failed as unreadable.
        val file = try {
            newDownloadFile(release)
        } catch (e: IOException) {
            log("download failed: ${e.message}")
            fail(release, UpdateError.DOWNLOAD, null, e.message)
            return
        }
        show(UpdateState.Downloading(release, 0L, release.apkSize.takeIf { it > 0 }))
        job = scope.launch {
            try {
                val expected = release.sha256 ?: release.checksumUrl?.let { url ->
                    withContext(io) { http.getText(url) }.takeIf { it.code in 200..299 }?.body?.let(ReleaseParser::parseChecksum)
                }
                if (expected == null) {
                    fail(release, UpdateError.CHECKSUM_MISSING, file)
                    return@launch
                }
                val context = coroutineContext
                var lastPercent = -1L
                withContext(io) {
                    http.download(release.apkUrl, file, isCancelled = { !context.isActive }) { bytes, total ->
                        // A cancelled attempt still reading must not move the next attempt's bar.
                        if (!context.isActive) return@download
                        val percent = if (total != null && total > 0) bytes * 100 / total else bytes / (512 * 1024)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            _state.update { s ->
                                if (s is UpdateState.Downloading && s.release == release) s.copy(bytes = bytes, total = total ?: s.total) else s
                            }
                        }
                    }
                }
                show(UpdateState.Verifying(release))
                val failure = withContext(io) { verifier.verify(file, expected) }
                if (failure != null) {
                    log("verification failed: $failure")
                    fail(release, failure.toError(), file)
                    return@launch
                }
                verifiedFile = file
                installOrAsk(release, file)
            } catch (cancelled: CancellationException) {
                file.delete()
                log("download cancelled")
                throw cancelled
            } catch (_: DownloadCancelledException) {
                file.delete()
                log("download cancelled")
            } catch (e: IOException) {
                // A cancelled attempt blocked in a read (download or checksum) ends with the read
                // timeout, not DownloadCancelledException. It must not fail the attempt the driver
                // started after Cancel, nor delete that attempt's verified file.
                if (!isActive) {
                    file.delete()
                    log("download cancelled")
                    return@launch
                }
                log("download failed: ${e.message}")
                fail(release, UpdateError.DOWNLOAD, file, e.message)
            }
        }
    }

    /** A new, unique file in [downloadDir] for one download attempt (named after the release, ending in .apk). */
    private fun newDownloadFile(release: ReleaseInfo): File {
        downloadDir.mkdirs()
        val prefix = ReleaseRepo.apkName(release.version).removeSuffix(".apk") + "-"
        return File.createTempFile(prefix, ".apk", downloadDir)
    }

    /** Cancel a download, an install waiting for the session to end, or a pending permission; the offer stays open. */
    fun cancel() {
        val release = when (val s = _state.value) {
            is UpdateState.Downloading -> s.release
            is UpdateState.Verifying -> s.release
            is UpdateState.NeedsPermission -> s.release
            else -> return
        }
        job?.cancel()
        verifiedFile?.delete()
        verifiedFile = null
        show(UpdateState.Available(release))
    }

    /** Opens Android's "Install unknown apps" page; the install continues when Home resumes. */
    fun openInstallPermission() = installer.openInstallPermissionSettings()

    /**
     * "Install manually": opens the kept, checked APK in Android's own installer screen. Some head
     * units block PackageInstaller sessions silently, so the automatic install never shows a screen.
     */
    fun installManually() {
        val release = when (val s = _state.value) {
            is UpdateState.Installing -> s.release
            is UpdateState.Failed -> s.release.takeIf { s.error.keepsApk }
            else -> null
        } ?: return
        val file = verifiedFile?.takeIf { it.isFile } ?: return
        if (installer.openForManualInstall(file)) {
            log("manual install: opened ${file.name}")
        } else {
            log("manual install: no app opened ${file.name}")
            fail(release, UpdateError.INSTALL, null, "no app opened the file")
        }
    }

    fun resumeAfterPermission() {
        val waiting = _state.value as? UpdateState.NeedsPermission ?: return
        val file = verifiedFile ?: return
        if (!installer.canInstall()) return
        // Home resumes often: an install already waiting (for the session to end) is the only one.
        // A second job would install twice, or fail visibly after Cancel had deleted the file.
        if (job?.isActive == true) return
        job = scope.launch { installOrAsk(waiting.release, file) }
    }

    private suspend fun installOrAsk(release: ReleaseInfo, file: File) {
        if (!installer.canInstall()) {
            show(UpdateState.NeedsPermission(release))
            return
        }
        awaitSessionQuiet()
        show(UpdateState.Installing(release))
        try {
            // The file stays until Android answers: when its install screen never comes, it is what
            // "Install manually" opens.
            withContext(io) { installer.install(file) }
        } catch (e: IOException) {
            log("install failed: ${e.message}")
            fail(release, UpdateError.INSTALL, null, e.message)
        }
    }

    /** The PackageInstaller session's answer (UpdateInstallReceiver). */
    fun onInstallStatus(status: InstallStatus) {
        val installing = _state.value as? UpdateState.Installing ?: run {
            // The dialog was closed while Android's install screen was up: only tidy up.
            if (status !is InstallStatus.WaitingForUser) deleteVerified()
            return
        }
        log("install: $status")
        when (status) {
            InstallStatus.WaitingForUser -> Unit
            // Usually not seen: Android stops CarLink to replace it.
            InstallStatus.Success -> { deleteVerified(); show(UpdateState.Idle) }
            InstallStatus.Aborted -> fail(installing.release, UpdateError.INSTALL_CANCELLED, null)
            is InstallStatus.Failure -> fail(installing.release, UpdateError.INSTALL, null, status.message)
        }
    }

    private fun fail(release: ReleaseInfo, error: UpdateError, file: File?, detail: String? = null) {
        file?.delete()
        if (!error.keepsApk) deleteVerified()
        show(UpdateState.Failed(release, error, detail))
    }

    private fun deleteVerified() {
        verifiedFile?.delete()
        verifiedFile = null
    }
}
