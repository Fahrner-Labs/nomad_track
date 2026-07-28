package com.fahrnerlabs.nomadtrack.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * A Kermit [LogWriter] that appends log lines to a size-capped, rotating file in
 * app-private storage (`filesDir/logs`). Nothing ever leaves the device on its
 * own — the file is only exposed when the user taps "Share logs" in Diagnostics.
 *
 * Writes are serialised on a single daemon thread so logging never blocks the
 * caller, and each line is flushed on write so a crash still leaves the log
 * that led up to it. Severity filtering is handled upstream by the global
 * min-severity (Warn in release), so this writer only ever sees what should be
 * kept.
 *
 * Privacy: the retained file can be shared by the user, so log call sites must
 * never include raw coordinates or other PII — log country codes and ids.
 */
class FileLogWriter(filesDir: File) : LogWriter() {

    private val dir = File(filesDir, "logs").apply { mkdirs() }
    private val current = File(dir, "nomadtrack.log")
    private val previous = File(dir, "nomadtrack.log.1")
    private val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    private val io = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "nt-filelog").apply { isDaemon = true }
    }

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val line = buildString {
            append(stamp.format(Date()))
            append(' ').append(severity.name.first()).append('/').append(tag)
            append(": ").append(message)
            if (throwable != null) {
                append('\n').append(throwable.stackTraceToString())
            }
        }
        io.execute {
            runCatching {
                if (current.length() > MAX_BYTES) {
                    previous.delete()
                    current.renameTo(previous)
                }
                current.appendText(line + "\n")
            }
        }
    }

    /**
     * The current log file, for the user-initiated share action. Returns null
     * when nothing has been logged yet so callers can show an empty state.
     */
    fun currentLogFile(): File? = current.takeIf { it.exists() && it.length() > 0 }

    /**
     * Writes a fatal, uncaught exception to the log **synchronously** — the
     * process is about to die, so this bypasses the background executor (which
     * might never run) to guarantee the stack trace reaches disk. Installed as
     * an uncaught-exception handler so crashes show up in the user-shared log
     * even without a third-party crash reporter. Severity-gate independent.
     */
    fun logCrashBlocking(thread: Thread, throwable: Throwable) {
        runCatching {
            if (current.length() > MAX_BYTES) {
                previous.delete()
                current.renameTo(previous)
            }
            current.appendText(
                stamp.format(Date()) +
                    " E/CRASH: uncaught on thread '${thread.name}'\n" +
                    throwable.stackTraceToString() + "\n",
            )
        }
    }

    private companion object {
        const val MAX_BYTES = 512L * 1024L // ~0.5 MB before rotating to .1
    }
}
