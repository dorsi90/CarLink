package com.carlink.app.diagnostics

import android.content.Context
import android.os.Environment
import com.carlink.core.diagnostics.EventLog
import java.io.File

/** Removes app-owned diagnostic files and temporary exports. Preferences, pairings and credentials are untouched. */
object DiagnosticsCleanup {
    fun clear(context: Context): Int {
        var removed = 0
        fun remove(file: File) {
            if (file.exists() && file.delete()) removed++
        }
        fun removeLogs(dir: File) {
            dir.listFiles()?.filter { it.isFile && it.extension == "log" }?.forEach(::remove)
        }
        removeLogs(File(context.filesDir, "logs"))
        removeLogs(File(context.filesDir, "diagnostics"))
        context.cacheDir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                child.walkBottomUp().forEach(::remove)
            } else remove(child)
        }
        val externalDirs = listOfNotNull(context.getExternalFilesDir(null),
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, "OpenHeadunitLogs") })
        externalDirs.forEach { dir ->
            dir.listFiles()?.filter { it.isFile && it.name.startsWith("HUR_Log_") && it.extension == "txt" }?.forEach(::remove)
        }
        EventLog.clear()
        return removed
    }
}
