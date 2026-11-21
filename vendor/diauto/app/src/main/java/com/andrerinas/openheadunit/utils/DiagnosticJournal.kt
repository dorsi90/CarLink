package com.andrerinas.openheadunit.utils

import android.content.Context
import java.io.File
import java.util.ArrayDeque
import java.util.concurrent.LinkedBlockingDeque

/** App-owned history survives the very noisy BYD system log buffer. Producers never do disk I/O. */
internal object DiagnosticJournal {
    private const val MAX_FILE_BYTES = 1024 * 1024L
    private const val MAX_TRACE_BYTES = 128 * 1024L
    private const val MAX_LINES = 6000
    // CarLink: a 1.5 GB-or-less unit keeps a quarter of the in-memory history (about 1 MB at 6000 lines).
    private const val CONSTRAINED_MAX_LINES = 1500
    @Volatile private var maxLines = MAX_LINES
    private data class Entry(val line: String, val trace: Boolean)
    private val pending = LinkedBlockingDeque<Entry>(2048)
    private val recent = ArrayDeque<String>()
    private val diskLock = Any()
    @Volatile private var directory: File? = null

    @Synchronized fun init(context: Context) {
        if (directory != null) return
        val dir = File(context.filesDir, "diagnostics")
        directory = dir
        runCatching { // CarLink
            val am = context.getSystemService(android.app.ActivityManager::class.java)
            val info = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            if (am.isLowRamDevice || info.totalMem in 1..1_536L * 1024 * 1024) maxLines = CONSTRAINED_MAX_LINES
        }
        Thread({
            while (true) {
                val entry = try { pending.take() } catch (_: InterruptedException) { return@Thread }
                // Export still has the memory history when storage is full or unavailable.
                runCatching {
                    synchronized(diskLock) {
                        dir.mkdirs()
                        val current = File(dir, if (entry.trace) "wireless-trace.log" else "current.log")
                        val limit = if (entry.trace) MAX_TRACE_BYTES else MAX_FILE_BYTES
                        if (current.length() >= limit) {
                            val previous = File(dir, if (entry.trace) "wireless-trace.previous.log" else "previous.log")
                            previous.delete()
                            if (!current.renameTo(previous)) current.writeText("")
                        }
                        current.appendText(entry.line + "\n", Charsets.UTF_8)
                    }
                }
            }
        }, "DiAuto-diagnostic-journal").apply { isDaemon = true; start() }
    }

    fun record(priority: Int, message: String) {
        if (directory == null) return
        // Keep the timestamp before queueing; avoid retaining credentials/payloads even on disk.
        val timestamp = System.currentTimeMillis()
        message.lineSequence().take(40).forEach { raw ->
            val safe = DiagnosticReportRedactor.redact(raw, "", "") ?: return@forEach
            val line = "$timestamp [$priority] $safe"
            synchronized(recent) {
                while (recent.size >= maxLines) recent.removeFirst() // CarLink: maxLines
                recent.addLast(line)
            }
            enqueue(Entry(line, trace = false))
        }
    }

    /** Keep radio and transport transitions even when routine engine logs fill their files. */
    fun recordTrace(message: String) {
        if (directory == null) return
        val safe = DiagnosticReportRedactor.redact(message, "", "") ?: return
        enqueue(Entry("${System.currentTimeMillis()} [4] $safe", trace = true))
    }

    private fun enqueue(entry: Entry) {
        if (!pending.offer(entry)) { pending.poll(); pending.offer(entry) }
    }

    /** Called on the export worker, never the UI thread. Include queued lines without a flush wait. */
    fun snapshot(): List<String> {
        val stored = synchronized(diskLock) {
            directory?.let { dir ->
                listOf("previous.log", "current.log").flatMap { name ->
                    runCatching { File(dir, name).readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
                }
            }.orEmpty()
        }
        val memory = synchronized(recent) { recent.toList() }
        return (stored + memory).distinct().takeLast(MAX_LINES)
    }
}
