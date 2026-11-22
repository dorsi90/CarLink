package com.andrerinas.openheadunit.utils

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.ArrayDeque
import java.util.concurrent.LinkedBlockingDeque

/** App-owned history survives the very noisy BYD system log buffer. Producers never do disk I/O. */
internal object DiagnosticJournal {
    private const val MAX_FILE_BYTES = 1024 * 1024L
    private const val MAX_TRACE_BYTES = 128 * 1024L
    private const val MAX_LINES = 6000
    private const val BATCH_SIZE = 64 // CarLink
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
            val batch = ArrayList<Entry>(BATCH_SIZE)
            while (true) {
                val entry = try { pending.take() } catch (_: InterruptedException) { return@Thread }
                batch.add(entry)
                pending.drainTo(batch, BATCH_SIZE - 1)
                // Export still has the memory history when storage is full or unavailable.
                runCatching {
                    synchronized(diskLock) {
                        if (AppLog.capturesDiagnostics) {
                            dir.mkdirs()
                            writeBatch(dir, batch, trace = false)
                            writeBatch(dir, batch, trace = true)
                        }
                    }
                }
                batch.clear()
            }
        }, "DiAuto-diagnostic-journal").apply { isDaemon = true; priority = Thread.MIN_PRIORITY; start() }
    }

    /** CarLink: open one buffered stream per file per burst, with rotation between lines. */
    private fun writeBatch(dir: File, batch: List<Entry>, trace: Boolean) {
        if (batch.none { it.trace == trace }) return
        val current = File(dir, if (trace) "wireless-trace.log" else "current.log")
        val limit = if (trace) MAX_TRACE_BYTES else MAX_FILE_BYTES
        var size = current.length()
        var output: OutputStream? = null
        try {
            for (entry in batch) {
                if (!AppLog.capturesDiagnostics) break
                if (entry.trace != trace) continue
                if (size >= limit) {
                    output?.close()
                    output = null
                    val previous = File(dir, if (trace) "wireless-trace.previous.log" else "previous.log")
                    previous.delete()
                    if (!current.renameTo(previous)) current.writeText("")
                    size = 0
                }
                val bytes = (entry.line + "\n").toByteArray(Charsets.UTF_8)
                val stream = output ?: FileOutputStream(current, true).buffered().also { output = it }
                stream.write(bytes)
                size += bytes.size
            }
        } finally {
            output?.close()
        }
    }

    fun record(priority: Int, message: String) {
        if (directory == null || !AppLog.capturesDiagnostics) return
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
        if (directory == null || !AppLog.capturesDiagnostics) return
        val safe = DiagnosticReportRedactor.redact(message, "", "") ?: return
        enqueue(Entry("${System.currentTimeMillis()} [4] $safe", trace = true))
    }

    private fun enqueue(entry: Entry) {
        if (!AppLog.capturesDiagnostics) return
        if (!pending.offer(entry)) { pending.poll(); pending.offer(entry) }
    }

    fun discardPending() = pending.clear()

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
