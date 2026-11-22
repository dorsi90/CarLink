package com.carlink.core.diagnostics

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.andrerinas.openheadunit.App
import com.andrerinas.openheadunit.utils.AppLog
import com.shilapi.xcertplay.CarPlayHostIntegration
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** One saved flag for both processes. Each process caches it for logging and transport callbacks. */
object ConnectionLogCapture {
    private const val ACTION_CHANGED = "com.carlink.core.action.LOG_CAPTURE_CHANGED"
    private val lock = Any()
    private val capture = MutableStateFlow(false)
    val enabled = capture.asStateFlow()

    /** Call before DiAuto's Application startup so the default also covers its startup logs. */
    fun install(app: Application, androidAutoProcess: Boolean) {
        if (androidAutoProcess) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val enabled = flag(context).isFile
                    AppLog.setHostedCapture(enabled)
                    App.provide(app).commManager.refreshWirelessDiagnostics()
                }
            }
            ContextCompat.registerReceiver(app, receiver, IntentFilter(ACTION_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
            AppLog.setHostedCapture(flag(app).isFile)
        } else {
            capture.value = flag(app).isFile
            EventLog.setCapture(capture.value)
            CarPlayHostIntegration.connectionLogsEnabled = { capture.value }
        }
    }

    /** Called by the settings process. An absent flag means off, even after an app update. */
    suspend fun setEnabled(context: Context, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val app = context.applicationContext
            runCatching {
                val flag = flag(app)
                if (enabled) {
                    if (!flag.createNewFile() && !flag.isFile) throw IOException("Cannot enable log capture")
                } else if (!flag.delete() && flag.exists()) {
                    throw IOException("Cannot disable log capture")
                }
                capture.value = enabled
                EventLog.setCapture(enabled)
                app.sendBroadcast(Intent(ACTION_CHANGED).setPackage(app.packageName))
            }.isSuccess
        }
    }

    private fun flag(context: Context): File =
        File(context.createDeviceProtectedStorageContext().filesDir, "connection-log-enabled")
}
