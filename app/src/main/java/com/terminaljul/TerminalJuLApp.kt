package com.terminaljul

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.io.File

private enum class Page { TERMINAL, FILES, EDITOR }

@Composable
fun TerminalJuLApp(
    workspace: File,
    termuxInstalled: Boolean,
    onOpenTermux: () -> Unit
) {
    var page by remember { mutableStateOf(Page.TERMINAL) }
    var currentDir by remember { mutableStateOf(workspace) }
    var command by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("Terminal JuL • Android Shell\nWorkspace: ${workspace.absolutePath}\nKetik 'help' untuk contoh perintah.\n") }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var editorText by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("hello.txt") }
    var refresh by remember { mutableIntStateOf(0) }
    val runner = remember(workspace) { ShellRunner(workspace) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color(0xFF0D1117),
        topBar = {
            Column(Modifier.background(Color(0xFF161B22)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = Color(0xFF75D6A1))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Terminal JuL", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("Android ARM64 • MVP", color = Color.LightGray, fontSize = 11.sp)
                    }
                    Surface(color = if (termuxInstalled) Color(0xFF214B36) else Color(0xFF49391E), shape = RoundedCornerShape(20.dp)) {
                        Text(if (termuxInstalled) "Termux terdeteksi" else "Termux belum ada",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), fontSize = 10.sp)
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF161B22)) {
                NavigationBarItem(selected = page == Page.TERMINAL, onClick = { page = Page.TERMINAL },
                    icon = { Icon(Icons.Default.Terminal, null) }, label = { Text("Terminal") })
                NavigationBarItem(selected = page == Page.FILES, onClick = { page = Page.FILES; refresh++ },
                    icon = { Icon(Icons.Default.Folder, null) }, label = { Text("Files") })
                NavigationBarItem(selected = page == Page.EDITOR, onClick = { page = Page.EDITOR },
                    icon = { Icon(Icons.Default.Code, null) }, label = { Text("Editor") })
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(14.dp)) {
            when (page) {
                Page.TERMINAL -> TerminalPage(
                    output, command, currentDir,
                    onCommandChange = { command = it },
                    onRun = {
                        val cmd = command.trim()
                        if (cmd.isNotEmpty()) {
                            output += "\n${currentDir.name.ifBlank { "workspace" }}$ $cmd\n"
                            command = ""
                            scope.launch {
                                try {
                                    val result = when (cmd) {
                                        "help" -> CommandResult("Perintah contoh: pwd, ls, mkdir nama_folder, cat file.txt, echo teks > file.txt\nCatatan: ini shell Android non-interaktif, bukan Ubuntu/PTY.", 0)
                                        "clear" -> CommandResult("", 0)
                                        else -> runner.run(cmd)
                                    }
                                    if (cmd == "clear") output = ""
                                    else output += result.output + "\n[exit ${result.exitCode}]\n"
                                } catch (e: Exception) {
                                    output += "Error: ${e.message}\n"
                                }
                            }
                        }
                    },
                    onOpenTermux = onOpenTermux,
                    termuxInstalled = termuxInstalled
                )
                Page.FILES -> FilesPage(workspace, currentDir, { currentDir = it }, { file ->
                    selectedFile = file
                    fileName = file.name
                    editorText = runCatching { file.readText() }.getOrDefault("")
                    page = Page.EDITOR
                }, refresh)
                Page.EDITOR -> EditorPage(
                    fileName, editorText,
                    onNameChange = { fileName = it },
                    onTextChange = { editorText = it },
                    onSave = {
                        val safeName = fileName.substringAfterLast('/').trim()
                        if (safeName.isNotBlank()) {
                            val target = (selectedFile?.parentFile ?: currentDir).resolve(safeName)
                            runCatching {
                                target.parentFile?.mkdirs()
                                target.writeText(editorText)
                                selectedFile = target
                                refresh++
                            }.onSuccess { output += "\nSaved: ${target.name}\n" }
                                .onFailure { output += "\nSave error: ${it.message}\n" }
                        }
                    },
                    onNew = {
                        selectedFile = null
                        fileName = "untitled.txt"
                        editorText = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun TerminalPage(
    output: String, command: String, currentDir: File,
    onCommandChange: (String) -> Unit, onRun: () -> Unit,
    onOpenTermux: () -> Unit, termuxInstalled: Boolean
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17251F))) {
            Column(Modifier.padding(12.dp)) {
                Text("Kiro CLI workspace", fontWeight = FontWeight.SemiBold)
                Text("Kiro dijalankan melalui Ubuntu di Termux, bukan shell Android ini.",
                    color = Color(0xFFB9C8BE), fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenTermux, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (termuxInstalled) "Buka Termux untuk Kiro" else "Petunjuk instalasi Termux")
                }
            }
        }
        Text("LOCAL SHELL  •  ${currentDir.name}", color = Color(0xFF75D6A1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Surface(Modifier.weight(1f).fillMaxWidth(), color = Color(0xFF05080C), shape = RoundedCornerShape(12.dp)) {
            Text(output, modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
                color = Color(0xFFD7E2EC), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(value = command, onValueChange = onCommandChange,
                modifier = Modifier.weight(1f).background(Color(0xFF1C2632), RoundedCornerShape(9.dp)).padding(12.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                singleLine = true, decorationBox = { inner -> if (command.isEmpty()) Text("Masukkan perintah...", color = Color.Gray); inner() })
            Spacer(Modifier.width(8.dp))
            Button(onClick = onRun) { Text("Run") }
        }
        Text("Perintah berjalan satu kali per proses. Tidak mendukung sesi interaktif/PTY.",
            color = Color.Gray, fontSize = 10.sp)
    }
}

@Composable
private fun FilesPage(
    workspace: File, current: File, onDirectory: (File) -> Unit,
    onOpenFile: (File) -> Unit, refresh: Int
) {
    var newFolder by remember { mutableStateOf("") }
    val entries = remember(current, refresh) { current.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() }) ?: emptyList() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("WORKSPACE", color = Color(0xFF75D6A1), fontWeight = FontWeight.Bold)
        Text(current.absolutePath, color = Color.LightGray, fontSize = 11.sp)
        Row {
            OutlinedButton(onClick = { if (current.parentFile != null && current != workspace) onDirectory(current.parentFile!!) }) { Text("Up") }
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(value = newFolder, onValueChange = { newFolder = it }, modifier = Modifier.weight(1f),
                label = { Text("Folder baru") }, singleLine = true)
            TextButton(onClick = {
                val name = newFolder.trim().substringAfterLast('/')
                if (name.isNotBlank()) current.resolve(name).mkdirs()
                newFolder = ""
                onDirectory(current)
            }) { Text("Create") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(entries) { file ->
                Row(Modifier.fillMaxWidth().clickable {
                    if (file.isDirectory) onDirectory(file) else onOpenFile(file)
                }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (file.isDirectory) Icons.Default.Folder else Icons.Default.Code, null,
                        tint = if (file.isDirectory) Color(0xFF8DB7E8) else Color(0xFF75D6A1))
                    Spacer(Modifier.width(10.dp))
                    Text(file.name, modifier = Modifier.weight(1f), fontSize = 14.sp)
                    Text(if (file.isDirectory) "DIR" else "${file.length()} B", color = Color.Gray, fontSize = 10.sp)
                }
            }
        }
        Text("File explorer hanya menampilkan workspace privat aplikasi.", color = Color.Gray, fontSize = 10.sp)
    }
}

@Composable
private fun EditorPage(
    fileName: String, text: String, onNameChange: (String) -> Unit,
    onTextChange: (String) -> Unit, onSave: () -> Unit, onNew: () -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("CODE EDITOR", color = Color(0xFF75D6A1), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onNew) { Text("New") }
            Button(onClick = onSave) {
                Icon(Icons.Default.Save, null)
                Spacer(Modifier.width(5.dp))
                Text("Save")
            }
        }
        OutlinedTextField(value = fileName, onValueChange = onNameChange, label = { Text("Nama file") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Surface(Modifier.weight(1f).fillMaxWidth(), color = Color(0xFF080C12), shape = RoundedCornerShape(10.dp)) {
            BasicTextField(value = text, onValueChange = onTextChange,
                modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color(0xFFD7E2EC), fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                decorationBox = { inner -> if (text.isEmpty()) Text("// Tulis kode di sini...", color = Color.Gray); inner() })
        }
        Text("Editor teks sederhana; belum menyediakan syntax highlighting atau LSP.",
            color = Color.Gray, fontSize = 10.sp)
    }
}
