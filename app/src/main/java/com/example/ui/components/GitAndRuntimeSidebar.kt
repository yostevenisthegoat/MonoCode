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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.GitChangeType
import com.example.domain.model.GitDiffLine
import com.example.domain.model.GitRepoState
import com.example.domain.model.RuntimeToolInfo
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMonoPalette

@Composable
fun GitSidebar(
    gitState: GitRepoState,
    hasWorkspace: Boolean,
    onRefresh: () -> Unit,
    onInitGit: () -> Unit,
    onStageFile: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageFile: (String) -> Unit,
    onCommit: (String) -> Unit,
    onViewDiff: (String?) -> Unit,
    onCheckoutBranch: (String) -> Unit,
    onCreateBranch: (String) -> Unit,
    onMergeBranch: (String) -> Unit,
    onPull: () -> Unit,
    onPush: () -> Unit,
    onCloneRepo: (url: String, folderName: String) -> Unit,
    onSaveCredential: (host: String, username: String, token: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    var commitMessage by remember { mutableStateOf("") }
    var showBranchMenu by remember { mutableStateOf(false) }
    var showNewBranchDialog by remember { mutableStateOf(false) }
    var showCloneDialog by remember { mutableStateOf(false) }
    var showCredentialDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp)
            .testTag("git_sidebar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SOURCE CONTROL", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1f))
            IconButton(onClick = { showCredentialDialog = true }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Key, contentDescription = "Git Credentials", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { showCloneDialog = true }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = "Clone Repository", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Git", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }

        if (gitState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = palette.accentPrimary)
        } else {
            HorizontalDivider(color = palette.borderSubtle)
        }

        if (!hasWorkspace) {
            Text("Open or clone a project to use Git.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        } else if (!gitState.isSupported) {
            Text(
                text = gitState.unavailableReason ?: "Git unavailable for this workspace type.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        } else if (!gitState.isInitialized) {
            Text("This workspace is not a Git repository yet.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            MonoActionChip("Initialize Git Repository", onClick = onInitGit)
        } else {
            // Branch & Remote Actions Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.elevatedSurface)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
                            .clickable { showBranchMenu = true }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CallSplit, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(gitState.currentBranch, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showBranchMenu,
                        onDismissRequest = { showBranchMenu = false },
                        modifier = Modifier.background(palette.elevatedSurface),
                    ) {
                        gitState.branches.forEach { br ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (br.isCurrent) "* ${br.name}" else br.name,
                                        color = palette.textPrimary,
                                    )
                                },
                                onClick = {
                                    showBranchMenu = false
                                    if (!br.isCurrent) onCheckoutBranch(br.name)
                                },
                                trailingIcon = {
                                    if (!br.isCurrent) {
                                        IconButton(
                                            onClick = {
                                                showBranchMenu = false
                                                onMergeBranch(br.name)
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(Icons.Outlined.MergeType, contentDescription = "Merge ${br.name}", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                },
                            )
                        }
                        HorizontalDivider(color = palette.borderSubtle)
                        DropdownMenuItem(
                            text = { Text("+ New Branch", color = palette.textPrimary) },
                            onClick = {
                                showBranchMenu = false
                                showNewBranchDialog = true
                            },
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (gitState.remoteUrl.isNotBlank()) {
                    IconButton(onClick = onPull, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = "Pull", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onPush, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = "Push", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                MonoActionChip("Diff") { onViewDiff(null) }
            }

            // Commit Input
            MonoCompactField(
                value = commitMessage,
                onValueChange = { commitMessage = it },
                placeholder = "Commit message...",
                modifier = Modifier.testTag("git_commit_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoActionChip("Stage All", onClick = onStageAll)
                MonoActionChip("Commit") {
                    if (commitMessage.isNotBlank()) {
                        onCommit(commitMessage)
                        commitMessage = ""
                    }
                }
            }

            gitState.lastError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = palette.diagnosticError)
            }

            HorizontalDivider(color = palette.borderSubtle)

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item {
                    Text(
                        "CHANGES (${gitState.statusEntries.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }
                if (gitState.statusEntries.isEmpty()) {
                    item {
                        Text("Working tree clean.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                } else {
                    items(gitState.statusEntries) { entry ->
                        val badgeColor = when (entry.changeType) {
                            GitChangeType.STAGED -> palette.gitAdded
                            GitChangeType.MODIFIED -> palette.gitModified
                            GitChangeType.UNTRACKED -> palette.textSecondary
                            GitChangeType.CONFLICTED -> palette.gitDeleted
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onViewDiff(entry.path) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.statusCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier.width(18.dp),
                            )
                            Text(
                                text = entry.path,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (entry.changeType == GitChangeType.STAGED) {
                                IconButton(onClick = { onUnstageFile(entry.path) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Unstage", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                            } else {
                                IconButton(onClick = { onStageFile(entry.path) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Stage", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text("COMMIT HISTORY (${gitState.commits.size})", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
                items(gitState.commits) { commit ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.abyssSurface)
                            .padding(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(commit.shortHash, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            Spacer(Modifier.width(8.dp))
                            Text(commit.author, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(commit.message, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 2)
                    }
                }
            }
        }
    }

    if (showNewBranchDialog) {
        var branchName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewBranchDialog = false },
            containerColor = palette.panelSurface,
            title = { Text("Create Branch", color = palette.textPrimary) },
            text = {
                MonoCompactField(branchName, { branchName = it }, "feature/my-branch")
            },
            confirmButton = {
                TextButton(onClick = {
                    if (branchName.isNotBlank()) onCreateBranch(branchName)
                    showNewBranchDialog = false
                }) { Text("Create", color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showNewBranchDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showCloneDialog) {
        var url by remember { mutableStateOf("") }
        var folder by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCloneDialog = false },
            containerColor = palette.panelSurface,
            title = { Text("Clone HTTPS Repository", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoCompactField(url, { url = it }, "https://github.com/org/repo.git")
                    MonoCompactField(folder, { folder = it }, "Local folder name")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (url.isNotBlank()) {
                        val name = folder.ifBlank { url.substringAfterLast('/').removeSuffix(".git").ifBlank { "cloned_repo" } }
                        onCloneRepo(url, name)
                    }
                    showCloneDialog = false
                }) { Text("Clone", color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showCloneDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showCredentialDialog) {
        var host by remember { mutableStateOf("github.com") }
        var username by remember { mutableStateOf("") }
        var token by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCredentialDialog = false },
            containerColor = palette.panelSurface,
            title = { Text("Encrypted Git Credential", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Tokens are encrypted using Android KeyStore AES-256-GCM and never stored in plain text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    MonoCompactField(host, { host = it }, "Host (e.g. github.com)")
                    MonoCompactField(username, { username = it }, "Username")
                    MonoCompactField(token, { token = it }, "Personal Access Token")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (host.isNotBlank() && token.isNotBlank()) onSaveCredential(host, username, token)
                    showCredentialDialog = false
                }) { Text("Encrypt & Save", color = palette.accentPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showCredentialDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }
}

@Composable
fun GitDiffDialog(
    title: String?,
    diffLines: List<GitDiffLine>,
    onClose: () -> Unit,
) {
    if (title == null) return
    val palette = LocalMonoPalette.current
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.voidBackground)
                .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("DIFF · $title", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Diff", tint = palette.textSecondary)
                }
            }
            HorizontalDivider(color = palette.borderSubtle)
            LazyColumn(modifier = Modifier.weight(1f).padding(10.dp)) {
                items(diffLines) { line ->
                    val bg = when (line.prefix) {
                        '+' -> palette.gitAdded.copy(alpha = 0.14f)
                        '-' -> palette.gitDeleted.copy(alpha = 0.14f)
                        else -> palette.voidBackground
                    }
                    val fg = when (line.prefix) {
                        '+' -> palette.gitAdded
                        '-' -> palette.gitDeleted
                        '@' -> palette.diagnosticInfo
                        else -> palette.textSecondary
                    }
                    Text(
                        text = line.text,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RuntimeInspectorSidebar(
    runtimes: List<RuntimeToolInfo>,
    onRefresh: () -> Unit,
    onRunActiveCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMonoPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.panelSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("TOOLCHAIN & RUNTIMES", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefresh, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Scan Runtimes", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            "Live device binary scan. MonoCodes exposes execution only for runtimes actually installed on this Android environment.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
        MonoActionChip("Run File Check / Shell", onClick = onRunActiveCheck)
        HorizontalDivider(color = palette.borderSubtle)

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(runtimes) { tool ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.abyssSurface)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tool.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                        if (tool.isInstalled) {
                            Icon(Icons.Outlined.Check, contentDescription = "Installed", tint = palette.gitAdded, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("READY", style = MaterialTheme.typography.labelSmall, color = palette.gitAdded)
                        } else {
                            Text("UNINSTALLED", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text("${tool.category} · ${tool.binaryName}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Text(tool.notes, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
    }
}
