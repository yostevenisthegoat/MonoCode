package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.ActivityDestination
import com.example.domain.model.BottomPanelTab
import com.example.domain.model.DataGenKind
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.FileNode
import com.example.domain.model.LanguageId
import com.example.domain.model.PluginId
import com.example.ui.components.CodeEditorSurface
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.CommandPaletteEntry
import com.example.ui.components.CreateProjectDialog
import com.example.ui.components.DiagnosticsAndOutlineSidebar
import com.example.ui.components.EditorBreadcrumbsBar
import com.example.ui.components.EditorTabStrip
import com.example.ui.components.EmptyWorkspaceHero
import com.example.ui.components.ExplorerSidebar
import com.example.ui.components.ExtensionPermissionDialog
import com.example.ui.components.ExtensionsSidebar
import com.example.ui.components.FindReplaceBar
import com.example.ui.components.GitDiffDialog
import com.example.ui.components.GitSidebar
import com.example.ui.components.LanguageModeDialog
import com.example.ui.components.MarkdownPreviewPane
import com.example.ui.components.PluginEditorRibbon
import com.example.ui.components.PluginsSidebar
import com.example.ui.components.ProjectSearchSidebar
import com.example.ui.components.QuickOpenFileDialog
import com.example.ui.components.RuntimeInspectorSidebar
import com.example.ui.components.SettingsAndLicensesSidebar
import com.example.ui.components.TextPromptDialog
import com.example.ui.components.WorkbenchBottomPanel
import com.example.ui.theme.BundledPalettes
import com.example.ui.theme.LocalMonoPalette
import com.example.ui.theme.MonoCodesTheme
import com.example.ui.theme.MonoVoidPalette
import com.example.ui.viewmodel.IdeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MonoIdeScreen(viewModel: IdeViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val palette = remember(preferences.activePaletteId) {
        BundledPalettes.firstOrNull { it.id == preferences.activePaletteId } ?: MonoVoidPalette
    }

    MonoCodesTheme(palette = palette) {
        MonoIdeWorkbench(viewModel = viewModel)
    }
}

@Composable
private fun MonoIdeWorkbench(viewModel: IdeViewModel) {
    val palette = LocalMonoPalette.current
    val scope = rememberCoroutineScope()

    val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
    val activeWorkspace by viewModel.activeWorkspace.collectAsStateWithLifecycle()
    val fileTree by viewModel.fileTree.collectAsStateWithLifecycle()
    val isLoadingTree by viewModel.isLoadingTree.collectAsStateWithLifecycle()
    val openTabs by viewModel.openTabs.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val splitTab by viewModel.splitTab.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val isSplitMode by viewModel.isSplitMode.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val symbols by viewModel.symbols.collectAsStateWithLifecycle()
    val foldRegions by viewModel.foldRegions.collectAsStateWithLifecycle()
    val completions by viewModel.completions.collectAsStateWithLifecycle()
    val searchHits by viewModel.projectSearchHits.collectAsStateWithLifecycle()
    val isSearchingProject by viewModel.isSearchingProject.collectAsStateWithLifecycle()
    val gitState by viewModel.gitState.collectAsStateWithLifecycle()
    val gitDiffLines by viewModel.gitDiffLines.collectAsStateWithLifecycle()
    val diffTitle by viewModel.diffTargetTitle.collectAsStateWithLifecycle()
    val runtimes by viewModel.runtimes.collectAsStateWithLifecycle()
    val buildOutput by viewModel.buildOutputLines.collectAsStateWithLifecycle()
    val extensions by viewModel.extensions.collectAsStateWithLifecycle()
    val pendingExtension by viewModel.pendingExtension.collectAsStateWithLifecycle()
    val plugins by viewModel.plugins.collectAsStateWithLifecycle()
    val enabledPluginIds = remember(plugins) { plugins.filter { it.isEnabled }.map { it.id }.toSet() }
    val todoHits by viewModel.todoHits.collectAsStateWithLifecycle()
    val isScanningTodos by viewModel.isScanningTodos.collectAsStateWithLifecycle()
    val colorHits by viewModel.colorHits.collectAsStateWithLifecycle()
    val isMarkdownPreviewOpen by viewModel.isMarkdownPreviewOpen.collectAsStateWithLifecycle()
    val flatWorkspaceFiles by viewModel.flatWorkspaceFiles.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val activeDestination by viewModel.activeDestination.collectAsStateWithLifecycle()
    val activeBottomTab by viewModel.activeBottomTab.collectAsStateWithLifecycle()
    val isSidebarOpen by viewModel.isSidebarOpen.collectAsStateWithLifecycle()
    val isBottomPanelOpen by viewModel.isBottomPanelOpen.collectAsStateWithLifecycle()
    val showFindReplace by viewModel.showFindReplace.collectAsStateWithLifecycle()
    val jumpRequest by viewModel.jumpToLineRequest.collectAsStateWithLifecycle()

    val terminalSessions by viewModel.terminalManager.sessions.collectAsStateWithLifecycle()
    val activeTerminalId by viewModel.terminalManager.activeSessionId.collectAsStateWithLifecycle()

    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showQuickOpen by remember { mutableStateOf(false) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showLanguageModeDialog by remember { mutableStateOf(false) }
    var newFileParentDir by remember { mutableStateOf<Pair<Boolean, String?>?>(null) } // isDirectory to parentPath
    var renameTarget by remember { mutableStateOf<FileNode?>(null) }

    // Android SAF Folder Picker (zero-permission)
    val safTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.importSafWorkspace(uri)
    }

    // Extension Manifest Picker (.monoext.json / .json)
    val extensionFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.previewExtensionManifest(uri)
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200)
            viewModel.dismissBanner()
        }
    }

    val commandEntries = remember(activeTab, activeWorkspace) {
        listOf(
            CommandPaletteEntry("Quick Open File...", "Ctrl+P", "Workspace") { showQuickOpen = true },
            CommandPaletteEntry("New Project from Template", "", "Workspace") { showCreateProjectDialog = true },
            CommandPaletteEntry("Open External Folder (SAF)", "", "Workspace") { safTreeLauncher.launch(null) },
            CommandPaletteEntry("New File in Workspace", "", "File") {
                if (activeWorkspace != null) newFileParentDir = false to null
            },
            CommandPaletteEntry("New Folder in Workspace", "", "File") {
                if (activeWorkspace != null) newFileParentDir = true to null
            },
            CommandPaletteEntry("Save Active File", "Ctrl+S", "File") {
                activeTabId?.let { viewModel.saveTab(it) }
            },
            CommandPaletteEntry("Save All Files", "", "File") { viewModel.saveAllTabs() },
            CommandPaletteEntry("Format Active Document", "", "Editor") { viewModel.formatActiveFile() },
            CommandPaletteEntry("Toggle Line Comment", "Ctrl+/", "Plug-ins") { viewModel.toggleCommentOnActiveTab() },
            CommandPaletteEntry("Duplicate Current Line", "Ctrl+D", "Plug-ins") { viewModel.duplicateLineOnActiveTab() },
            CommandPaletteEntry("Toggle Markdown Live Preview", "", "Plug-ins") { viewModel.toggleMarkdownPreview() },
            CommandPaletteEntry("Change Language Mode...", "", "Editor") {
                if (activeTab != null) showLanguageModeDialog = true
            },
            CommandPaletteEntry("Find & Replace", "Ctrl+F", "Editor") { viewModel.toggleFindReplace() },
            CommandPaletteEntry("Go to Line...", "Ctrl+G", "Editor") { showGoToLineDialog = true },
            CommandPaletteEntry("Toggle Split Editor", "", "Editor") { viewModel.toggleSplitMode() },
            CommandPaletteEntry("Toggle Integrated Terminal", "Ctrl+`", "Terminal") { viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL) },
            CommandPaletteEntry("Run File Check / Shell", "", "Build") { viewModel.runActiveCheckOrShell() },
            CommandPaletteEntry("Git: Refresh Status", "", "Git") { viewModel.refreshGitStatus() },
            CommandPaletteEntry("Open Coding Plug-ins (10)", "", "Plug-ins") {
                viewModel.selectDestination(ActivityDestination.PLUGINS)
                viewModel.setSidebarOpen(true)
            },
            CommandPaletteEntry("Open Extensions Marketplace", "", "Extensions") {
                viewModel.selectDestination(ActivityDestination.EXTENSIONS)
                viewModel.setSidebarOpen(true)
            },
            CommandPaletteEntry("Open Settings & Licenses", "", "Preferences") {
                viewModel.selectDestination(ActivityDestination.SETTINGS)
                viewModel.setSidebarOpen(true)
            },
        )
    }

    val keyHandlerModifier = Modifier.onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
            when (event.key) {
                Key.S -> {
                    activeTabId?.let { viewModel.saveTab(it) }
                    true
                }
                Key.P -> {
                    if (event.isShiftPressed) showCommandPalette = true
                    else showQuickOpen = true
                    true
                }
                Key.Slash -> {
                    if (viewModel.isPluginEnabled(PluginId.COMMENT_TOGGLE)) {
                        viewModel.toggleCommentOnActiveTab()
                    }
                    true
                }
                Key.D -> {
                    if (viewModel.isPluginEnabled(PluginId.LINE_OPERATIONS)) {
                        viewModel.duplicateLineOnActiveTab()
                    }
                    true
                }
                Key.F -> {
                    viewModel.toggleFindReplace()
                    true
                }
                Key.G -> {
                    showGoToLineDialog = true
                    true
                }
                Key.B -> {
                    viewModel.setSidebarOpen(!isSidebarOpen)
                    true
                }
                Key.Grave -> {
                    viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL)
                    true
                }
                Key.Z -> {
                    activeTabId?.let {
                        if (event.isShiftPressed) viewModel.redo(it) else viewModel.undo(it)
                    }
                    true
                }
                Key.Y -> {
                    activeTabId?.let { viewModel.redo(it) }
                    true
                }
                else -> false
            }
        } else {
            false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.voidBackground)
            .statusBarsPadding()
            .imePadding()
            .then(keyHandlerModifier),
    ) {
        val isWideLayout = maxWidth >= 720.dp
        val density = LocalDensity.current
        var sidebarWidthDp by remember { mutableStateOf(276.dp) }
        var bottomHeightDp by remember { mutableStateOf(220.dp) }

        val sidebarContent: @Composable () -> Unit = {
            when (activeDestination) {
                ActivityDestination.EXPLORER -> ExplorerSidebar(
                    workspaces = workspaces,
                    activeWorkspace = activeWorkspace,
                    fileTree = fileTree,
                    isLoading = isLoadingTree,
                    activeFilePath = activeTab?.pathOrUri,
                    onSelectWorkspace = viewModel::openWorkspace,
                    onDeleteWorkspace = viewModel::deleteWorkspace,
                    onNewProjectClick = { showCreateProjectDialog = true },
                    onOpenSafClick = { safTreeLauncher.launch(null) },
                    onRefreshTree = viewModel::refreshFileTree,
                    onOpenFile = { node -> viewModel.openFile(node) },
                    onCreateFile = { parent -> newFileParentDir = false to parent },
                    onCreateFolder = { parent -> newFileParentDir = true to parent },
                    onRenameNode = { node -> renameTarget = node },
                    onDeleteNode = viewModel::deleteNode,
                )
                ActivityDestination.SEARCH -> ProjectSearchSidebar(
                    hits = searchHits,
                    isSearching = isSearchingProject,
                    onRunSearch = viewModel::runProjectSearch,
                    onOpenHit = { hit -> viewModel.openFile(hit.fileNode, hit.lineNumber) },
                )
                ActivityDestination.GIT -> GitSidebar(
                    gitState = gitState,
                    hasWorkspace = activeWorkspace != null,
                    onRefresh = viewModel::refreshGitStatus,
                    onInitGit = viewModel::initGitRepository,
                    onStageFile = viewModel::stageGitFile,
                    onStageAll = viewModel::stageAllGitFiles,
                    onUnstageFile = viewModel::unstageGitFile,
                    onCommit = viewModel::commitGit,
                    onViewDiff = viewModel::openGitDiff,
                    onCheckoutBranch = viewModel::checkoutGitBranch,
                    onCreateBranch = viewModel::createGitBranch,
                    onMergeBranch = viewModel::mergeGitBranch,
                    onPull = viewModel::pullGitRemote,
                    onPush = viewModel::pushGitRemote,
                    onCloneRepo = viewModel::cloneGitRepository,
                    onSaveCredential = viewModel::saveGitCredential,
                )
                ActivityDestination.OUTLINE -> DiagnosticsAndOutlineSidebar(
                    symbols = symbols,
                    diagnostics = diagnostics,
                    onJumpToLine = viewModel::jumpToLine,
                )
                ActivityDestination.PLUGINS -> PluginsSidebar(
                    plugins = plugins,
                    hasActiveTab = activeTab != null,
                    todoHits = todoHits,
                    isScanningTodos = isScanningTodos,
                    colorHits = colorHits,
                    onTogglePlugin = viewModel::togglePlugin,
                    onToggleComment = viewModel::toggleCommentOnActiveTab,
                    onDuplicateLine = viewModel::duplicateLineOnActiveTab,
                    onMoveLine = viewModel::moveLineOnActiveTab,
                    onDeleteLine = viewModel::deleteLineOnActiveTab,
                    onMinifyJson = viewModel::minifyActiveJson,
                    onSortJsonKeys = viewModel::sortActiveJsonKeys,
                    onScanTodos = viewModel::scanWorkspaceTodos,
                    onOpenTodoHit = { hit -> viewModel.openFile(hit.fileNode, hit.line) },
                    onInsertData = viewModel::insertGeneratedData,
                    onTransformCase = viewModel::transformCaseOnActiveTab,
                    onJumpToLine = viewModel::jumpToLine,
                    onToggleMarkdownPreview = viewModel::toggleMarkdownPreview,
                )
                ActivityDestination.RUNTIME -> RuntimeInspectorSidebar(
                    runtimes = runtimes,
                    onRefresh = viewModel::refreshRuntimes,
                    onRunActiveCheck = viewModel::runActiveCheckOrShell,
                )
                ActivityDestination.EXTENSIONS -> ExtensionsSidebar(
                    extensions = extensions,
                    activePaletteId = preferences.activePaletteId,
                    onImportExtensionClick = { extensionFileLauncher.launch(arrayOf("application/json", "*/*")) },
                    onToggleExtension = viewModel::toggleExtension,
                    onApplyTheme = { palId -> viewModel.updatePreferences { it.copy(activePaletteId = palId) } },
                    onRemoveExtension = viewModel::removeCustomExtension,
                )
                ActivityDestination.SETTINGS -> SettingsAndLicensesSidebar(
                    preferences = preferences,
                    onUpdatePreferences = viewModel::updatePreferences,
                )
            }
        }

        val editorAndBottomColumn: @Composable (Modifier) -> Unit = { containerMod ->
            Column(modifier = containerMod) {
                // Top Workbench Header Bar
                IdeTopHeaderBar(
                    isWideLayout = isWideLayout,
                    workspaceName = activeWorkspace?.name,
                    activeTabTitle = activeTab?.displayName,
                    canUndo = activeTabId?.let { viewModel.canUndo(it) } == true,
                    canRedo = activeTabId?.let { viewModel.canRedo(it) } == true,
                    hasActiveTab = activeTab != null,
                    isBottomPanelOpen = isBottomPanelOpen,
                    onToggleDrawerOrSidebar = {
                        if (isWideLayout) viewModel.setSidebarOpen(!isSidebarOpen)
                        else viewModel.setSidebarOpen(true)
                    },
                    onOpenCommandPalette = { showCommandPalette = true },
                    onUndo = { activeTabId?.let { viewModel.undo(it) } },
                    onRedo = { activeTabId?.let { viewModel.redo(it) } },
                    onSave = { activeTabId?.let { viewModel.saveTab(it) } },
                    onFormat = viewModel::formatActiveFile,
                    onFindReplace = viewModel::toggleFindReplace,
                    onGoToLine = { showGoToLineDialog = true },
                    onToggleSplit = viewModel::toggleSplitMode,
                    onRunCheck = viewModel::runActiveCheckOrShell,
                    onToggleTerminal = { viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL) },
                )
                HorizontalDivider(color = palette.borderSubtle)

                // Tab Strip
                EditorTabStrip(
                    tabs = openTabs,
                    activeTabId = activeTabId,
                    onSelectTab = viewModel::selectTab,
                    onCloseTab = viewModel::closeTab,
                )
                if (openTabs.isNotEmpty()) {
                    HorizontalDivider(color = palette.borderSubtle)
                }

                // Find & Replace Bar
                FindReplaceBar(
                    visible = showFindReplace && activeTab != null,
                    onClose = viewModel::toggleFindReplace,
                    onReplace = viewModel::replaceInActiveTab,
                )

                // VS Code Breadcrumbs & Quick Plug-in Ribbon
                EditorBreadcrumbsBar(
                    workspaceName = activeWorkspace?.name,
                    tab = activeTab,
                    symbols = symbols,
                    onJumpToSymbol = viewModel::jumpToLine,
                    onOpenQuickOpen = { showQuickOpen = true },
                )
                if (activeTab != null) {
                    PluginEditorRibbon(
                        enabledPluginIds = enabledPluginIds,
                        isMarkdownFile = activeTab?.language == LanguageId.MARKDOWN,
                        isJsonFile = activeTab?.language == LanguageId.JSON,
                        isMarkdownPreviewOpen = isMarkdownPreviewOpen,
                        onToggleComment = viewModel::toggleCommentOnActiveTab,
                        onDuplicateLine = viewModel::duplicateLineOnActiveTab,
                        onMoveLine = viewModel::moveLineOnActiveTab,
                        onInsertUuid = { viewModel.insertGeneratedData(DataGenKind.UUID) },
                        onMinifyJson = viewModel::minifyActiveJson,
                        onToggleMarkdownPreview = viewModel::toggleMarkdownPreview,
                        onOpenPluginsPanel = {
                            viewModel.selectDestination(ActivityDestination.PLUGINS)
                            viewModel.setSidebarOpen(true)
                        },
                    )
                }

                // Main Editor Area (Single, Split, or Markdown Live Preview)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val current = activeTab
                    val showMdPreview = current != null &&
                        current.language == LanguageId.MARKDOWN &&
                        isMarkdownPreviewOpen &&
                        PluginId.MARKDOWN_PREVIEW.rawId in enabledPluginIds

                    if (current == null) {
                        EmptyWorkspaceHero(
                            hasActiveWorkspace = activeWorkspace != null,
                            recentWorkspaces = workspaces,
                            onSelectRecentWorkspace = viewModel::openWorkspace,
                            onCreateProject = { showCreateProjectDialog = true },
                            onOpenSafFolder = { safTreeLauncher.launch(null) },
                            onOpenTerminal = { viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL) },
                            onCreateFile = { newFileParentDir = false to null },
                            onOpenPlugins = {
                                viewModel.selectDestination(ActivityDestination.PLUGINS)
                                viewModel.setSidebarOpen(true)
                            },
                            onOpenQuickOpen = { showQuickOpen = true },
                        )
                    } else if (showMdPreview) {
                        if (isWideLayout) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                CodeEditorSurface(
                                    tab = current,
                                    preferences = preferences,
                                    diagnostics = diagnostics,
                                    foldRegions = foldRegions,
                                    completions = completions,
                                    jumpToLine = jumpRequest?.takeIf { it.first == current.id }?.second,
                                    onJumpConsumed = viewModel::consumeJumpToLine,
                                    onContentChanged = { txt, cur -> viewModel.updateTabContent(current.id, txt, cur) },
                                    onToggleFold = { line -> viewModel.toggleFold(current.id, line) },
                                    onInsertCompletion = { item -> viewModel.insertCompletion(current.id, item) },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.borderStrong))
                                MarkdownPreviewPane(
                                    markdownText = current.content,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        } else {
                            MarkdownPreviewPane(
                                markdownText = current.content,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else if (isSplitMode && splitTab != null) {
                        val secondary = splitTab!!
                        if (isWideLayout) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                CodeEditorSurface(
                                    tab = current,
                                    preferences = preferences,
                                    diagnostics = diagnostics,
                                    foldRegions = foldRegions,
                                    completions = completions,
                                    jumpToLine = jumpRequest?.takeIf { it.first == current.id }?.second,
                                    onJumpConsumed = viewModel::consumeJumpToLine,
                                    onContentChanged = { txt, cur -> viewModel.updateTabContent(current.id, txt, cur) },
                                    onToggleFold = { line -> viewModel.toggleFold(current.id, line) },
                                    onInsertCompletion = { item -> viewModel.insertCompletion(current.id, item) },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.borderStrong))
                                CodeEditorSurface(
                                    tab = secondary,
                                    preferences = preferences,
                                    diagnostics = emptyList(),
                                    foldRegions = emptyList(),
                                    completions = emptyList(),
                                    jumpToLine = null,
                                    onJumpConsumed = {},
                                    onContentChanged = { txt, cur -> viewModel.updateTabContent(secondary.id, txt, cur) },
                                    onToggleFold = { line -> viewModel.toggleFold(secondary.id, line) },
                                    onInsertCompletion = { item -> viewModel.insertCompletion(secondary.id, item) },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                CodeEditorSurface(
                                    tab = current,
                                    preferences = preferences,
                                    diagnostics = diagnostics,
                                    foldRegions = foldRegions,
                                    completions = completions,
                                    jumpToLine = jumpRequest?.takeIf { it.first == current.id }?.second,
                                    onJumpConsumed = viewModel::consumeJumpToLine,
                                    onContentChanged = { txt, cur -> viewModel.updateTabContent(current.id, txt, cur) },
                                    onToggleFold = { line -> viewModel.toggleFold(current.id, line) },
                                    onInsertCompletion = { item -> viewModel.insertCompletion(current.id, item) },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                                Box(modifier = Modifier.height(1.dp).fillMaxWidth().background(palette.borderStrong))
                                CodeEditorSurface(
                                    tab = secondary,
                                    preferences = preferences,
                                    diagnostics = emptyList(),
                                    foldRegions = emptyList(),
                                    completions = emptyList(),
                                    jumpToLine = null,
                                    onJumpConsumed = {},
                                    onContentChanged = { txt, cur -> viewModel.updateTabContent(secondary.id, txt, cur) },
                                    onToggleFold = { line -> viewModel.toggleFold(secondary.id, line) },
                                    onInsertCompletion = { item -> viewModel.insertCompletion(secondary.id, item) },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        CodeEditorSurface(
                            tab = current,
                            preferences = preferences,
                            diagnostics = diagnostics,
                            foldRegions = foldRegions,
                            completions = completions,
                            jumpToLine = jumpRequest?.takeIf { it.first == current.id }?.second,
                            onJumpConsumed = viewModel::consumeJumpToLine,
                            onContentChanged = { txt, cur -> viewModel.updateTabContent(current.id, txt, cur) },
                            onToggleFold = { line -> viewModel.toggleFold(current.id, line) },
                            onInsertCompletion = { item -> viewModel.insertCompletion(current.id, item) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Resizable Bottom Panel (Terminal / Problems / Build Output)
                AnimatedVisibility(visible = isBottomPanelOpen) {
                    Column {
                        // Horizontal Resize Handle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(palette.panelSurface)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val deltaDp = with(density) { dragAmount.y.toDp() }
                                        bottomHeightDp = (bottomHeightDp - deltaDp).coerceIn(140.dp, 440.dp)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.borderStrong),
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(bottomHeightDp)) {
                            WorkbenchBottomPanel(
                                activeBottomTab = activeBottomTab,
                                onSelectBottomTab = { viewModel.toggleBottomPanel(it) },
                                onClosePanel = { viewModel.toggleBottomPanel(null) },
                                sessions = terminalSessions,
                                activeSessionId = activeTerminalId,
                                onCreateTerminalSession = {
                                    val dir = activeWorkspace?.takeIf { !it.isSafTree }?.pathOrUri
                                    viewModel.terminalManager.createSession(dir)
                                },
                                onSelectTerminalSession = viewModel.terminalManager::selectSession,
                                onCloseTerminalSession = viewModel.terminalManager::closeSession,
                                onSendTerminalCommand = viewModel.terminalManager::sendCommand,
                                onInterruptTerminal = viewModel.terminalManager::interruptAndRestart,
                                onClearTerminal = viewModel.terminalManager::clearSession,
                                diagnostics = diagnostics,
                                onJumpToLine = viewModel::jumpToLine,
                                buildOutputLines = buildOutput,
                            )
                        }
                    }
                }

                // IDE Status Bar
                IdeStatusBar(
                    branch = if (gitState.isInitialized) gitState.currentBranch else null,
                    errorCount = diagnostics.count { it.severity == DiagnosticSeverity.ERROR },
                    warnCount = diagnostics.count { it.severity == DiagnosticSeverity.WARNING },
                    activeTab = activeTab,
                    tabSize = preferences.tabSize,
                    enabledPluginCount = enabledPluginIds.size,
                    onClickProblems = { viewModel.toggleBottomPanel(BottomPanelTab.PROBLEMS) },
                    onClickGoToLine = { if (activeTab != null) showGoToLineDialog = true },
                    onClickLanguage = { if (activeTab != null) showLanguageModeDialog = true },
                    onClickPlugins = {
                        viewModel.selectDestination(ActivityDestination.PLUGINS)
                        viewModel.setSidebarOpen(true)
                    },
                )
            }
        }

        if (isWideLayout) {
            // TABLET / DESKTOP-GRADE MULTI-PANE WORKBENCH
            Row(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                VerticalActivityRail(
                    activeDestination = activeDestination,
                    isSidebarOpen = isSidebarOpen,
                    isBottomPanelOpen = isBottomPanelOpen,
                    onSelectDestination = viewModel::selectDestination,
                    onToggleTerminal = { viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL) },
                )
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.borderSubtle))
                if (isSidebarOpen) {
                    Box(modifier = Modifier.width(sidebarWidthDp).fillMaxHeight()) {
                        sidebarContent()
                    }
                    // Resizable Sidebar Divider
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(palette.abyssSurface)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val delta = with(density) { dragAmount.x.toDp() }
                                    sidebarWidthDp = (sidebarWidthDp + delta).coerceIn(220.dp, 440.dp)
                                }
                            },
                    )
                }
                editorAndBottomColumn(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            // PHONE ADAPTIVE WORKBENCH WITH MODAL DRAWER + SAFE BOTTOM BAR
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

            LaunchedEffect(isSidebarOpen) {
                if (isSidebarOpen && !drawerState.isOpen) drawerState.open()
                else if (!isSidebarOpen && drawerState.isOpen) drawerState.close()
            }
            LaunchedEffect(drawerState.isOpen) {
                if (!drawerState.isOpen && isSidebarOpen) {
                    viewModel.setSidebarOpen(false)
                }
            }

            BackHandler(enabled = drawerState.isOpen || showFindReplace || isBottomPanelOpen) {
                when {
                    drawerState.isOpen -> scope.launch { drawerState.close() }
                    showFindReplace -> viewModel.toggleFindReplace()
                    isBottomPanelOpen -> viewModel.toggleBottomPanel(null)
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = palette.panelSurface,
                        drawerContentColor = palette.textPrimary,
                        modifier = Modifier.width(328.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            VerticalActivityRail(
                                activeDestination = activeDestination,
                                isSidebarOpen = true,
                                isBottomPanelOpen = isBottomPanelOpen,
                                onSelectDestination = { dest ->
                                    viewModel.selectDestination(dest)
                                    viewModel.setSidebarOpen(true)
                                },
                                onToggleTerminal = {
                                    scope.launch { drawerState.close() }
                                    viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL)
                                },
                            )
                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.borderSubtle))
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                sidebarContent()
                            }
                        }
                    }
                },
            ) {
                Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                    editorAndBottomColumn(Modifier.weight(1f).fillMaxWidth())
                    PhoneBottomNavStrip(
                        activeDestination = activeDestination,
                        onOpenDestination = { dest ->
                            viewModel.selectDestination(dest)
                            viewModel.setSidebarOpen(true)
                            scope.launch { drawerState.open() }
                        },
                        onToggleTerminal = { viewModel.toggleBottomPanel(BottomPanelTab.TERMINAL) },
                    )
                }
            }
        }

        // Floating Status Snackbar
        statusBanner?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 56.dp),
                containerColor = palette.elevatedSurface,
                contentColor = palette.textPrimary,
                action = {
                    TextButton(onClick = viewModel::dismissBanner) {
                        Text("OK", color = palette.accentPrimary)
                    }
                },
            ) {
                Text(msg, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    // Dialogs & Modals
    if (showCommandPalette) {
        CommandPaletteDialog(
            commands = commandEntries,
            onDismiss = { showCommandPalette = false },
        )
    }
    if (showQuickOpen) {
        QuickOpenFileDialog(
            files = flatWorkspaceFiles,
            onSelectFile = { node -> viewModel.openFile(node) },
            onDismiss = { showQuickOpen = false },
        )
    }
    val currentActiveTab = activeTab
    if (showLanguageModeDialog && currentActiveTab != null) {
        LanguageModeDialog(
            currentLanguage = currentActiveTab.language,
            onSelectLanguage = viewModel::overrideActiveTabLanguage,
            onDismiss = { showLanguageModeDialog = false },
        )
    }
    if (showCreateProjectDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateProjectDialog = false },
            onCreate = viewModel::createProject,
        )
    }
    newFileParentDir?.let { (isDir, parentPath) ->
        TextPromptDialog(
            title = if (isDir) "New Folder" else "New File",
            initialValue = "",
            placeholder = if (isDir) "folder_name" else "example.kt",
            confirmLabel = "Create",
            onConfirm = { name -> viewModel.createFileOrFolder(parentPath, name, isDir) },
            onDismiss = { newFileParentDir = null },
        )
    }
    renameTarget?.let { node ->
        TextPromptDialog(
            title = "Rename ${node.name}",
            initialValue = node.name,
            placeholder = "New name",
            confirmLabel = "Rename",
            onConfirm = { name -> viewModel.renameNode(node, name) },
            onDismiss = { renameTarget = null },
        )
    }
    if (showGoToLineDialog) {
        TextPromptDialog(
            title = "Go to Line",
            initialValue = "",
            placeholder = "Line number (e.g. 42)",
            confirmLabel = "Jump",
            onConfirm = { lineStr ->
                lineStr.toIntOrNull()?.let { viewModel.jumpToLine(it) }
            },
            onDismiss = { showGoToLineDialog = false },
        )
    }
    GitDiffDialog(
        title = diffTitle,
        diffLines = gitDiffLines,
        onClose = viewModel::closeGitDiff,
    )
    ExtensionPermissionDialog(
        entity = pendingExtension,
        onConfirm = viewModel::confirmInstallPendingExtension,
        onDismiss = viewModel::cancelPendingExtension,
    )
}

@Composable
private fun IdeTopHeaderBar(
    isWideLayout: Boolean,
    workspaceName: String?,
    activeTabTitle: String?,
    canUndo: Boolean,
    canRedo: Boolean,
    hasActiveTab: Boolean,
    isBottomPanelOpen: Boolean,
    onToggleDrawerOrSidebar: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onFormat: () -> Unit,
    onFindReplace: () -> Unit,
    onGoToLine: () -> Unit,
    onToggleSplit: () -> Unit,
    onRunCheck: () -> Unit,
    onToggleTerminal: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    var showOverflow by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.panelSurface)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleDrawerOrSidebar,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sidebar_toggle_button"),
        ) {
            Icon(Icons.Outlined.Menu, contentDescription = stringResource(R.string.cd_explorer), tint = palette.textPrimary)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onOpenCommandPalette)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("command_palette_trigger"),
        ) {
            Text(
                text = workspaceName ?: "MONOCODES",
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = activeTabTitle?.let { "$it · Tap for Command Palette" } ?: "Tap for Command Palette",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (hasActiveTab) {
            if (isWideLayout) {
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, stringResource(R.string.cd_undo), tint = if (canUndo) palette.textPrimary else palette.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.Redo, stringResource(R.string.cd_redo), tint = if (canRedo) palette.textPrimary else palette.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onSave, modifier = Modifier.size(38.dp).testTag("save_file_button")) {
                    Icon(Icons.Outlined.Save, stringResource(R.string.cd_save_file), tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onFormat, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, stringResource(R.string.cd_format), tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onToggleSplit, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.VerticalSplit, stringResource(R.string.cd_split_editor), tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = onRunCheck, modifier = Modifier.size(40.dp).testTag("run_check_button")) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Run Check or Shell", tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
            }
        }

        IconButton(
            onClick = onToggleTerminal,
            modifier = Modifier.size(40.dp).testTag("terminal_toggle_button"),
        ) {
            Icon(
                Icons.Outlined.Terminal,
                contentDescription = stringResource(R.string.cd_terminal),
                tint = if (isBottomPanelOpen) palette.accentPrimary else palette.textSecondary,
                modifier = Modifier.size(19.dp),
            )
        }

        Box {
            IconButton(onClick = { showOverflow = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Editor Actions", tint = palette.textSecondary, modifier = Modifier.size(19.dp))
            }
            DropdownMenu(
                expanded = showOverflow,
                onDismissRequest = { showOverflow = false },
                modifier = Modifier.background(palette.elevatedSurface),
            ) {
                if (hasActiveTab) {
                    DropdownMenuItem(
                        text = { Text("Save File", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.Save, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onSave() },
                    )
                    DropdownMenuItem(
                        text = { Text("Undo", color = palette.textPrimary) },
                        enabled = canUndo,
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Undo, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onUndo() },
                    )
                    DropdownMenuItem(
                        text = { Text("Redo", color = palette.textPrimary) },
                        enabled = canRedo,
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Redo, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onRedo() },
                    )
                    DropdownMenuItem(
                        text = { Text("Format Document", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onFormat() },
                    )
                    DropdownMenuItem(
                        text = { Text("Find & Replace", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.FindReplace, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onFindReplace() },
                    )
                    DropdownMenuItem(
                        text = { Text("Go to Line...", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.Code, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onGoToLine() },
                    )
                    DropdownMenuItem(
                        text = { Text("Toggle Split Editor", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.VerticalSplit, null, tint = palette.textSecondary) },
                        onClick = { showOverflow = false; onToggleSplit() },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Command Palette", color = palette.textPrimary) },
                    onClick = { showOverflow = false; onOpenCommandPalette() },
                )
            }
        }
    }
}

@Composable
private fun VerticalActivityRail(
    activeDestination: ActivityDestination,
    isSidebarOpen: Boolean,
    isBottomPanelOpen: Boolean,
    onSelectDestination: (ActivityDestination) -> Unit,
    onToggleTerminal: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    val items = listOf(
        ActivityDestination.EXPLORER to Icons.Outlined.Folder,
        ActivityDestination.SEARCH to Icons.Outlined.Search,
        ActivityDestination.GIT to Icons.Outlined.AccountTree,
        ActivityDestination.OUTLINE to Icons.Outlined.Code,
        ActivityDestination.PLUGINS to Icons.Outlined.Bolt,
        ActivityDestination.RUNTIME to Icons.Outlined.Build,
        ActivityDestination.EXTENSIONS to Icons.Outlined.Extension,
    )
    Column(
        modifier = Modifier
            .width(48.dp)
            .fillMaxHeight()
            .background(palette.abyssSurface)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (dest, icon) ->
            val selected = isSidebarOpen && activeDestination == dest
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) palette.elevatedSurface else palette.abyssSurface)
                    .clickable { onSelectDestination(dest) }
                    .testTag("rail_${dest.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = dest.label,
                    tint = if (selected) palette.accentPrimary else palette.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isBottomPanelOpen) palette.elevatedSurface else palette.abyssSurface)
                .clickable(onClick = onToggleTerminal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Terminal,
                contentDescription = stringResource(R.string.cd_terminal),
                tint = if (isBottomPanelOpen) palette.accentPrimary else palette.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        val settingsSelected = isSidebarOpen && activeDestination == ActivityDestination.SETTINGS
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (settingsSelected) palette.elevatedSurface else palette.abyssSurface)
                .clickable { onSelectDestination(ActivityDestination.SETTINGS) }
                .testTag("rail_settings"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = if (settingsSelected) palette.accentPrimary else palette.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PhoneBottomNavStrip(
    activeDestination: ActivityDestination,
    onOpenDestination: (ActivityDestination) -> Unit,
    onToggleTerminal: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    val items = listOf(
        Triple(ActivityDestination.EXPLORER, Icons.Outlined.Folder, "Files"),
        Triple(ActivityDestination.SEARCH, Icons.Outlined.Search, "Search"),
        Triple(ActivityDestination.GIT, Icons.Outlined.AccountTree, "Git"),
        Triple(ActivityDestination.PLUGINS, Icons.Outlined.Bolt, "Plugins"),
        Triple(ActivityDestination.EXTENSIONS, Icons.Outlined.Extension, "Exts"),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(palette.panelSurface)
            .border(1.dp, palette.borderSubtle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        items.forEach { (dest, icon, label) ->
            val selected = activeDestination == dest
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onOpenDestination(dest) }
                    .testTag("bottom_nav_${dest.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(icon, contentDescription = dest.label, tint = if (selected) palette.textPrimary else palette.textMuted, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) palette.textPrimary else palette.textMuted)
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(onClick = onToggleTerminal)
                .testTag("bottom_nav_terminal"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Outlined.Terminal, contentDescription = "Terminal", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            Text("Shell", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun IdeStatusBar(
    branch: String?,
    errorCount: Int,
    warnCount: Int,
    activeTab: com.example.domain.model.EditorTab?,
    tabSize: Int,
    enabledPluginCount: Int,
    onClickProblems: () -> Unit,
    onClickGoToLine: () -> Unit,
    onClickLanguage: () -> Unit,
    onClickPlugins: () -> Unit,
) {
    val palette = LocalMonoPalette.current
    val cursorLine = remember(activeTab?.content, activeTab?.cursorOffset) {
        val tab = activeTab ?: return@remember 1
        val safe = tab.cursorOffset.coerceIn(0, tab.content.length)
        tab.content.substring(0, safe).count { it == '\n' } + 1
    }
    val cursorCol = remember(activeTab?.content, activeTab?.cursorOffset) {
        val tab = activeTab ?: return@remember 1
        val safe = tab.cursorOffset.coerceIn(0, tab.content.length)
        val lastNl = tab.content.lastIndexOf('\n', safe - 1)
        safe - lastNl
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(palette.abyssSurface)
            .border(1.dp, palette.borderSubtle)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (branch != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CallSplit, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(branch, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
        Row(
            modifier = Modifier.clickable(onClick = onClickProblems),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "E:$errorCount  W:$warnCount",
                style = MaterialTheme.typography.labelSmall,
                color = if (errorCount > 0) palette.diagnosticError else palette.textMuted,
            )
        }
        Text(
            text = "Plugins:$enabledPluginCount/10",
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentPrimary,
            modifier = Modifier
                .clickable(onClick = onClickPlugins)
                .testTag("status_plugins_button"),
        )
        Spacer(Modifier.weight(1f))
        if (activeTab != null) {
            Text(
                text = "Ln $cursorLine, Col $cursorCol",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                modifier = Modifier.clickable(onClick = onClickGoToLine),
            )
            Text(
                text = "Spaces:$tabSize",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
            Text(
                text = activeTab.language.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                modifier = Modifier
                    .clickable(onClick = onClickLanguage)
                    .testTag("status_language_button"),
            )
        } else {
            Text("UTF-8 · MonoCodes OSS", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
    }
}
