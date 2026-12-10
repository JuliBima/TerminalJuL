package com.terminaljul

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.io.File

class TerminalViewModel : ViewModel() {

    // Full accumulated terminal text
    var buffer by mutableStateOf("")
        private set

    // Current input line
    var inputLine by mutableStateOf("")

    // Command history for ↑ / ↓
    private val history = mutableListOf<String>()
    private var historyIndex = -1

    private var session: PtySession? = null

    fun init(workDir: File) {
        if (session != null) return
        session = PtySession(workDir)
        viewModelScope.launch {
            session!!.output.collect { chunk ->
                buffer += chunk
                // Keep buffer from growing unbounded (~500 KB)
                if (buffer.length > 500_000) {
                    buffer = buffer.takeLast(400_000)
                }
            }
        }
    }

    fun sendLine() {
        val cmd = inputLine
        if (cmd.isNotEmpty()) {
            history.add(0, cmd)
            historyIndex = -1
        }
        inputLine = ""
        session?.sendLine(cmd)
    }

    fun sendCtrl(char: Char) {
        // Ctrl+C = 0x03, Ctrl+D = 0x04, Ctrl+L = 0x0C, etc.
        val code = char.uppercaseChar().code - 'A'.code + 1
        session?.sendRaw(code.toChar().toString())
    }

    fun sendEscape(seq: String) = session?.sendRaw(seq) ?: Unit

    fun historyUp() {
        val idx = (historyIndex + 1).coerceAtMost(history.lastIndex)
        if (history.isNotEmpty()) {
            historyIndex = idx
            inputLine = history[idx]
        }
    }

    fun historyDown() {
        val idx = historyIndex - 1
        if (idx < 0) {
            historyIndex = -1
            inputLine = ""
        } else {
            historyIndex = idx
            inputLine = history[idx]
        }
    }

    fun clearBuffer() { buffer = "" }

    fun restart(workDir: File) {
        session?.destroy()
        session = PtySession(workDir)
        buffer = ""
        viewModelScope.launch {
            session!!.output.collect { chunk ->
                buffer += chunk
                if (buffer.length > 500_000) buffer = buffer.takeLast(400_000)
            }
        }
    }

    override fun onCleared() {
        session?.destroy()
    }
}
