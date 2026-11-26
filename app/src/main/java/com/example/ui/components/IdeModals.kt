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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ExtensionEntity
import com.example.domain.model.EditorPreferences
import com.example.domain.model.ExtensionKind
import com.example.domain.model.ExtensionUiModel
import com.example.domain.model.FileNode
import com.example.domain.model.LanguageId
import com.example.domain.model.ProjectTemplateId
import com.example.ui.theme.BundledPalettes
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMonoPalette
import org.json.JSONArray

data class CommandPaletteEntry(
    val title: String,
    val shortcut: String,
    val category: String,
    val action: () -> Unit,
)

@Composable
fun CommandPaletteDialog(
    commands: List<CommandPaletteEntry>,
    onDismiss: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, commands) {
        if (query.isBlank()) commands
        else commands.filter {
            it.title.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.panelSurface)
                .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("COMMAND PALETTE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            MonoCompactField(query, { query = it }, "Type a command...", modifier = Modifier.testTag("command_palette_input"))
            HorizontalDivider(color = palette.borderSubtle)
            LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(filtered) { cmd ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onDismiss()
                                cmd.action()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cmd.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Text(cmd.category, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        if (cmd.shortcut.isNotBlank()) {
                            Text(
                                text = cmd.shortcut,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, template: ProjectTemplateId) -> Unit,
) {
    val palette = LocalMonoPalette.current
    var name by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(ProjectTemplateId.KOTLIN) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.panelSurface)
                .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("New Local Workspace", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            MonoCompactField(name, { name = it }, "Project name (e.g. my-app)", modifier = Modifier.testTag("new_project_name_input"))
            Text("SELECT TEMPLATE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ProjectTemplateId.entries) { tpl ->
                    val selected = tpl == selectedTemplate
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) palette.highlightSurface else palette.abyssSurface)
                            .border(1.dp, if (selected) palette.accentPrimary else palette.borderSubtle, RoundedCornerShape(6.dp))
                            .clickable { selectedTemplate = tpl }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tpl.languageBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            modifier = Modifier
                                .width(34.dp)
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        onCreate(name.ifBlank { selectedTemplate.name.lowercase() + "_app" }, selectedTemplate)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_create_project_button"),
                ) { Text("Create Workspace", color = palette.accentPrimary) }
            }
        }
    }
}

@Composable
fun ExtensionsSidebar(
    extensions: List<ExtensionUiModel>,
    activePaletteId: String,
    onImportExtensionClick: () -> Unit,
    onToggleExtension: (String, Boolean) -> Unit,
    onApplyTheme: (String) -> Unit,
    onRemoveExtension: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var showApiSpec by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp)
            .testTag("extensions_sidebar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("EXTENSIONS", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1f))
            IconButton(onClick = onImportExtensionClick, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.FileOpen, contentDescription = "Import .monoext.json", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            "Sandboxed theme & snippet packs. No untrusted native code execution.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MonoActionChip("Import .monoext.json", onClick = onImportExtensionClick)
            MonoActionChip("API Spec") { showApiSpec = !showApiSpec }
        }

        if (showApiSpec) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.voidBackground)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
                    .padding(8.dp),
            ) {
                Text("MonoCodes Extension Manifest v1", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    """
                    {
                      "id": "community.my.pack",
                      "name": "My Snippets",
                      "version": "1.0.0",
                      "kind": "SNIPPETS",
                      "permissions": ["EDITOR_SNIPPETS"],
                      "snippets": [{"trigger":"hw","body":"println(\"hi\")","language":"KOTLIN"}]
                    }
                    """.trimIndent(),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
        }

        HorizontalDivider(color = palette.borderSubtle)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(extensions, key = { it.id }) { ext ->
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
                        Icon(Icons.Outlined.Extension, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(ext.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                        Text("v${ext.version}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                    Text("${ext.author} · ${ext.kind.name}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Text(ext.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Perms: ${ext.permissions.joinToString()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier.weight(1f),
                        )
                        if (ext.kind == ExtensionKind.THEME && ext.paletteId != null) {
                            val isApplied = ext.paletteId == activePaletteId
                            MonoActionChip(if (isApplied) "Active" else "Apply") {
                                onApplyTheme(ext.paletteId)
                            }
                        } else {
                            Switch(
                                checked = ext.isEnabled,
                                onCheckedChange = { onToggleExtension(ext.id, it) },
                            )
                        }
                        if (!ext.isBundled) {
                            IconButton(onClick = { onRemoveExtension(ext.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Uninstall", tint = palette.diagnosticError, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtensionPermissionDialog(
    entity: ExtensionEntity?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (entity == null) return
    val palette = LocalMonoPalette.current
    val perms = remember(entity.permissionsJson) {
        runCatching {
            val arr = JSONArray(entity.permissionsJson)
            (0 until arr.length()).map { arr.optString(it) }
        }.getOrDefault(emptyList())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panelSurface,
        icon = { Icon(Icons.Outlined.Security, contentDescription = null, tint = palette.accentPrimary) },
        title = { Text("Install ${entity.name}?", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Author: ${entity.author} (v${entity.version})", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                Text(entity.description, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                Text("Requested Sandbox Permissions:", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                perms.forEach { p ->
                    Text("• $p", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Grant & Install", color = palette.accentPrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        },
    )
}

@Composable
fun SettingsAndLicensesSidebar(
    preferences: EditorPreferences,
    onUpdatePreferences: ((EditorPreferences) -> EditorPreferences) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var showLicensesDialog by remember { mutableStateOf(false) }
    var nameInput by remember(preferences.gitAuthorName) { mutableStateOf(preferences.gitAuthorName) }
    var emailInput by remember(preferences.gitAuthorEmail) { mutableStateOf(preferences.gitAuthorEmail) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("IDE SETTINGS", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
        item {
            Text("Font Size: ${preferences.fontSizeSp.toInt()} sp", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
            Slider(
                value = preferences.fontSizeSp,
                onValueChange = { v -> onUpdatePreferences { it.copy(fontSizeSp = v) } },
                valueRange = 10f..20f,
                colors = SliderDefaults.colors(thumbColor = palette.accentPrimary, activeTrackColor = palette.accentPrimary),
            )
        }
        item {
            SettingsToggleRow("Autosave (1.2s debounce)", preferences.autoSave) { v ->
                onUpdatePreferences { it.copy(autoSave = v) }
            }
            SettingsToggleRow("Line Numbers", preferences.showLineNumbers) { v ->
                onUpdatePreferences { it.copy(showLineNumbers = v) }
            }
            SettingsToggleRow("Minimap", preferences.showMinimap) { v ->
                onUpdatePreferences { it.copy(showMinimap = v) }
            }
            SettingsToggleRow("Word Wrap", preferences.wordWrap) { v ->
                onUpdatePreferences { it.copy(wordWrap = v) }
            }
            SettingsToggleRow("Indent with Spaces (${preferences.tabSize})", preferences.useSpaces) { v ->
                onUpdatePreferences { it.copy(useSpaces = v) }
            }
        }
        item {
            HorizontalDivider(color = palette.borderSubtle)
            Spacer(Modifier.height(6.dp))
            Text("MONO THEME", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Spacer(Modifier.height(4.dp))
            BundledPalettes.forEach { pal ->
                val active = pal.id == preferences.activePaletteId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) palette.highlightSurface else palette.abyssSurface)
                        .clickable { onUpdatePreferences { it.copy(activePaletteId = pal.id) } }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(pal.displayName, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    if (active) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        item {
            HorizontalDivider(color = palette.borderSubtle)
            Spacer(Modifier.height(6.dp))
            Text("GIT IDENTITY", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Spacer(Modifier.height(4.dp))
            MonoCompactField(nameInput, { nameInput = it }, "Author Name")
            Spacer(Modifier.height(6.dp))
            MonoCompactField(emailInput, { emailInput = it }, "Author Email")
            Spacer(Modifier.height(6.dp))
            MonoActionChip("Save Git Identity") {
                onUpdatePreferences { it.copy(gitAuthorName = nameInput, gitAuthorEmail = emailInput) }
            }
        }
        item {
            HorizontalDivider(color = palette.borderSubtle)
            Spacer(Modifier.height(6.dp))
            Text("OPEN SOURCE & PRIVACY", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Spacer(Modifier.height(4.dp))
            Text(
                "MonoCodes is 100% free & open source (Apache 2.0). No ads, no subscriptions, no telemetry, offline-first.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
            Spacer(Modifier.height(6.dp))
            MonoActionChip("View Licenses & Dependencies") { showLicensesDialog = true }
        }
    }

    if (showLicensesDialog) {
        Dialog(
            onDismissRequest = { showLicensesDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize(0.9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.voidBackground)
                    .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("MonoCodes Open-Source Notices", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showLicensesDialog = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }
                HorizontalDivider(color = palette.borderSubtle)
                LazyColumn(modifier = Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("Main Project License: Apache License 2.0", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text("Copyright 2026 MonoCodes Contributors. Full source in repository root LICENSE & README.md.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    item {
                        Text("Bundled Open-Source Dependencies:", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(
                            "• Jetpack Compose, AndroidX Core, Room, DocumentFile — Apache License 2.0\n" +
                                "• Kotlin Coroutines & Standard Library — Apache License 2.0\n" +
                                "• Eclipse JGit (org.eclipse.jgit) — Eclipse Distribution License 1.0 (BSD)\n" +
                                "• JetBrains Mono, Inter, Space Grotesk Fonts — SIL Open Font License 1.1",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalMonoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun TextPromptDialog(
    title: String,
    initialValue: String,
    placeholder: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panelSurface,
        title = { Text(title, color = palette.textPrimary) },
        text = {
            MonoCompactField(text, { text = it }, placeholder, modifier = Modifier.testTag("prompt_dialog_input"))
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.isNotBlank()) onConfirm(text.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("prompt_dialog_confirm"),
            ) { Text(confirmLabel, color = palette.accentPrimary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        },
    )
}

@Composable
fun QuickOpenFileDialog(
    files: List<FileNode>,
    onSelectFile: (FileNode) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, files) {
        if (query.isBlank()) files.take(50)
        else files.filter {
            it.name.contains(query, ignoreCase = true) || it.relativePath.contains(query, ignoreCase = true)
        }.take(50)
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.panelSurface)
                .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("QUICK OPEN FILE (Ctrl+P)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            MonoCompactField(query, { query = it }, "Search files by name or path...", modifier = Modifier.testTag("quick_open_input"))
            HorizontalDivider(color = palette.borderSubtle)
            LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (filtered.isEmpty()) {
                    item {
                        Text("No matching workspace files.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                } else {
                    items(filtered, key = { it.id }) { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onDismiss()
                                    onSelectFile(file)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                Text(file.relativePath, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageModeDialog(
    currentLanguage: LanguageId,
    onSelectLanguage: (LanguageId) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.panelSurface)
                .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("SELECT LANGUAGE MODE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            HorizontalDivider(color = palette.borderSubtle)
            LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(LanguageId.entries) { lang ->
                    val selected = lang == currentLanguage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) palette.highlightSurface else palette.abyssSurface)
                            .clickable {
                                onSelectLanguage(lang)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(lang.badge, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.width(30.dp))
                        Text(lang.displayName, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                        if (selected) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                    }
                }
            }
        }
    }
}
