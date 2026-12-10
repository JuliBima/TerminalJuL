package com.terminaljul

import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * A persistent shell session backed by a real process.
 * Streams stdout/stderr continuously so interactive programs work.
 */
class PtySession(workDir: File) {

    private val _output = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 1024,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
    )
    val output: SharedFlow<String> = _output.asSharedFlow()

    private var process: Process? = null
    private var stdin: OutputStream? = null
    private var readerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    val isAlive: Boolean get() = process?.isAlive == true

    init {
        start(workDir)
    }

    private fun start(workDir: File) {
        try {
            val shell = resolveShell()
            val pb = ProcessBuilder(shell)
                .directory(workDir)
                .redirectErrorStream(true)
                .apply {
                    environment()["TERM"] = "xterm-256color"
                    environment()["HOME"] = workDir.absolutePath
                    environment()["PS1"] = "\\w\\$ "
                }
            process = pb.start()
            stdin = process!!.outputStream

            // Seed a prompt-visible newline so user sees the shell is ready
            sendRaw("\n")

            readerJob = scope.launch {
                readStream(process!!.inputStream)
            }
        } catch (e: Exception) {
            scope.launch { _output.emit("[error] Gagal memulai shell: ${e.message}\n") }
        }
    }

    private fun resolveShell(): String {
        // Prefer bash from Termux if available, otherwise fall back to mksh/sh
        val candidates = listOf(
            "/data/data/com.termux/files/usr/bin/bash",
            "/data/data/com.termux/files/usr/bin/sh",
            "/system/bin/mksh",
            "/system/bin/sh"
        )
        return candidates.firstOrNull { File(it).canExecute() } ?: "/system/bin/sh"
    }

    private suspend fun readStream(stream: InputStream) {
        try {
            val buf = ByteArray(4096)
            while (isActive) {
                val n = stream.read(buf)
                if (n == -1) break
                val chunk = String(buf, 0, n, Charsets.UTF_8)
                _output.emit(chunk)
            }
        } catch (_: Exception) {}
        _output.emit("\n[session ended]\n")
    }

    fun send(text: String) {
        try {
            stdin?.write(text.toByteArray(Charsets.UTF_8))
            stdin?.flush()
        } catch (e: Exception) {
            Log.e("PtySession", "send error: ${e.message}")
        }
    }

    /** Send a full command line followed by newline. */
    fun sendLine(line: String) = send("$line\n")

    /** Send raw bytes (for escape sequences / control keys). */
    fun sendRaw(seq: String) = send(seq)

    fun restart(workDir: File) {
        destroy()
        start(workDir)
    }

    fun destroy() {
        readerJob?.cancel()
        try { stdin?.close() } catch (_: Exception) {}
        process?.destroy()
        process = null
        stdin = null
    }
}
