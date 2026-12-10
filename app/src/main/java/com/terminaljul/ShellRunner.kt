package com.terminaljul

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class CommandResult(val output: String, val exitCode: Int)

class ShellRunner(private val workingDirectory: File) {
    suspend fun run(command: String): CommandResult = withContext(Dispatchers.IO) {
        require(command.isNotBlank()) { "Perintah tidak boleh kosong." }
        val process = ProcessBuilder("/system/bin/sh", "-c", command)
            .directory(workingDirectory)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = process.waitFor()
        CommandResult(output.ifBlank { "(tidak ada output)" }, exit)
    }
}
