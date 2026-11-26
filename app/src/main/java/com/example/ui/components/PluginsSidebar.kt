package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CaseTransformMode
import com.example.domain.model.ColorLiteralHit
import com.example.domain.model.DataGenKind
import com.example.domain.model.PluginId
import com.example.domain.model.PluginUiModel
import com.example.domain.model.TodoHit
import com.example.ui.theme.LocalMonoPalette

@Composable
fun PluginsSidebar(
    plugins: List<PluginUiModel>,
    hasActiveTab: Boolean,
    todoHits: List<TodoHit>,
    isScanningTodos: Boolean,
    colorHits: List<ColorLiteralHit>,
    onTogglePlugin: (String, Boolean) -> Unit,
    onToggleComment: () -> Unit,
    onDuplicateLine: () -> Unit,
    onMoveLine: (Boolean) -> Unit,
    onDeleteLine: () -> Unit,
    onMinifyJson: () -> Unit,
    onSortJsonKeys: () -> Unit,
    onScanTodos: () -> Unit,
    onOpenTodoHit: (TodoHit) -> Unit,
    onInsertData: (DataGenKind) -> Unit,
    onTransformCase: (CaseTransformMode) -> Unit,
    onJumpToLine: (Int) -> Unit,
    onToggleMarkdownPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = Toolbox, 1 = All 10 Plug-ins
    val enabledIds = remember(plugins) { plugins.filter { it.isEnabled }.map { it.id }.toSet() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp)
            .testTag("plugins_sidebar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("CODING PLUG-INS (${enabledIds.size}/10)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterToggleChip("Quick Toolbox", selectedTab == 0) { selectedTab = 0 }
            FilterToggleChip("Manage 10 Plug-ins", selectedTab == 1) { selectedTab = 1 }
        }
        HorizontalDivider(color = palette.borderSubtle)

        if (selectedTab == 1) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(plugins, key = { it.id }) { plugin ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.abyssSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plugin.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("${plugin.category} · ${plugin.shortcutHint}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                            Switch(
                                checked = plugin.isEnabled,
                                onCheckedChange = { onTogglePlugin(plugin.id, it) },
                            )
                        }
                        Text(plugin.summary, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasActiveTab) {
                    item {
                        Text(
                            "Open a file in the editor to run line, refactor, JSON, and generator plug-ins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                } else {
                    if (PluginId.COMMENT_TOGGLE.rawId in enabledIds || PluginId.LINE_OPERATIONS.rawId in enabledIds) {
                        item {
                            PluginToolCard("Line & Comment Actions") {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (PluginId.COMMENT_TOGGLE.rawId in enabledIds) {
                                        MonoActionChip("// Comment", onClick = onToggleComment)
                                    }
                                    if (PluginId.LINE_OPERATIONS.rawId in enabledIds) {
                                        MonoActionChip("Dup Line", onClick = onDuplicateLine)
                                        MonoActionChip("Move ↑") { onMoveLine(true) }
                                        MonoActionChip("Move ↓") { onMoveLine(false) }
                                        MonoActionChip("Del Line", onClick = onDeleteLine)
                                    }
                                }
                            }
                        }
                    }

                    if (PluginId.CASE_TRANSFORMER.rawId in enabledIds) {
                        item {
                            PluginToolCard("Case & Text Transformer (at cursor)") {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    CaseTransformMode.entries.forEach { mode ->
                                        MonoActionChip(mode.label) { onTransformCase(mode) }
                                    }
                                }
                            }
                        }
                    }

                    if (PluginId.DATA_GENERATOR.rawId in enabledIds) {
                        item {
                            PluginToolCard("Insert Generated Data (at cursor)") {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    DataGenKind.entries.forEach { kind ->
                                        MonoActionChip(kind.label) { onInsertData(kind) }
                                    }
                                }
                            }
                        }
                    }

                    if (PluginId.JSON_POWER_TOOLS.rawId in enabledIds || PluginId.MARKDOWN_PREVIEW.rawId in enabledIds) {
                        item {
                            PluginToolCard("Format & Preview Tools") {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (PluginId.JSON_POWER_TOOLS.rawId in enabledIds) {
                                        MonoActionChip("Minify JSON", onClick = onMinifyJson)
                                        MonoActionChip("Sort JSON Keys", onClick = onSortJsonKeys)
                                    }
                                    if (PluginId.MARKDOWN_PREVIEW.rawId in enabledIds) {
                                        MonoActionChip("MD Live Preview", onClick = onToggleMarkdownPreview)
                                    }
                                }
                            }
                        }
                    }

                    if (PluginId.COLOR_REGEX_INSPECTOR.rawId in enabledIds) {
                        item {
                            PluginToolCard("Hex Color Literals (${colorHits.size})") {
                                if (colorHits.isEmpty()) {
                                    Text("No #RRGGBB or 0xAARRGGBB colors found in active file.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        colorHits.take(10).forEach { hit ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .clickable { onJumpToLine(hit.line) }
                                                    .padding(vertical = 3.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(Color(hit.argbInt))
                                                        .border(1.dp, palette.borderStrong, RoundedCornerShape(3.dp)),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(hit.hexText, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                                Text("L${hit.line}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (PluginId.TODO_TRACKER.rawId in enabledIds) {
                    item {
                        PluginToolCard("Workspace TODO / FIXME Tracker") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Checklist, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                MonoActionChip("Scan Workspace", onClick = onScanTodos)
                                Text("${todoHits.size} items", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                            if (isScanningTodos) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.accentPrimary)
                            } else if (todoHits.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    todoHits.take(25).forEach { hit ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(palette.panelSurface)
                                                .clickable { onOpenTodoHit(hit) }
                                                .padding(6.dp),
                                        ) {
                                            Text("${hit.tag} · ${hit.fileNode.relativePath}:${hit.line}", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(hit.text, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginToolCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalMonoPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.abyssSurface)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        content()
    }
}
