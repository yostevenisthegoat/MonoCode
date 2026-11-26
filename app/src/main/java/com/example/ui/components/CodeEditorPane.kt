package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.language.SyntaxHighlighter
import com.example.data.local.WorkspaceEntity
import com.example.domain.model.CompletionItem
import com.example.domain.model.DataGenKind
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.EditorPreferences
import com.example.domain.model.EditorTab
import com.example.domain.model.FoldRegion
import com.example.domain.model.PluginId
import com.example.domain.model.SymbolDef
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMonoPalette
import com.example.ui.theme.MonoPalette

@Composable
fun EditorTabStrip(
    tabs: List<EditorTab>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    if (tabs.isEmpty()) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(palette.abyssSurface)
            .testTag("editor_tab_strip"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(tabs, key = { it.id }) { tab ->
            val selected = tab.id == activeTabId
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(if (selected) palette.voidBackground else palette.abyssSurface)
                    .clickable { onSelectTab(tab.id) }
                    .padding(start = 12.dp, end = 4.dp)
                    .testTag("editor_tab_${tab.displayName}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tab.language.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) palette.accentPrimary else palette.textMuted,
                    modifier = Modifier
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tab.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) palette.textPrimary else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tab.isDirty) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.accentPrimary),
                    )
                }
                IconButton(
                    onClick = { onCloseTab(tab.id) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close ${tab.displayName}",
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(palette.borderSubtle),
            )
        }
    }
}

@Composable
fun FindReplaceBar(
    visible: Boolean,
    onClose: () -> Unit,
    onReplace: (find: String, replace: String, caseSensitive: Boolean, useRegex: Boolean, replaceAll: Boolean) -> Unit,
) {
    val palette = LocalMonoPalette.current
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var useRegex by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = visible) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panelSurface)
                .border(1.dp, palette.borderSubtle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.FindReplace, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                MonoCompactField(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    placeholder = "Find in file...",
                    modifier = Modifier.weight(1f).testTag("find_input"),
                )
                FilterToggleChip(label = "Aa", active = caseSensitive, onClick = { caseSensitive = !caseSensitive })
                FilterToggleChip(label = ".*", active = useRegex, onClick = { useRegex = !useRegex })
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Find Bar", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MonoCompactField(
                    value = replaceQuery,
                    onValueChange = { replaceQuery = it },
                    placeholder = "Replace with...",
                    modifier = Modifier.weight(1f).testTag("replace_input"),
                )
                MonoActionChip("Replace", onClick = { onReplace(findQuery, replaceQuery, caseSensitive, useRegex, false) })
                MonoActionChip("All", onClick = { onReplace(findQuery, replaceQuery, caseSensitive, useRegex, true) })
            }
        }
    }
}

@Composable
fun CodeEditorSurface(
    tab: EditorTab,
    preferences: EditorPreferences,
    diagnostics: List<DiagnosticItem>,
    foldRegions: List<FoldRegion>,
    completions: List<CompletionItem>,
    jumpToLine: Int?,
    onJumpConsumed: () -> Unit,
    onContentChanged: (String, Int) -> Unit,
    onToggleFold: (Int) -> Unit,
    onInsertCompletion: (CompletionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var textFieldValue by remember(tab.id) {
        mutableStateOf(
            TextFieldValue(
                text = tab.content,
                selection = TextRange(tab.cursorOffset.coerceIn(0, tab.content.length)),
            )
        )
    }

    LaunchedEffect(tab.content, tab.cursorOffset) {
        if (textFieldValue.text != tab.content) {
            textFieldValue = TextFieldValue(
                text = tab.content,
                selection = TextRange(tab.cursorOffset.coerceIn(0, tab.content.length)),
            )
        }
    }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    val lines by remember(tab.content) {
        derivedStateOf { tab.content.split('\n') }
    }
    val lineHeightSp = (preferences.fontSizeSp * 1.45f)

    LaunchedEffect(jumpToLine) {
        if (jumpToLine != null && jumpToLine >= 1) {
            val lineOffsets = tab.content.lines()
            var offset = 0
            for (i in 0 until (jumpToLine - 1).coerceAtMost(lineOffsets.size)) {
                offset += lineOffsets[i].length + 1
            }
            val safe = offset.coerceIn(0, tab.content.length)
            textFieldValue = textFieldValue.copy(selection = TextRange(safe))
            onContentChanged(tab.content, safe)
            val approxPx = ((jumpToLine - 1) * 44).coerceAtLeast(0)
            verticalScroll.animateScrollTo(approxPx)
            onJumpConsumed()
        }
    }

    val currentLineNumber by remember(textFieldValue) {
        derivedStateOf {
            val pos = textFieldValue.selection.start.coerceIn(0, textFieldValue.text.length)
            textFieldValue.text.substring(0, pos).count { it == '\n' } + 1
        }
    }

    val matchingBracketPair by remember(textFieldValue) {
        derivedStateOf {
            SyntaxHighlighter.findMatchingBracket(textFieldValue.text, textFieldValue.selection.start)
        }
    }

    val visualTransformation = remember(tab.language, palette, matchingBracketPair) {
        MonoSyntaxVisualTransformation(tab.language, palette, matchingBracketPair)
    }

    val diagByLine = remember(diagnostics) {
        diagnostics.groupBy { it.line }
    }
    val foldByStartLine = remember(foldRegions) {
        foldRegions.associateBy { it.startLine }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBackground),
    ) {
        // Fold indicator summary if any region is collapsed
        if (tab.foldCollapsedStartLines.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.abyssSurface)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Folded blocks: ${tab.foldCollapsedStartLines.sorted().joinToString { "L$it" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
            HorizontalDivider(color = palette.borderSubtle, thickness = 1.dp)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScroll),
            ) {
                // Line Number & Fold Gutter
                if (preferences.showLineNumbers) {
                    Column(
                        modifier = Modifier
                            .background(palette.abyssSurface)
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        lines.forEachIndexed { idx, _ ->
                            val lineNum = idx + 1
                            val isActive = lineNum == currentLineNumber
                            val lineDiags = diagByLine[lineNum]
                            val hasError = lineDiags?.any { it.severity == DiagnosticSeverity.ERROR } == true
                            val hasWarn = lineDiags?.any { it.severity == DiagnosticSeverity.WARNING } == true
                            val foldRegion = foldByStartLine[lineNum]
                            val isCollapsed = lineNum in tab.foldCollapsedStartLines

                            Row(
                                modifier = Modifier.height((lineHeightSp * 1.15f).dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (hasError || hasWarn) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (hasError) palette.diagnosticError else palette.diagnosticWarning),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                } else {
                                    Spacer(Modifier.width(9.dp))
                                }
                                Text(
                                    text = lineNum.toString(),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = (preferences.fontSizeSp - 1.5f).sp,
                                        lineHeight = lineHeightSp.sp,
                                        color = if (isActive) palette.textPrimary else palette.gutterText,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                )
                                if (foldRegion != null) {
                                    Icon(
                                        imageVector = if (isCollapsed) Icons.Outlined.UnfoldMore else Icons.Outlined.UnfoldLess,
                                        contentDescription = "Toggle fold at line $lineNum",
                                        tint = palette.textMuted,
                                        modifier = Modifier
                                            .padding(start = 3.dp)
                                            .size(12.dp)
                                            .clickable { onToggleFold(lineNum) },
                                    )
                                } else {
                                    Spacer(Modifier.width(15.dp))
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(palette.borderSubtle),
                    )
                }

                // Editable Code Canvas
                val editorModifier = Modifier
                    .weight(1f)
                    .then(if (preferences.wordWrap) Modifier else Modifier.horizontalScroll(horizontalScroll))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("code_editor_input")

                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { incoming ->
                        textFieldValue = incoming
                        onContentChanged(incoming.text, incoming.selection.start)
                    },
                    modifier = editorModifier,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = preferences.fontSizeSp.sp,
                        lineHeight = lineHeightSp.sp,
                        color = palette.textPrimary,
                    ),
                    cursorBrush = SolidColor(palette.accentPrimary),
                    visualTransformation = visualTransformation,
                )
            }

            // Optional Minimap Overlay on right edge
            if (preferences.showMinimap && lines.size > 4) {
                EditorMinimap(
                    lines = lines,
                    diagnostics = diagnostics,
                    currentLine = currentLineNumber,
                    palette = palette,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .fillMaxHeight()
                        .width(44.dp)
                        .background(palette.abyssSurface.copy(alpha = 0.85f))
                        .border(1.dp, palette.borderSubtle),
                )
            }
        }

        // Autocomplete Suggestion Strip
        AnimatedVisibility(visible = completions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelSurface)
                    .border(1.dp, palette.borderSubtle)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(completions) { item ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.elevatedSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
                            .clickable { onInsertCompletion(item) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.kind.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                        )
                    }
                }
            }
        }

        // Quick-Insert Developer Symbol Strip
        QuickSymbolBar(
            tabSize = preferences.tabSize,
            useSpaces = preferences.useSpaces,
            onInsertSymbol = { sym ->
                val cursor = textFieldValue.selection.start.coerceIn(0, textFieldValue.text.length)
                val next = textFieldValue.text.substring(0, cursor) + sym + textFieldValue.text.substring(cursor)
                val nextCursor = cursor + sym.length
                textFieldValue = TextFieldValue(next, TextRange(nextCursor))
                onContentChanged(next, nextCursor)
            },
        )
    }
}

@Composable
private fun EditorMinimap(
    lines: List<String>,
    diagnostics: List<DiagnosticItem>,
    currentLine: Int,
    palette: MonoPalette,
    modifier: Modifier = Modifier,
) {
    val errorLines = remember(diagnostics) {
        diagnostics.filter { it.severity == DiagnosticSeverity.ERROR }.map { it.line }.toSet()
    }
    Canvas(modifier = modifier.padding(4.dp)) {
        val total = lines.size.coerceAtLeast(1)
        val stepY = (size.height / total.coerceAtLeast(40)).coerceAtMost(4f)
        val maxLines = (size.height / stepY).toInt().coerceAtMost(lines.size)
        for (i in 0 until maxLines) {
            val lineNum = i + 1
            val y = i * stepY
            if (lineNum == currentLine) {
                drawRect(
                    color = palette.selectionBg,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, (stepY + 2f)),
                )
            }
            val lineLen = lines[i].trim().length
            if (lineLen > 0) {
                val barW = (lineLen / 80f).coerceIn(0.15f, 1f) * size.width
                val col = if (lineNum in errorLines) palette.diagnosticError else palette.textMuted.copy(alpha = 0.55f)
                drawRect(
                    color = col,
                    topLeft = Offset(0f, y),
                    size = Size(barW, (stepY * 0.7f).coerceAtLeast(1.5f)),
                )
            }
        }
    }
}

@Composable
private fun QuickSymbolBar(
    tabSize: Int,
    useSpaces: Boolean,
    onInsertSymbol: (String) -> Unit,
) {
    val palette = LocalMonoPalette.current
    val symbols = remember(tabSize, useSpaces) {
        val tabStr = if (useSpaces) " ".repeat(tabSize) else "\t"
        listOf(
            "TAB" to tabStr,
            "{" to "{",
            "}" to "}",
            "(" to "(",
            ")" to ")",
            "[" to "[",
            "]" to "]",
            "=" to "=",
            ";" to ";",
            ":" to ":",
            "\"" to "\"",
            "'" to "'",
            "<" to "<",
            ">" to ">",
            "/" to "/",
            "_" to "_",
            "->" to "->",
        )
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(palette.abyssSurface)
            .border(1.dp, palette.borderSubtle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(symbols) { (label, value) ->
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clickable { onInsertSymbol(value) }
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }
        }
    }
}

private class MonoSyntaxVisualTransformation(
    private val language: com.example.domain.model.LanguageId,
    private val palette: MonoPalette,
    private val matchingBrackets: Pair<Int, Int>?,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = SyntaxHighlighter.highlight(text.text, language, palette)
        val finalAnnotated = if (matchingBrackets != null) {
            buildAnnotatedString {
                append(highlighted)
                val (openIdx, closeIdx) = matchingBrackets
                val matchStyle = SpanStyle(
                    background = palette.selectionBg,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold,
                )
                if (openIdx in text.text.indices) addStyle(matchStyle, openIdx, openIdx + 1)
                if (closeIdx in text.text.indices) addStyle(matchStyle, closeIdx, closeIdx + 1)
            }
        } else {
            highlighted
        }
        return TransformedText(finalAnnotated, OffsetMapping.Identity)
    }
}

@Composable
fun EditorBreadcrumbsBar(
    workspaceName: String?,
    tab: EditorTab?,
    symbols: List<SymbolDef>,
    onJumpToSymbol: (Int) -> Unit,
    onOpenQuickOpen: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    if (tab == null) return

    val activeSymbol = remember(tab.content, tab.cursorOffset, symbols) {
        val safeCursor = tab.cursorOffset.coerceIn(0, tab.content.length)
        val cursorLine = tab.content.substring(0, safeCursor).count { it == '\n' } + 1
        symbols.lastOrNull { it.line <= cursorLine }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(palette.voidBackground)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${workspaceName ?: "workspace"} › ${tab.relativePath}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .clickable(onClick = onOpenQuickOpen),
        )
        if (activeSymbol != null) {
            Text(
                text = " › ${activeSymbol.kind} ${activeSymbol.name}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onJumpToSymbol(activeSymbol.line) },
            )
        }
    }
    HorizontalDivider(color = palette.borderSubtle)
}

@Composable
fun PluginEditorRibbon(
    enabledPluginIds: Set<String>,
    isMarkdownFile: Boolean,
    isJsonFile: Boolean,
    isMarkdownPreviewOpen: Boolean,
    onToggleComment: () -> Unit,
    onDuplicateLine: () -> Unit,
    onMoveLine: (Boolean) -> Unit,
    onInsertUuid: () -> Unit,
    onMinifyJson: () -> Unit,
    onToggleMarkdownPreview: () -> Unit,
    onOpenPluginsPanel: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    val hasAny = enabledPluginIds.isNotEmpty()
    if (!hasAny) return

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(palette.panelSurface)
            .border(1.dp, palette.borderSubtle)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Text(
                text = "PLUG-INS",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                modifier = Modifier
                    .clickable(onClick = onOpenPluginsPanel)
                    .padding(horizontal = 4.dp),
            )
        }
        if (PluginId.COMMENT_TOGGLE.rawId in enabledPluginIds) {
            item { MonoActionChip("//", onClick = onToggleComment) }
        }
        if (PluginId.LINE_OPERATIONS.rawId in enabledPluginIds) {
            item { MonoActionChip("Dup", onClick = onDuplicateLine) }
            item { MonoActionChip("↑") { onMoveLine(true) } }
            item { MonoActionChip("↓") { onMoveLine(false) } }
        }
        if (PluginId.DATA_GENERATOR.rawId in enabledPluginIds) {
            item { MonoActionChip("+UUID", onClick = onInsertUuid) }
        }
        if (isJsonFile && PluginId.JSON_POWER_TOOLS.rawId in enabledPluginIds) {
            item { MonoActionChip("Minify", onClick = onMinifyJson) }
        }
        if (isMarkdownFile && PluginId.MARKDOWN_PREVIEW.rawId in enabledPluginIds) {
            item {
                FilterToggleChip(
                    label = if (isMarkdownPreviewOpen) "Edit MD" else "Preview MD",
                    active = isMarkdownPreviewOpen,
                    onClick = onToggleMarkdownPreview,
                )
            }
        }
        item {
            MonoActionChip("All (10)", onClick = onOpenPluginsPanel)
        }
    }
}

@Composable
fun MarkdownPreviewPane(
    markdownText: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    val scrollState = rememberScrollState()
    val lines = remember(markdownText) { markdownText.lines() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBackground)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        var inCodeBlock = false
        val codeBuffer = StringBuilder()

        lines.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.abyssSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
                            .padding(10.dp),
                    ) {
                        Text(
                            text = codeBuffer.toString().trimEnd(),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                        )
                    }
                    codeBuffer.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                return@forEach
            }
            if (inCodeBlock) {
                codeBuffer.appendLine(raw)
                return@forEach
            }

            when {
                trimmed.startsWith("# ") -> Text(
                    text = trimmed.removePrefix("# "),
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.textPrimary,
                )
                trimmed.startsWith("## ") -> Text(
                    text = trimmed.removePrefix("## "),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                )
                trimmed.startsWith("### ") -> Text(
                    text = trimmed.removePrefix("### "),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentPrimary,
                )
                trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> Text(
                    text = "☑ ${trimmed.drop(6)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.gitAdded,
                )
                trimmed.startsWith("- [ ] ") -> Text(
                    text = "☐ ${trimmed.drop(6)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Text(
                    text = "• ${trimmed.drop(2)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
                trimmed.startsWith("> ") -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
                        .background(palette.panelSurface)
                        .padding(10.dp),
                ) {
                    Text(trimmed.removePrefix("> "), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                trimmed == "---" || trimmed == "***" -> HorizontalDivider(color = palette.borderStrong)
                trimmed.isNotEmpty() -> Text(
                    text = trimmed.replace("**", "").replace("`", ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
    }
}

@Composable
fun EmptyWorkspaceHero(
    hasActiveWorkspace: Boolean,
    recentWorkspaces: List<WorkspaceEntity>,
    onSelectRecentWorkspace: (WorkspaceEntity) -> Unit,
    onCreateProject: () -> Unit,
    onOpenSafFolder: () -> Unit,
    onOpenTerminal: () -> Unit,
    onCreateFile: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenQuickOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBackground)
            .verticalScroll(scrollState)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.panelSurface)
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "MonoCodes Logo",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column {
                    Text("MonoCodes", style = MaterialTheme.typography.displaySmall, color = palette.textPrimary)
                    Text("Android Studio Code · Open Source IDE", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }

            HorizontalDivider(color = palette.borderSubtle)
            Text("START", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasActiveWorkspace) {
                    MonoHeroButton(Icons.Outlined.Add, "New File in Workspace", onCreateFile, "hero_new_file_button")
                    MonoHeroButton(Icons.Outlined.Code, "Quick Open File (Ctrl+P)", onOpenQuickOpen, "hero_quick_open_button")
                }
                MonoHeroButton(Icons.Outlined.Code, "New Project from Template", onCreateProject, "hero_new_project_button")
                MonoHeroButton(Icons.Outlined.FolderOpen, "Open Device Folder (SAF)", onOpenSafFolder, "hero_open_saf_button")
                MonoHeroButton(Icons.Outlined.Terminal, "Open Android Shell Terminal", onOpenTerminal, "hero_open_terminal_button")
                MonoHeroButton(Icons.Outlined.Code, "Explore 10 Coding Plug-ins", onOpenPlugins, "hero_open_plugins_button")
            }

            if (recentWorkspaces.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("RECENT WORKSPACES", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentWorkspaces.take(5).forEach { ws ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.panelSurface)
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
                                .clickable { onSelectRecentWorkspace(ws) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(ws.name, style = MaterialTheme.typography.titleSmall, color = palette.accentPrimary, modifier = Modifier.weight(1f))
                            Text(
                                text = if (ws.isSafTree) "SAF" else ws.templateId,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoHeroButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalMonoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = palette.panelSurface,
        modifier = Modifier
            .width(260.dp)
            .minimumInteractiveComponentSize()
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        }
    }
}

@Composable
fun MonoCompactField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.voidBackground)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.labelMedium.copy(color = palette.textPrimary),
            cursorBrush = SolidColor(palette.accentPrimary),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun FilterToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalMonoPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) palette.accentPrimary else palette.elevatedSurface)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) palette.accentOnPrimary else palette.textSecondary,
        )
    }
}

@Composable
fun MonoActionChip(label: String, onClick: () -> Unit) {
    val palette = LocalMonoPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(palette.elevatedSurface)
            .border(1.dp, palette.borderStrong, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
    }
}
