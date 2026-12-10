package com.terminaljul

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File

// ANSI-strip regex — removes escape sequences from shell output for plain display
private val ANSI_RE = Regex("\u001B\\[[0-9;]*[A-Za-z]|\u001B\\][^\u0007]*\u0007|\u001B[^\\[\\]]")

private fun stripAnsi(s: String) = s.replace(ANSI_RE, "")

@Composable
fun TerminalJuLApp(workspace: File) {
    val vm: TerminalViewModel = viewModel()

    LaunchedEffect(workspace) { vm.init(workspace) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TerminalScreen(vm)
    }
}

@Composable
private fun TerminalScreen(vm: TerminalViewModel) {
    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    // Auto-scroll to bottom when buffer changes
    LaunchedEffect(vm.buffer) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    // Auto-focus the input field on launch
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(Modifier.fillMaxSize()) {

        // ── Output area ──────────────────────────────────────────────
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { focusRequester.requestFocus() }
                }
        ) {
            Text(
                text = stripAnsi(vm.buffer),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(8.dp),
                color = Color(0xFFCCFFCC),
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                softWrap = true
            )
        }

        // ── Shortcut row ─────────────────────────────────────────────
        ShortcutBar(vm)

        // ── Input row ────────────────────────────────────────────────
        InputRow(vm, focusRequester)
    }
}

@Composable
private fun ShortcutBar(vm: TerminalViewModel) {
    val keys = listOf(
        "Tab"  to { vm.sendEscape("\t") },
        "↑"    to { vm.historyUp() },
        "↓"    to { vm.historyDown() },
        "Ctrl+C" to { vm.sendCtrl('C') },
        "Ctrl+D" to { vm.sendCtrl('D') },
        "Ctrl+L" to { vm.sendCtrl('L'); vm.clearBuffer() },
        "←"    to { vm.sendEscape("\u001B[D") },
        "→"    to { vm.sendEscape("\u001B[C") },
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF111111))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { (label, action) ->
            ShortcutKey(label, action)
        }
    }
}

@Composable
private fun ShortcutKey(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color(0xFF222222),
        shape = RoundedCornerShape(4.dp),
        tonalElevation = 0.dp
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = Color(0xFFAAFFAA),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun InputRow(vm: TerminalViewModel, focusRequester: FocusRequester) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0A))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$ ",
            color = Color(0xFF44FF44),
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp
        )
        BasicTextField(
            value = vm.inputLine,
            onValueChange = { vm.inputLine = it },
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.Enter -> { vm.sendLine(); true }
                            Key.Tab -> { vm.sendEscape("\t"); true }
                            Key.DirectionUp -> { vm.historyUp(); true }
                            Key.DirectionDown -> { vm.historyDown(); true }
                            Key.C -> if (event.isCtrlPressed) { vm.sendCtrl('C'); true } else false
                            Key.D -> if (event.isCtrlPressed) { vm.sendCtrl('D'); true } else false
                            Key.L -> if (event.isCtrlPressed) { vm.sendCtrl('L'); vm.clearBuffer(); true } else false
                            else -> false
                        }
                    } else false
                },
            textStyle = TextStyle(
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp
            ),
            cursorBrush = SolidColor(Color(0xFF44FF44)),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrect = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(
                onSend = { vm.sendLine() }
            )
        )
    }
}
