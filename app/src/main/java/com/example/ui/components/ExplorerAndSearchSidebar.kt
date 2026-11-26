package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.language.LanguageRegistry
import com.example.data.local.WorkspaceEntity
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.FileNode
import com.example.domain.model.SearchHit
import com.example.domain.model.SymbolDef
import com.example.ui.theme.LocalMonoPalette

@Composable
fun ExplorerSidebar(
    workspaces: List<WorkspaceEntity>,
    activeWorkspace: WorkspaceEntity?,
    fileTree: List<FileNode>,
    isLoading: Boolean,
    activeFilePath: String?,
    onSelectWorkspace: (WorkspaceEntity) -> Unit,
    onDeleteWorkspace: (WorkspaceEntity) -> Unit,
    onNewProjectClick: () -> Unit,
    onOpenSafClick: () -> Unit,
    onRefreshTree: () -> Unit,
    onOpenFile: (FileNode) -> Unit,
    onCreateFile: (parentDirPath: String?) -> Unit,
    onCreateFolder: (parentDirPath: String?) -> Unit,
    onRenameNode: (FileNode) -> Unit,
    onDeleteNode: (FileNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var showWorkspaceMenu by remember { mutableStateOf(false) }
    var fileFilter by remember { mutableStateOf("") }
    val expandedDirs = remember { mutableStateMapOf<String, Boolean>() }

    val flattenedVisibleNodes = remember(fileTree, expandedDirs.toMap(), fileFilter) {
        buildList {
            fun traverse(nodes: List<FileNode>) {
                for (node in nodes) {
                    val matchesFilter = fileFilter.isBlank() ||
                        node.name.contains(fileFilter, ignoreCase = true) ||
                        node.isDirectory
                    if (matchesFilter) add(node)
                    if (node.isDirectory && (expandedDirs[node.id] == true || fileFilter.isNotBlank())) {
                        traverse(node.children)
                    }
                }
            }
            traverse(fileTree)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .testTag("explorer_sidebar"),
    ) {
        // Header + Workspace Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("EXPLORER", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Spacer(Modifier.height(2.dp))
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { showWorkspaceMenu = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = activeWorkspace?.name ?: "No Workspace",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = "Switch Workspace", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                    }
                    DropdownMenu(
                        expanded = showWorkspaceMenu,
                        onDismissRequest = { showWorkspaceMenu = false },
                        modifier = Modifier.background(palette.elevatedSurface),
                    ) {
                        workspaces.forEach { ws ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ws.name,
                                            color = palette.textPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (ws.isSafTree) {
                                            Text("SAF", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        }
                                    }
                                },
                                onClick = {
                                    showWorkspaceMenu = false
                                    onSelectWorkspace(ws)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { onDeleteWorkspace(ws) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove Workspace", tint = palette.textMuted, modifier = Modifier.size(15.dp))
                                    }
                                },
                            )
                        }
                        if (workspaces.isNotEmpty()) HorizontalDivider(color = palette.borderSubtle)
                        DropdownMenuItem(
                            text = { Text("New Project from Template", color = palette.textPrimary) },
                            onClick = {
                                showWorkspaceMenu = false
                                onNewProjectClick()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Open Device Folder (SAF)", color = palette.textPrimary) },
                            onClick = {
                                showWorkspaceMenu = false
                                onOpenSafClick()
                            },
                        )
                    }
                }
            }

            if (activeWorkspace != null) {
                IconButton(onClick = { onCreateFile(null) }, modifier = Modifier.size(34.dp).testTag("new_file_button")) {
                    Icon(Icons.Outlined.NoteAdd, contentDescription = "New File", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = { onCreateFolder(null) }, modifier = Modifier.size(34.dp).testTag("new_folder_button")) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New Folder", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onRefreshTree, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Explorer", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = palette.accentPrimary,
                trackColor = palette.abyssSurface,
            )
        } else {
            HorizontalDivider(color = palette.borderSubtle, thickness = 1.dp)
        }

        if (activeWorkspace == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "No project opened.",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                )
                Text(
                    "Create a local workspace from a template or mount an external folder using Android Storage Access Framework.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                MonoActionChip("Create Project", onClick = onNewProjectClick)
                MonoActionChip("Open Folder (SAF)", onClick = onOpenSafClick)
            }
        } else {
            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                MonoCompactField(
                    value = fileFilter,
                    onValueChange = { fileFilter = it },
                    placeholder = "Filter files...",
                )
            }
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(flattenedVisibleNodes, key = { it.id }) { node ->
                    val isExpanded = expandedDirs[node.id] == true
                    val isSelected = node.pathOrUri == activeFilePath
                    var showNodeMenu by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) palette.highlightSurface else palette.panelSurface)
                            .clickable {
                                if (node.isDirectory) {
                                    expandedDirs[node.id] = !isExpanded
                                } else {
                                    onOpenFile(node)
                                }
                            }
                            .padding(start = (10 + node.depth * 14).dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("tree_item_${node.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (node.isDirectory) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            val lang = LanguageRegistry.detectLanguage(node.name)
                            Text(
                                text = lang.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                modifier = Modifier
                                    .width(24.dp)
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) palette.textPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box {
                            IconButton(onClick = { showNodeMenu = true }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Options for ${node.name}", tint = palette.textMuted, modifier = Modifier.size(15.dp))
                            }
                            DropdownMenu(
                                expanded = showNodeMenu,
                                onDismissRequest = { showNodeMenu = false },
                                modifier = Modifier.background(palette.elevatedSurface),
                            ) {
                                if (node.isDirectory) {
                                    DropdownMenuItem(
                                        text = { Text("New File Here", color = palette.textPrimary) },
                                        leadingIcon = { Icon(Icons.Outlined.NoteAdd, null, tint = palette.textSecondary) },
                                        onClick = {
                                            showNodeMenu = false
                                            expandedDirs[node.id] = true
                                            onCreateFile(node.pathOrUri)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("New Folder Here", color = palette.textPrimary) },
                                        leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null, tint = palette.textSecondary) },
                                        onClick = {
                                            showNodeMenu = false
                                            expandedDirs[node.id] = true
                                            onCreateFolder(node.pathOrUri)
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Rename", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null, tint = palette.textSecondary) },
                                    onClick = {
                                        showNodeMenu = false
                                        onRenameNode(node)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = palette.diagnosticError) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = palette.diagnosticError) },
                                    onClick = {
                                        showNodeMenu = false
                                        onDeleteNode(node)
                                    },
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
fun ProjectSearchSidebar(
    hits: List<SearchHit>,
    isSearching: Boolean,
    onRunSearch: (query: String, caseSensitive: Boolean, useRegex: Boolean) -> Unit,
    onOpenHit: (SearchHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var query by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var useRegex by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp)
            .testTag("search_sidebar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("PROJECT SEARCH", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        MonoCompactField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search across workspace...",
            modifier = Modifier.testTag("project_search_input"),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterToggleChip("Aa", caseSensitive) { caseSensitive = !caseSensitive }
            FilterToggleChip(".*", useRegex) { useRegex = !useRegex }
            Spacer(Modifier.weight(1f))
            MonoActionChip("Search") { onRunSearch(query, caseSensitive, useRegex) }
        }
        if (isSearching) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.accentPrimary)
        }
        HorizontalDivider(color = palette.borderSubtle)
        if (hits.isEmpty() && !isSearching) {
            Text(
                text = if (query.isBlank()) "Enter text or regex to search all workspace files." else "No matches found.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
            )
        } else {
            Text("${hits.size} matches", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(hits) { hit ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.abyssSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
                            .clickable { onOpenHit(hit) }
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "${hit.fileNode.relativePath}:${hit.lineNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = hit.linePreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsAndOutlineSidebar(
    symbols: List<SymbolDef>,
    diagnostics: List<DiagnosticItem>,
    onJumpToLine: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("SYMBOLS & OUTLINE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        if (symbols.isEmpty()) {
            Text("No symbols detected in active file.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(symbols) { sym ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onJumpToLine(sym.line) }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = sym.kind.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier.width(46.dp),
                        )
                        Text(
                            text = sym.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("L${sym.line}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                }
            }
        }

        HorizontalDivider(color = palette.borderSubtle)
        Text("DIAGNOSTICS (${diagnostics.size})", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        if (diagnostics.isEmpty()) {
            Text("0 errors or warnings.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(diagnostics) { d ->
                    val (icon, color) = when (d.severity) {
                        DiagnosticSeverity.ERROR -> Icons.Outlined.ErrorOutline to palette.diagnosticError
                        DiagnosticSeverity.WARNING -> Icons.Outlined.WarningAmber to palette.diagnosticWarning
                        DiagnosticSeverity.INFO -> Icons.Outlined.Info to palette.diagnosticInfo
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.abyssSurface)
                            .clickable { onJumpToLine(d.line) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(icon, contentDescription = d.severity.name, tint = color, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.message, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            Text("Line ${d.line}:${d.column} · ${d.source}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                }
            }
        }
    }
}
