package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.extensions.ExtensionManager
import com.example.core.filesystem.WorkspaceManager
import com.example.core.git.GitEngine
import com.example.core.language.CodeIntelligenceEngine
import com.example.core.language.LanguageRegistry
import com.example.core.language.SyntaxHighlighter
import com.example.core.plugins.PluginEngine
import com.example.core.terminal.TerminalManager
import com.example.data.local.ExtensionEntity
import com.example.data.local.IdeSettingsEntity
import com.example.data.local.MonoDatabase
import com.example.data.local.OpenTabEntity
import com.example.data.local.WorkspaceEntity
import com.example.domain.model.ActivityDestination
import com.example.domain.model.BottomPanelTab
import com.example.domain.model.CaseTransformMode
import com.example.domain.model.ColorLiteralHit
import com.example.domain.model.CompletionItem
import com.example.domain.model.DataGenKind
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.EditorPreferences
import com.example.domain.model.EditorTab
import com.example.domain.model.ExtensionUiModel
import com.example.domain.model.FileNode
import com.example.domain.model.FoldRegion
import com.example.domain.model.GitDiffLine
import com.example.domain.model.GitRepoState
import com.example.domain.model.LanguageId
import com.example.domain.model.PluginId
import com.example.domain.model.PluginUiModel
import com.example.domain.model.ProjectTemplateId
import com.example.domain.model.RuntimeToolInfo
import com.example.domain.model.SearchHit
import com.example.domain.model.SymbolDef
import com.example.domain.model.TodoHit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class UndoSnapshot(
    val content: String,
    val cursorOffset: Int,
)

class IdeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = MonoDatabase.getInstance(application)
    private val workspaceDao = db.workspaceDao()
    private val settingsDao = db.ideSettingsDao()
    private val credentialDao = db.gitCredentialDao()

    private val workspaceManager = WorkspaceManager(application)
    private val gitEngine = GitEngine(credentialDao)
    private val extensionManager = ExtensionManager(application, db.extensionDao())
    private val pluginEngine = PluginEngine(db.pluginDao())
    val terminalManager = TerminalManager(
        defaultWorkingDir = File(application.filesDir, "workspaces"),
        scope = viewModelScope,
    )

    val workspaces: StateFlow<List<WorkspaceEntity>> = workspaceDao.observeWorkspaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val extensions: StateFlow<List<ExtensionUiModel>> = extensionManager.extensionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plugins: StateFlow<List<PluginUiModel>> = db.pluginDao().observePlugins()
        .map { list ->
            list.map {
                PluginUiModel(
                    id = it.id,
                    name = it.name,
                    category = it.category,
                    summary = it.summary,
                    shortcutHint = it.shortcutHint,
                    isEnabled = it.isEnabled,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<EditorPreferences> = settingsDao.observeSettings()
        .map { entity ->
            if (entity == null) EditorPreferences()
            else EditorPreferences(
                fontSizeSp = entity.fontSizeSp,
                tabSize = entity.tabSize,
                useSpaces = entity.useSpaces,
                wordWrap = entity.wordWrap,
                showMinimap = entity.showMinimap,
                showLineNumbers = entity.showLineNumbers,
                autoSave = entity.autoSave,
                activePaletteId = entity.activePaletteId,
                gitAuthorName = entity.gitAuthorName,
                gitAuthorEmail = entity.gitAuthorEmail,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EditorPreferences())

    private val _activeWorkspace = MutableStateFlow<WorkspaceEntity?>(null)
    val activeWorkspace: StateFlow<WorkspaceEntity?> = _activeWorkspace.asStateFlow()

    private val _fileTree = MutableStateFlow<List<FileNode>>(emptyList())
    val fileTree: StateFlow<List<FileNode>> = _fileTree.asStateFlow()

    private val _isLoadingTree = MutableStateFlow(false)
    val isLoadingTree: StateFlow<Boolean> = _isLoadingTree.asStateFlow()

    private val _openTabs = MutableStateFlow<List<EditorTab>>(emptyList())
    val openTabs: StateFlow<List<EditorTab>> = _openTabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _splitTabId = MutableStateFlow<String?>(null)
    val splitTabId: StateFlow<String?> = _splitTabId.asStateFlow()

    private val _isSplitMode = MutableStateFlow(false)
    val isSplitMode: StateFlow<Boolean> = _isSplitMode.asStateFlow()

    val activeTab: StateFlow<EditorTab?> = combine(_openTabs, _activeTabId) { tabs, id ->
        tabs.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val splitTab: StateFlow<EditorTab?> = combine(_openTabs, _splitTabId) { tabs, id ->
        tabs.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _diagnostics = MutableStateFlow<List<DiagnosticItem>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticItem>> = _diagnostics.asStateFlow()

    private val _symbols = MutableStateFlow<List<SymbolDef>>(emptyList())
    val symbols: StateFlow<List<SymbolDef>> = _symbols.asStateFlow()

    private val _foldRegions = MutableStateFlow<List<FoldRegion>>(emptyList())
    val foldRegions: StateFlow<List<FoldRegion>> = _foldRegions.asStateFlow()

    private val _completions = MutableStateFlow<List<CompletionItem>>(emptyList())
    val completions: StateFlow<List<CompletionItem>> = _completions.asStateFlow()

    private val _projectSearchHits = MutableStateFlow<List<SearchHit>>(emptyList())
    val projectSearchHits: StateFlow<List<SearchHit>> = _projectSearchHits.asStateFlow()

    private val _isSearchingProject = MutableStateFlow(false)
    val isSearchingProject: StateFlow<Boolean> = _isSearchingProject.asStateFlow()

    private val _gitState = MutableStateFlow(GitRepoState())
    val gitState: StateFlow<GitRepoState> = _gitState.asStateFlow()

    private val _gitDiffLines = MutableStateFlow<List<GitDiffLine>>(emptyList())
    val gitDiffLines: StateFlow<List<GitDiffLine>> = _gitDiffLines.asStateFlow()

    private val _diffTargetTitle = MutableStateFlow<String?>(null)
    val diffTargetTitle: StateFlow<String?> = _diffTargetTitle.asStateFlow()

    private val _runtimes = MutableStateFlow<List<RuntimeToolInfo>>(emptyList())
    val runtimes: StateFlow<List<RuntimeToolInfo>> = _runtimes.asStateFlow()

    private val _buildOutputLines = MutableStateFlow<List<String>>(emptyList())
    val buildOutputLines: StateFlow<List<String>> = _buildOutputLines.asStateFlow()

    private val _pendingExtension = MutableStateFlow<ExtensionEntity?>(null)
    val pendingExtension: StateFlow<ExtensionEntity?> = _pendingExtension.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _activeDestination = MutableStateFlow(ActivityDestination.EXPLORER)
    val activeDestination: StateFlow<ActivityDestination> = _activeDestination.asStateFlow()

    private val _activeBottomTab = MutableStateFlow(BottomPanelTab.TERMINAL)
    val activeBottomTab: StateFlow<BottomPanelTab> = _activeBottomTab.asStateFlow()

    private val _isSidebarOpen = MutableStateFlow(true)
    val isSidebarOpen: StateFlow<Boolean> = _isSidebarOpen.asStateFlow()

    private val _isBottomPanelOpen = MutableStateFlow(false)
    val isBottomPanelOpen: StateFlow<Boolean> = _isBottomPanelOpen.asStateFlow()

    private val _showFindReplace = MutableStateFlow(false)
    val showFindReplace: StateFlow<Boolean> = _showFindReplace.asStateFlow()

    private val _jumpToLineRequest = MutableStateFlow<Pair<String, Int>?>(null)
    val jumpToLineRequest: StateFlow<Pair<String, Int>?> = _jumpToLineRequest.asStateFlow()

    private val _todoHits = MutableStateFlow<List<TodoHit>>(emptyList())
    val todoHits: StateFlow<List<TodoHit>> = _todoHits.asStateFlow()

    private val _isScanningTodos = MutableStateFlow(false)
    val isScanningTodos: StateFlow<Boolean> = _isScanningTodos.asStateFlow()

    private val _colorHits = MutableStateFlow<List<ColorLiteralHit>>(emptyList())
    val colorHits: StateFlow<List<ColorLiteralHit>> = _colorHits.asStateFlow()

    private val _isMarkdownPreviewOpen = MutableStateFlow(false)
    val isMarkdownPreviewOpen: StateFlow<Boolean> = _isMarkdownPreviewOpen.asStateFlow()

    val flatWorkspaceFiles: StateFlow<List<FileNode>> = _fileTree
        .map { tree ->
            val out = mutableListOf<FileNode>()
            val queue = ArrayDeque<FileNode>()
            queue.addAll(tree)
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node.isDirectory) queue.addAll(0, node.children)
                else out.add(node)
            }
            out
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val undoStacks = mutableMapOf<String, ArrayDeque<UndoSnapshot>>()
    private val redoStacks = mutableMapOf<String, ArrayDeque<UndoSnapshot>>()
    private var autoSaveJob: Job? = null
    private var analysisJob: Job? = null

    init {
        viewModelScope.launch {
            extensionManager.seedBundledExtensionsIfNeeded()
            pluginEngine.seedBundledPlugins()
            refreshRuntimes()
            // Restore most recently opened workspace if one exists
            val existing = workspaceDao.observeWorkspaces()
            existing.collect { list ->
                if (_activeWorkspace.value == null && list.isNotEmpty()) {
                    openWorkspace(list.first())
                }
            }
        }
    }

    fun selectDestination(dest: ActivityDestination) {
        if (_activeDestination.value == dest) {
            _isSidebarOpen.value = !_isSidebarOpen.value
        } else {
            _activeDestination.value = dest
            _isSidebarOpen.value = true
        }
    }

    fun setSidebarOpen(open: Boolean) {
        _isSidebarOpen.value = open
    }

    fun toggleBottomPanel(tab: BottomPanelTab? = null) {
        if (tab != null) {
            _activeBottomTab.value = tab
            _isBottomPanelOpen.value = true
            if (tab == BottomPanelTab.TERMINAL && terminalManager.sessions.value.isEmpty()) {
                val ws = _activeWorkspace.value
                val dir = if (ws != null && !ws.isSafTree) ws.pathOrUri else null
                terminalManager.createSession(dir)
            }
        } else {
            val next = !_isBottomPanelOpen.value
            _isBottomPanelOpen.value = next
            if (next && _activeBottomTab.value == BottomPanelTab.TERMINAL && terminalManager.sessions.value.isEmpty()) {
                val ws = _activeWorkspace.value
                val dir = if (ws != null && !ws.isSafTree) ws.pathOrUri else null
                terminalManager.createSession(dir)
            }
        }
    }

    fun toggleFindReplace() {
        _showFindReplace.value = !_showFindReplace.value
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    private fun postBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun createProject(name: String, template: ProjectTemplateId) {
        viewModelScope.launch {
            workspaceManager.createLocalProject(name, template)
                .onSuccess { ws ->
                    workspaceDao.upsertWorkspace(ws)
                    openWorkspace(ws)
                    postBanner("Created ${ws.name}")
                }
                .onFailure { postBanner("Create failed: ${it.message}") }
        }
    }

    fun importSafWorkspace(treeUri: Uri) {
        viewModelScope.launch {
            workspaceManager.registerSafWorkspace(treeUri)
                .onSuccess { ws ->
                    workspaceDao.upsertWorkspace(ws)
                    openWorkspace(ws)
                    postBanner("Opened SAF directory: ${ws.name}")
                }
                .onFailure { postBanner("SAF error: ${it.message}") }
        }
    }

    fun openWorkspace(workspace: WorkspaceEntity) {
        viewModelScope.launch {
            val updated = workspace.copy(lastOpenedAt = System.currentTimeMillis())
            workspaceDao.upsertWorkspace(updated)
            _activeWorkspace.value = updated
            _openTabs.value = emptyList()
            _activeTabId.value = null
            _splitTabId.value = null
            _isSplitMode.value = false
            refreshFileTree()
            refreshGitStatus()

            // Restore previously open tabs for this workspace
            val savedTabs = workspaceDao.getTabsForWorkspace(updated.id)
            if (savedTabs.isNotEmpty()) {
                val loaded = mutableListOf<EditorTab>()
                for (tabEntity in savedTabs) {
                    val content = workspaceManager.readFileText(tabEntity.pathOrUri, tabEntity.isSaf).getOrNull() ?: continue
                    loaded.add(
                        EditorTab(
                            id = tabEntity.id,
                            workspaceId = updated.id,
                            displayName = tabEntity.displayName,
                            pathOrUri = tabEntity.pathOrUri,
                            relativePath = tabEntity.relativePath,
                            isSaf = tabEntity.isSaf,
                            language = LanguageRegistry.detectLanguage(tabEntity.displayName),
                            content = content,
                            savedContent = content,
                            cursorOffset = tabEntity.cursorOffset.coerceIn(0, content.length),
                        )
                    )
                }
                if (loaded.isNotEmpty()) {
                    _openTabs.value = loaded
                    val targetId = loaded.firstOrNull { it.pathOrUri == updated.activeFilePath }?.id ?: loaded.first().id
                    _activeTabId.value = targetId
                    analyzeTab(loaded.first { it.id == targetId })
                }
            }
        }
    }

    fun deleteWorkspace(workspace: WorkspaceEntity) {
        viewModelScope.launch {
            workspaceDao.clearTabsForWorkspace(workspace.id)
            workspaceDao.deleteWorkspace(workspace.id)
            if (_activeWorkspace.value?.id == workspace.id) {
                _activeWorkspace.value = null
                _fileTree.value = emptyList()
                _openTabs.value = emptyList()
                _activeTabId.value = null
            }
        }
    }

    fun refreshFileTree() {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            _isLoadingTree.value = true
            workspaceManager.loadFileTree(ws)
                .onSuccess { _fileTree.value = it }
                .onFailure { postBanner(it.message ?: "Failed to load directory") }
            _isLoadingTree.value = false
        }
    }

    fun createFileOrFolder(parentDirPathOrUri: String?, name: String, isDirectory: Boolean) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            workspaceManager.createFile(ws, parentDirPathOrUri, name, isDirectory)
                .onSuccess { node ->
                    refreshFileTree()
                    refreshGitStatus()
                    if (!node.isDirectory) openFile(node)
                }
                .onFailure { postBanner(it.message ?: "Failed to create item") }
        }
    }

    fun renameNode(node: FileNode, newName: String) {
        viewModelScope.launch {
            workspaceManager.renameNode(node, newName)
                .onSuccess {
                    refreshFileTree()
                    refreshGitStatus()
                }
                .onFailure { postBanner(it.message ?: "Rename failed") }
        }
    }

    fun deleteNode(node: FileNode) {
        viewModelScope.launch {
            workspaceManager.deleteNode(node)
                .onSuccess {
                    _openTabs.update { tabs -> tabs.filterNot { it.pathOrUri == node.pathOrUri } }
                    if (_activeTabId.value != null && _openTabs.value.none { it.id == _activeTabId.value }) {
                        _activeTabId.value = _openTabs.value.lastOrNull()?.id
                    }
                    refreshFileTree()
                    refreshGitStatus()
                }
                .onFailure { postBanner(it.message ?: "Delete failed") }
        }
    }

    fun openFile(node: FileNode, targetLine: Int? = null) {
        if (node.isDirectory) return
        val existing = _openTabs.value.firstOrNull { it.pathOrUri == node.pathOrUri }
        if (existing != null) {
            _activeTabId.value = existing.id
            analyzeTab(existing)
            if (targetLine != null) _jumpToLineRequest.value = existing.id to targetLine
            persistTabsAsync()
            return
        }

        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            workspaceManager.readFileText(node.pathOrUri, node.isSaf)
                .onSuccess { content ->
                    val tab = EditorTab(
                        id = UUID.randomUUID().toString(),
                        workspaceId = ws.id,
                        displayName = node.name,
                        pathOrUri = node.pathOrUri,
                        relativePath = node.relativePath,
                        isSaf = node.isSaf,
                        language = LanguageRegistry.detectLanguage(node.name),
                        content = content,
                        savedContent = content,
                    )
                    _openTabs.update { it + tab }
                    _activeTabId.value = tab.id
                    analyzeTab(tab)
                    if (targetLine != null) _jumpToLineRequest.value = tab.id to targetLine
                    persistTabsAsync()
                }
                .onFailure { postBanner("Cannot open ${node.name}: ${it.message}") }
        }
    }

    fun consumeJumpToLine() {
        _jumpToLineRequest.value = null
    }

    fun selectTab(tabId: String) {
        _activeTabId.value = tabId
        _openTabs.value.firstOrNull { it.id == tabId }?.let { analyzeTab(it) }
        persistTabsAsync()
    }

    fun closeTab(tabId: String) {
        _openTabs.update { tabs -> tabs.filterNot { it.id == tabId } }
        undoStacks.remove(tabId)
        redoStacks.remove(tabId)
        if (_activeTabId.value == tabId) {
            _activeTabId.value = _openTabs.value.lastOrNull()?.id
        }
        if (_splitTabId.value == tabId) {
            _splitTabId.value = _openTabs.value.firstOrNull { it.id != _activeTabId.value }?.id
            if (_splitTabId.value == null) _isSplitMode.value = false
        }
        _openTabs.value.firstOrNull { it.id == _activeTabId.value }?.let { analyzeTab(it) }
        persistTabsAsync()
    }

    fun toggleSplitMode() {
        if (!_isSplitMode.value) {
            val activeId = _activeTabId.value
            val secondary = _openTabs.value.firstOrNull { it.id != activeId }?.id ?: activeId
            if (secondary != null) {
                _splitTabId.value = secondary
                _isSplitMode.value = true
            } else {
                postBanner("Open a file first to use split editor")
            }
        } else {
            _isSplitMode.value = false
        }
    }

    fun setSplitTab(tabId: String) {
        _splitTabId.value = tabId
    }

    fun updateTabContent(tabId: String, newText: String, newCursorOffset: Int, recordUndo: Boolean = true) {
        val currentTab = _openTabs.value.firstOrNull { it.id == tabId } ?: return
        var finalText = newText
        var finalCursor = newCursorOffset.coerceIn(0, newText.length)

        if (recordUndo && newText != currentTab.content) {
            val stack = undoStacks.getOrPut(tabId) { ArrayDeque() }
            val top = stack.lastOrNull()
            if (top == null || top.content != currentTab.content) {
                stack.addLast(UndoSnapshot(currentTab.content, currentTab.cursorOffset))
                if (stack.size > 80) stack.removeFirst()
            }
            redoStacks[tabId]?.clear()

            // Auto-indentation on single newline
            val prefs = preferences.value
            val indented = SyntaxHighlighter.applyAutoIndent(currentTab.content, newText, prefs.tabSize, prefs.useSpaces)
            if (indented != null) {
                finalText = indented.first
                finalCursor = indented.second
            } else if (isPluginEnabled(PluginId.AUTO_CLOSE_PAIRS)) {
                PluginEngine.tryAutoClosePair(currentTab.content, newText, newCursorOffset)?.let { (paired, cursor) ->
                    finalText = paired
                    finalCursor = cursor
                }
            }
        }

        val updatedTab = currentTab.copy(content = finalText, cursorOffset = finalCursor)
        _openTabs.update { list -> list.map { if (it.id == tabId) updatedTab else it } }

        if (tabId == _activeTabId.value) {
            scheduleAnalysis(updatedTab)
        }
        if (preferences.value.autoSave && updatedTab.isDirty) {
            scheduleAutoSave(tabId)
        }
    }

    fun undo(tabId: String) {
        val stack = undoStacks[tabId] ?: return
        val snap = stack.removeLastOrNull() ?: return
        val current = _openTabs.value.firstOrNull { it.id == tabId } ?: return
        redoStacks.getOrPut(tabId) { ArrayDeque() }.addLast(UndoSnapshot(current.content, current.cursorOffset))
        updateTabContent(tabId, snap.content, snap.cursorOffset, recordUndo = false)
    }

    fun redo(tabId: String) {
        val stack = redoStacks[tabId] ?: return
        val snap = stack.removeLastOrNull() ?: return
        val current = _openTabs.value.firstOrNull { it.id == tabId } ?: return
        undoStacks.getOrPut(tabId) { ArrayDeque() }.addLast(UndoSnapshot(current.content, current.cursorOffset))
        updateTabContent(tabId, snap.content, snap.cursorOffset, recordUndo = false)
    }

    fun canUndo(tabId: String): Boolean = undoStacks[tabId]?.isNotEmpty() == true
    fun canRedo(tabId: String): Boolean = redoStacks[tabId]?.isNotEmpty() == true

    fun toggleFold(tabId: String, startLine: Int) {
        _openTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.id != tabId) tab
                else {
                    val nextSet = if (startLine in tab.foldCollapsedStartLines) {
                        tab.foldCollapsedStartLines - startLine
                    } else {
                        tab.foldCollapsedStartLines + startLine
                    }
                    tab.copy(foldCollapsedStartLines = nextSet)
                }
            }
        }
    }

    fun insertCompletion(tabId: String, item: CompletionItem) {
        val tab = _openTabs.value.firstOrNull { it.id == tabId } ?: return
        val safeCursor = tab.cursorOffset.coerceIn(0, tab.content.length)
        var start = safeCursor
        while (start > 0 && (tab.content[start - 1].isLetterOrDigit() || tab.content[start - 1] == '_')) {
            start--
        }
        val nextText = tab.content.substring(0, start) + item.insertText + tab.content.substring(safeCursor)
        val nextCursor = start + item.insertText.length
        _completions.value = emptyList()
        updateTabContent(tabId, nextText, nextCursor)
    }

    fun dismissCompletions() {
        _completions.value = emptyList()
    }

    fun saveTab(tabId: String) {
        val tab = _openTabs.value.firstOrNull { it.id == tabId } ?: return
        val contentToWrite = if (isPluginEnabled(PluginId.WHITESPACE_TRIMMER)) {
            PluginEngine.trimTrailingWhitespace(tab.content)
        } else {
            tab.content
        }
        viewModelScope.launch {
            workspaceManager.writeFileText(tab.pathOrUri, tab.isSaf, contentToWrite)
                .onSuccess {
                    _openTabs.update { list ->
                        list.map {
                            if (it.id == tabId) it.copy(
                                content = contentToWrite,
                                savedContent = contentToWrite,
                                cursorOffset = it.cursorOffset.coerceAtMost(contentToWrite.length),
                            ) else it
                        }
                    }
                    refreshGitStatus()
                }
                .onFailure { postBanner("Save failed: ${it.message}") }
        }
    }

    fun saveAllTabs() {
        _openTabs.value.filter { it.isDirty }.forEach { saveTab(it.id) }
        postBanner("Saved workspace files")
    }

    fun formatActiveFile() {
        val tab = activeTab.value ?: return
        val prefs = preferences.value
        CodeIntelligenceEngine.formatCode(tab.content, tab.language, prefs.tabSize, prefs.useSpaces)
            .onSuccess { formatted ->
                updateTabContent(tab.id, formatted, tab.cursorOffset.coerceAtMost(formatted.length))
                postBanner("Formatted ${tab.displayName}")
            }
            .onFailure { postBanner("Format error: ${it.message}") }
    }

    fun replaceInActiveTab(find: String, replace: String, caseSensitive: Boolean, useRegex: Boolean, replaceAll: Boolean) {
        val tab = activeTab.value ?: return
        if (find.isEmpty()) return
        val updated = runCatching {
            if (useRegex) {
                val regex = Regex(find, if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE))
                if (replaceAll) regex.replace(tab.content, replace) else regex.replaceFirst(tab.content, replace)
            } else {
                if (replaceAll) {
                    tab.content.replace(find, replace, ignoreCase = !caseSensitive)
                } else {
                    val idx = tab.content.indexOf(find, ignoreCase = !caseSensitive)
                    if (idx >= 0) tab.content.replaceRange(idx, idx + find.length, replace) else tab.content
                }
            }
        }.getOrElse {
            postBanner("Invalid search pattern: ${it.message}")
            return
        }
        updateTabContent(tab.id, updated, tab.cursorOffset.coerceAtMost(updated.length))
    }

    fun jumpToLine(line: Int) {
        val tab = activeTab.value ?: return
        _jumpToLineRequest.value = tab.id to line.coerceAtLeast(1)
    }

    fun runProjectSearch(query: String, caseSensitive: Boolean, useRegex: Boolean) {
        viewModelScope.launch {
            _isSearchingProject.value = true
            _projectSearchHits.value = workspaceManager.searchInWorkspace(_fileTree.value, query, caseSensitive, useRegex)
            _isSearchingProject.value = false
        }
    }

    fun runActiveCheckOrShell() {
        val tab = activeTab.value
        val ws = _activeWorkspace.value
        if (tab == null) {
            postBanner("Open a file to run checks")
            return
        }
        saveTab(tab.id)
        val diag = CodeIntelligenceEngine.analyzeDiagnostics(tab.content, tab.language)
        _diagnostics.value = diag
        val summary = buildList {
            add("Check: ${tab.displayName} (${tab.language.displayName})")
            add("Diagnostics: ${diag.count { it.severity.name == "ERROR" }} errors, ${diag.count { it.severity.name == "WARNING" }} warnings")
            if (tab.language == LanguageId.SHELL && !tab.isSaf && ws != null && !ws.isSafTree) {
                add("Executing ${tab.displayName} in /system/bin/sh...")
            } else if (tab.language != LanguageId.JSON && tab.language != LanguageId.SHELL) {
                add("Note: External compiler/runtime for ${tab.language.displayName} is inspected in Toolchain tab. MonoCodes never simulates execution.")
            }
            diag.forEach { d ->
                add("[${d.severity.name}] Line ${d.line}:${d.column} — ${d.message} (${d.source})")
            }
        }
        _buildOutputLines.value = summary
        if (tab.language == LanguageId.SHELL && !tab.isSaf) {
            toggleBottomPanel(BottomPanelTab.TERMINAL)
            val sessionId = terminalManager.activeSessionId.value
                ?: terminalManager.createSession(ws?.takeIf { !it.isSafTree }?.pathOrUri)
            terminalManager.sendCommand(sessionId, "sh \"${tab.pathOrUri}\"")
        } else {
            toggleBottomPanel(BottomPanelTab.OUTPUT)
        }
    }

    fun refreshRuntimes() {
        viewModelScope.launch {
            _runtimes.value = terminalManager.inspectInstalledRuntimes()
        }
    }

    fun refreshGitStatus() {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            _gitState.value = _gitState.value.copy(isBusy = true, lastError = null)
            _gitState.value = gitEngine.inspectRepository(ws.pathOrUri, ws.isSafTree)
        }
    }

    fun initGitRepository() {
        val ws = _activeWorkspace.value ?: return
        if (ws.isSafTree) return
        viewModelScope.launch {
            gitEngine.initRepository(ws.pathOrUri)
                .onSuccess {
                    refreshGitStatus()
                    postBanner("Initialized Git repository")
                }
                .onFailure { postBanner("Git init failed: ${it.message}") }
        }
    }

    fun stageGitFile(path: String) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.stageFile(ws.pathOrUri, path)
                .onSuccess { refreshGitStatus() }
                .onFailure { postBanner("Stage failed: ${it.message}") }
        }
    }

    fun stageAllGitFiles() {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.stageAll(ws.pathOrUri)
                .onSuccess { refreshGitStatus() }
                .onFailure { postBanner("Stage all failed: ${it.message}") }
        }
    }

    fun unstageGitFile(path: String) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.unstageFile(ws.pathOrUri, path)
                .onSuccess { refreshGitStatus() }
                .onFailure { postBanner("Unstage failed: ${it.message}") }
        }
    }

    fun commitGit(message: String) {
        val ws = _activeWorkspace.value ?: return
        val prefs = preferences.value
        viewModelScope.launch {
            gitEngine.commit(ws.pathOrUri, message, prefs.gitAuthorName, prefs.gitAuthorEmail)
                .onSuccess {
                    refreshGitStatus()
                    postBanner("Committed changes")
                }
                .onFailure { postBanner("Commit failed: ${it.message}") }
        }
    }

    fun createGitBranch(name: String) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.createAndCheckoutBranch(ws.pathOrUri, name)
                .onSuccess {
                    refreshGitStatus()
                    postBanner("Switched to new branch $name")
                }
                .onFailure { postBanner("Branch failed: ${it.message}") }
        }
    }

    fun checkoutGitBranch(name: String) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.checkoutBranch(ws.pathOrUri, name)
                .onSuccess {
                    refreshGitStatus()
                    refreshFileTree()
                    postBanner("Checked out $name")
                }
                .onFailure { postBanner("Checkout failed: ${it.message}") }
        }
    }

    fun mergeGitBranch(name: String) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.mergeBranch(ws.pathOrUri, name)
                .onSuccess { msg ->
                    refreshGitStatus()
                    refreshFileTree()
                    postBanner(msg)
                }
                .onFailure { postBanner("Merge failed: ${it.message}") }
        }
    }

    fun openGitDiff(path: String?) {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.getDiffLines(ws.pathOrUri, path)
                .onSuccess { lines ->
                    _diffTargetTitle.value = path ?: "Working Tree Diff"
                    _gitDiffLines.value = lines
                }
                .onFailure { postBanner("Diff error: ${it.message}") }
        }
    }

    fun closeGitDiff() {
        _diffTargetTitle.value = null
        _gitDiffLines.value = emptyList()
    }

    fun saveGitCredential(host: String, username: String, token: String) {
        viewModelScope.launch {
            runCatching { gitEngine.saveCredential(host, username, token) }
                .onSuccess { postBanner("Saved encrypted credential for $host") }
                .onFailure { postBanner("Keystore error: ${it.message}") }
        }
    }

    fun cloneGitRepository(remoteUrl: String, folderName: String) {
        viewModelScope.launch {
            workspaceManager.createLocalProject(folderName, ProjectTemplateId.BLANK)
                .onSuccess { ws ->
                    val target = File(ws.pathOrUri).apply { deleteRecursively(); mkdirs() }
                    gitEngine.cloneRepository(remoteUrl, target)
                        .onSuccess {
                            workspaceDao.upsertWorkspace(ws)
                            openWorkspace(ws)
                            postBanner("Cloned repository into ${ws.name}")
                        }
                        .onFailure { err ->
                            target.deleteRecursively()
                            postBanner("Clone failed: ${err.message}")
                        }
                }
        }
    }

    fun pullGitRemote() {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.pull(ws.pathOrUri)
                .onSuccess {
                    refreshGitStatus()
                    refreshFileTree()
                    postBanner(it)
                }
                .onFailure { postBanner("Pull failed: ${it.message}") }
        }
    }

    fun pushGitRemote() {
        val ws = _activeWorkspace.value ?: return
        viewModelScope.launch {
            gitEngine.push(ws.pathOrUri)
                .onSuccess { postBanner(it) }
                .onFailure { postBanner("Push failed: ${it.message}") }
        }
    }

    fun previewExtensionManifest(uri: Uri) {
        viewModelScope.launch {
            extensionManager.parseExtensionManifest(uri)
                .onSuccess { _pendingExtension.value = it }
                .onFailure { postBanner("Invalid extension manifest: ${it.message}") }
        }
    }

    fun confirmInstallPendingExtension() {
        val entity = _pendingExtension.value ?: return
        _pendingExtension.value = null
        viewModelScope.launch {
            extensionManager.installExtension(entity)
            postBanner("Installed ${entity.name}")
        }
    }

    fun cancelPendingExtension() {
        _pendingExtension.value = null
    }

    fun toggleExtension(id: String, enabled: Boolean) {
        viewModelScope.launch {
            extensionManager.setExtensionEnabled(id, enabled)
        }
    }

    fun removeCustomExtension(id: String) {
        viewModelScope.launch {
            extensionManager.removeCustomExtension(id)
        }
    }

    fun updatePreferences(transform: (EditorPreferences) -> EditorPreferences) {
        val next = transform(preferences.value)
        viewModelScope.launch {
            settingsDao.upsertSettings(
                IdeSettingsEntity(
                    id = 1,
                    fontSizeSp = next.fontSizeSp,
                    tabSize = next.tabSize,
                    useSpaces = next.useSpaces,
                    wordWrap = next.wordWrap,
                    showMinimap = next.showMinimap,
                    showLineNumbers = next.showLineNumbers,
                    autoSave = next.autoSave,
                    activePaletteId = next.activePaletteId,
                    gitAuthorName = next.gitAuthorName,
                    gitAuthorEmail = next.gitAuthorEmail,
                )
            )
        }
    }

    fun isPluginEnabled(pluginId: PluginId): Boolean =
        plugins.value.firstOrNull { it.id == pluginId.rawId }?.isEnabled == true

    fun togglePlugin(id: String, enabled: Boolean) {
        viewModelScope.launch {
            pluginEngine.setEnabled(id, enabled)
            if (id == PluginId.MARKDOWN_PREVIEW.rawId && !enabled) {
                _isMarkdownPreviewOpen.value = false
            }
        }
    }

    fun toggleCommentOnActiveTab() {
        val tab = activeTab.value ?: return
        val (updated, cursor) = PluginEngine.toggleLineComment(tab.content, tab.cursorOffset, tab.language)
        updateTabContent(tab.id, updated, cursor)
    }

    fun duplicateLineOnActiveTab() {
        val tab = activeTab.value ?: return
        val (updated, cursor) = PluginEngine.duplicateLine(tab.content, tab.cursorOffset)
        updateTabContent(tab.id, updated, cursor)
    }

    fun moveLineOnActiveTab(moveUp: Boolean) {
        val tab = activeTab.value ?: return
        val (updated, cursor) = PluginEngine.moveLine(tab.content, tab.cursorOffset, moveUp)
        updateTabContent(tab.id, updated, cursor)
    }

    fun deleteLineOnActiveTab() {
        val tab = activeTab.value ?: return
        val (updated, cursor) = PluginEngine.deleteLine(tab.content, tab.cursorOffset)
        updateTabContent(tab.id, updated, cursor)
    }

    fun minifyActiveJson() {
        val tab = activeTab.value ?: return
        PluginEngine.minifyJson(tab.content)
            .onSuccess { minified ->
                updateTabContent(tab.id, minified, tab.cursorOffset.coerceAtMost(minified.length))
                postBanner("Minified JSON")
            }
            .onFailure { postBanner("JSON minify failed: ${it.message}") }
    }

    fun sortActiveJsonKeys() {
        val tab = activeTab.value ?: return
        PluginEngine.sortJsonKeys(tab.content, preferences.value.tabSize)
            .onSuccess { sorted ->
                updateTabContent(tab.id, sorted, tab.cursorOffset.coerceAtMost(sorted.length))
                postBanner("Sorted JSON keys A-Z")
            }
            .onFailure { postBanner("JSON sort failed: ${it.message}") }
    }

    fun scanWorkspaceTodos() {
        viewModelScope.launch {
            _isScanningTodos.value = true
            _todoHits.value = PluginEngine.scanTodosInFiles(_fileTree.value) { node ->
                workspaceManager.readFileText(node.pathOrUri, node.isSaf).getOrNull()
            }
            _isScanningTodos.value = false
        }
    }

    fun insertGeneratedData(kind: DataGenKind) {
        val tab = activeTab.value ?: return
        val generated = PluginEngine.generateData(kind)
        val safeCursor = tab.cursorOffset.coerceIn(0, tab.content.length)
        val updated = tab.content.substring(0, safeCursor) + generated + tab.content.substring(safeCursor)
        updateTabContent(tab.id, updated, safeCursor + generated.length)
        postBanner("Inserted ${kind.label}")
    }

    fun transformCaseOnActiveTab(mode: CaseTransformMode) {
        val tab = activeTab.value ?: return
        val (updated, cursor) = PluginEngine.transformCaseAtCursor(tab.content, tab.cursorOffset, mode)
        updateTabContent(tab.id, updated, cursor)
        postBanner("Applied ${mode.label}")
    }

    fun toggleMarkdownPreview() {
        if (!isPluginEnabled(PluginId.MARKDOWN_PREVIEW)) {
            postBanner("Enable Markdown Live Preview plug-in first")
            return
        }
        _isMarkdownPreviewOpen.value = !_isMarkdownPreviewOpen.value
    }

    fun overrideActiveTabLanguage(language: LanguageId) {
        val tab = activeTab.value ?: return
        val updated = tab.copy(language = language)
        _openTabs.update { tabs -> tabs.map { if (it.id == tab.id) updated else it } }
        analyzeTab(updated)
        postBanner("Language mode: ${language.displayName}")
    }

    private fun scheduleAutoSave(tabId: String) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(1200)
            saveTab(tabId)
        }
    }

    private fun scheduleAnalysis(tab: EditorTab) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            delay(220)
            analyzeTab(tab)
        }
    }

    private fun analyzeTab(tab: EditorTab) {
        _diagnostics.value = CodeIntelligenceEngine.analyzeDiagnostics(tab.content, tab.language)
        _symbols.value = CodeIntelligenceEngine.extractSymbols(tab.content, tab.language)
        _foldRegions.value = SyntaxHighlighter.computeFoldRegions(tab.content, tab.language)
        _colorHits.value = if (isPluginEnabled(PluginId.COLOR_REGEX_INSPECTOR)) {
            PluginEngine.extractColorLiterals(tab.content)
        } else {
            emptyList()
        }
        val extSnippets = extensions.value.filter { it.isEnabled }.flatMap { it.snippets }
        _completions.value = CodeIntelligenceEngine.getCompletions(
            text = tab.content,
            cursorOffset = tab.cursorOffset,
            language = tab.language,
            extensionSnippets = extSnippets,
        )
    }

    private fun persistTabsAsync() {
        val ws = _activeWorkspace.value ?: return
        val tabs = _openTabs.value
        val activePath = tabs.firstOrNull { it.id == _activeTabId.value }?.pathOrUri
        viewModelScope.launch {
            workspaceDao.upsertWorkspace(ws.copy(activeFilePath = activePath))
            workspaceDao.clearTabsForWorkspace(ws.id)
            workspaceDao.upsertTabs(
                tabs.mapIndexed { idx, tab ->
                    OpenTabEntity(
                        id = tab.id,
                        workspaceId = ws.id,
                        displayName = tab.displayName,
                        pathOrUri = tab.pathOrUri,
                        relativePath = tab.relativePath,
                        isSaf = tab.isSaf,
                        cursorOffset = tab.cursorOffset,
                        sortOrder = idx,
                    )
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        terminalManager.disposeAll()
    }
}
