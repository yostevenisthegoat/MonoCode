package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.model.BottomPanelTab
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.TerminalSessionUi
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMonoPalette

@Composable
fun WorkbenchBottomPanel(
    activeBottomTab: BottomPanelTab,
    onSelectBottomTab: (BottomPanelTab) -> Unit,
    onClosePanel: () -> Unit,
    sessions: List<TerminalSessionUi>,
    activeSessionId: String?,
    onCreateTerminalSession: () -> Unit,
    onSelectTerminalSession: (String) -> Unit,
    onCloseTerminalSession: (String) -> Unit,
    onSendTerminalCommand: (String, String) -> Unit,
    onInterruptTerminal: (String) -> Unit,
    onClearTerminal: (String) -> Unit,
    diagnostics: List<DiagnosticItem>,
    onJumpToLine: (Int) -> Unit,
    buildOutputLines: List<String>,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.abyssSurface)
            .border(1.dp, palette.borderSubtle)
            .testTag("workbench_bottom_panel"),
    ) {
        // Bottom Panel Header Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(palette.panelSurface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomPanelTab.entries.forEach { tab ->
                val selected = tab == activeBottomTab
                val label = if (tab == BottomPanelTab.PROBLEMS && diagnostics.isNotEmpty()) {
                    "${tab.label} (${diagnostics.size})"
                } else tab.label
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) palette.textPrimary else palette.textMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) palette.elevatedSurface else palette.panelSurface)
                        .clickable { onSelectBottomTab(tab) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onClosePanel, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Close Bottom Panel", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
        HorizontalDivider(color = palette.borderSubtle)

        when (activeBottomTab) {
            BottomPanelTab.TERMINAL -> {
                TerminalTabContent(
                    sessions = sessions,
                    activeSessionId = activeSessionId,
                    onCreateSession = onCreateTerminalSession,
                    onSelectSession = onSelectTerminalSession,
                    onCloseSession = onCloseTerminalSession,
                    onSendCommand = onSendTerminalCommand,
                    onInterrupt = onInterruptTerminal,
                    onClear = onClearTerminal,
                )
            }
            BottomPanelTab.PROBLEMS -> {
                if (diagnostics.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        Text("No problems detected in the active file.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(diagnostics) { d ->
                            val color = when (d.severity) {
                                DiagnosticSeverity.ERROR -> palette.diagnosticError
                                DiagnosticSeverity.WARNING -> palette.diagnosticWarning
                                DiagnosticSeverity.INFO -> palette.diagnosticInfo
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onJumpToLine(d.line) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(d.severity.name, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.width(68.dp))
                                Text(d.message, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                Text("L${d.line}:${d.column}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }
            }
            BottomPanelTab.OUTPUT -> {
                SelectionContainer {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (buildOutputLines.isEmpty()) {
                            item {
                                Text("Run File Check / Shell from the top toolbar to view diagnostics and output.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        } else {
                            items(buildOutputLines) { line ->
                                Text(
                                    text = line,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalTabContent(
    sessions: List<TerminalSessionUi>,
    activeSessionId: String?,
    onCreateSession: () -> Unit,
    onSelectSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onSendCommand: (String, String) -> Unit,
    onInterrupt: (String) -> Unit,
    onClear: (String) -> Unit,
) {
    val palette = LocalMonoPalette.current
    val active = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.firstOrNull()
    var commandInput by remember { mutableStateOf("") }
    var historyCursor by remember { mutableIntStateOf(-1) }
    val listState = rememberLazyListState()

    LaunchedEffect(active?.lines?.size) {
        val count = active?.lines?.size ?: 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Terminal session strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.abyssSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sessions, key = { it.id }) { session ->
                    val selected = session.id == active?.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) palette.elevatedSurface else palette.panelSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
                            .clickable { onSelectSession(session.id) }
                            .padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(session.title, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        IconButton(onClick = { onCloseSession(session.id) }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close Terminal", tint = palette.textMuted, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
            IconButton(onClick = onCreateSession, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "New Terminal Tab", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            if (active != null) {
                IconButton(onClick = { onInterrupt(active.id) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Stop, contentDescription = "Ctrl+C Interrupt", tint = palette.diagnosticError, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onClear(active.id) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear Terminal", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }
        HorizontalDivider(color = palette.borderSubtle)

        if (active == null) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                MonoActionChip("Start /system/bin/sh Session", onClick = onCreateSession)
            }
        } else {
            SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.voidBackground)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(active.lines) { line ->
                        val color = when {
                            line.isError -> palette.diagnosticError
                            line.isSystem -> palette.textMuted
                            else -> palette.textPrimary
                        }
                        Text(
                            text = line.text,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                        )
                    }
                }
            }

            // Shell Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelSurface)
                    .border(1.dp, palette.borderSubtle)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("$", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, color = palette.textPrimary),
                    cursorBrush = SolidColor(palette.accentPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commandInput.isNotBlank()) {
                                onSendCommand(active.id, commandInput)
                                commandInput = ""
                                historyCursor = -1
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f).testTag("terminal_command_input"),
                )
                if (active.history.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val nextIdx = (historyCursor + 1).coerceAtMost(active.history.lastIndex)
                            historyCursor = nextIdx
                            commandInput = active.history[active.history.lastIndex - nextIdx]
                        },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous Command", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = {
                        if (commandInput.isNotBlank()) {
                            onSendCommand(active.id, commandInput)
                            commandInput = ""
                            historyCursor = -1
                        }
                    },
                    modifier = Modifier.size(32.dp).testTag("terminal_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Run Command", tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
