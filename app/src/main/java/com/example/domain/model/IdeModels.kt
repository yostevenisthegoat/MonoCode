package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class LanguageId(
    val displayName: String,
    val badge: String,
    val lineComment: String,
    val extensions: List<String>,
) {
    KOTLIN("Kotlin", "KT", "//", listOf("kt", "kts")),
    JAVA("Java", "JV", "//", listOf("java")),
    PYTHON("Python", "PY", "#", listOf("py", "pyw")),
    JAVASCRIPT("JavaScript", "JS", "//", listOf("js", "mjs", "cjs", "jsx")),
    TYPESCRIPT("TypeScript", "TS", "//", listOf("ts", "tsx")),
    HTML("HTML", "HT", "<!--", listOf("html", "htm")),
    CSS("CSS", "CS", "/*", listOf("css", "scss")),
    JSON("JSON", "{}", "//", listOf("json", "monoext")),
    C("C", "C", "//", listOf("c", "h")),
    CPP("C++", "C+", "//", listOf("cpp", "cc", "cxx", "hpp", "hh")),
    RUST("Rust", "RS", "//", listOf("rs")),
    PHP("PHP", "PH", "//", listOf("php")),
    GO("Go", "GO", "//", listOf("go")),
    SHELL("Shell", "SH", "#", listOf("sh", "bash", "zsh")),
    MARKDOWN("Markdown", "MD", "<!--", listOf("md", "markdown")),
    XML("XML", "XM", "<!--", listOf("xml", "svg")),
    PLAIN_TEXT("Plain Text", "TX", "#", listOf("txt", "log", "env", "gitignore", "properties", "toml", "yaml", "yml")),
}

enum class ActivityDestination(val label: String) {
    EXPLORER("Explorer"),
    SEARCH("Search"),
    GIT("Source Control"),
    OUTLINE("Symbols & Diagnostics"),
    PLUGINS("Plug-ins"),
    RUNTIME("Toolchain & Build"),
    EXTENSIONS("Extensions"),
    SETTINGS("Settings"),
}

enum class BottomPanelTab(val label: String) {
    TERMINAL("Terminal"),
    PROBLEMS("Problems"),
    OUTPUT("Build / Check"),
}

@Immutable
data class FileNode(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val isSaf: Boolean,
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
    val depth: Int = 0,
    val children: List<FileNode> = emptyList(),
)

@Immutable
data class EditorTab(
    val id: String,
    val workspaceId: String,
    val displayName: String,
    val pathOrUri: String,
    val relativePath: String,
    val isSaf: Boolean,
    val language: LanguageId,
    val content: String,
    val savedContent: String,
    val cursorOffset: Int = 0,
    val isLoading: Boolean = false,
    val foldCollapsedStartLines: Set<Int> = emptySet(),
) {
    val isDirty: Boolean get() = content != savedContent
}

@Immutable
data class FoldRegion(
    val startLine: Int,
    val endLine: Int,
    val label: String,
)

enum class DiagnosticSeverity { ERROR, WARNING, INFO }

@Immutable
data class DiagnosticItem(
    val line: Int,
    val column: Int,
    val message: String,
    val severity: DiagnosticSeverity,
    val source: String,
)

enum class CompletionKind(val badge: String) {
    KEYWORD("KW"),
    TYPE("TY"),
    SYMBOL("SY"),
    SNIPPET("SN"),
}

@Immutable
data class CompletionItem(
    val label: String,
    val insertText: String,
    val detail: String,
    val kind: CompletionKind,
)

@Immutable
data class SymbolDef(
    val name: String,
    val kind: String,
    val line: Int,
    val detail: String,
)

@Immutable
data class SearchHit(
    val fileNode: FileNode,
    val lineNumber: Int,
    val linePreview: String,
    val matchStart: Int,
    val matchEnd: Int,
)

enum class GitChangeType { STAGED, MODIFIED, UNTRACKED, CONFLICTED }

@Immutable
data class GitStatusEntry(
    val path: String,
    val changeType: GitChangeType,
    val statusCode: String,
)

@Immutable
data class GitCommitInfo(
    val shortHash: String,
    val message: String,
    val author: String,
    val timestampMs: Long,
)

@Immutable
data class GitBranchInfo(
    val name: String,
    val isCurrent: Boolean,
)

@Immutable
data class GitDiffLine(
    val prefix: Char,
    val text: String,
)

@Immutable
data class GitRepoState(
    val isSupported: Boolean = true,
    val unavailableReason: String? = null,
    val isInitialized: Boolean = false,
    val currentBranch: String = "",
    val branches: List<GitBranchInfo> = emptyList(),
    val statusEntries: List<GitStatusEntry> = emptyList(),
    val commits: List<GitCommitInfo> = emptyList(),
    val remoteUrl: String = "",
    val isBusy: Boolean = false,
    val lastError: String? = null,
)

@Immutable
data class TerminalLine(
    val text: String,
    val isError: Boolean = false,
    val isSystem: Boolean = false,
)

@Immutable
data class TerminalSessionUi(
    val id: String,
    val title: String,
    val workingDir: String,
    val isRunning: Boolean,
    val lines: List<TerminalLine>,
    val history: List<String>,
)

@Immutable
data class RuntimeToolInfo(
    val name: String,
    val binaryName: String,
    val category: String,
    val isInstalled: Boolean,
    val resolvedPath: String?,
    val notes: String,
)

enum class ExtensionKind { THEME, SNIPPETS, UTILITY }

@Immutable
data class SnippetDefinition(
    val trigger: String,
    val body: String,
    val description: String,
    val language: String,
)

@Immutable
data class ExtensionUiModel(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val kind: ExtensionKind,
    val permissions: List<String>,
    val isEnabled: Boolean,
    val isBundled: Boolean,
    val paletteId: String? = null,
    val snippets: List<SnippetDefinition> = emptyList(),
)

enum class ProjectTemplateId(
    val title: String,
    val subtitle: String,
    val languageBadge: String,
) {
    BLANK("Blank Workspace", "Empty folder with README & .gitignore", "DIR"),
    KOTLIN("Kotlin Starter", "Main.kt with clean entry point & tests", "KT"),
    PYTHON("Python 3 Script", "main.py, utils.py, requirements.txt", "PY"),
    WEB("Web App (HTML/CSS/JS)", "index.html, styles.css, app.js", "WEB"),
    TYPESCRIPT("TypeScript Module", "index.ts, tsconfig.json", "TS"),
    C_CPP("C / C++ Native", "main.c, main.cpp, Makefile", "C+"),
    RUST("Rust Crate", "src/main.rs, Cargo.toml", "RS"),
    GO("Go Module", "main.go, go.mod", "GO"),
    PHP("PHP Script", "index.php, composer.json", "PH"),
    JAVA("Java Class", "Main.java", "JV"),
}

@Immutable
data class EditorPreferences(
    val fontSizeSp: Float = 13.5f,
    val tabSize: Int = 4,
    val useSpaces: Boolean = true,
    val wordWrap: Boolean = false,
    val showMinimap: Boolean = true,
    val showLineNumbers: Boolean = true,
    val autoSave: Boolean = true,
    val activePaletteId: String = "mono_void",
    val gitAuthorName: String = "MonoCodes Developer",
    val gitAuthorEmail: String = "dev@monocodes.local",
)

enum class PluginId(val rawId: String) {
    AUTO_CLOSE_PAIRS("plugin.auto_close_pairs"),
    COMMENT_TOGGLE("plugin.comment_toggle"),
    LINE_OPERATIONS("plugin.line_ops"),
    JSON_POWER_TOOLS("plugin.json_tools"),
    TODO_TRACKER("plugin.todo_tracker"),
    DATA_GENERATOR("plugin.data_gen"),
    CASE_TRANSFORMER("plugin.case_transform"),
    COLOR_REGEX_INSPECTOR("plugin.color_regex"),
    MARKDOWN_PREVIEW("plugin.markdown_preview"),
    WHITESPACE_TRIMMER("plugin.whitespace_trim"),
}

@Immutable
data class PluginUiModel(
    val id: String,
    val name: String,
    val category: String,
    val summary: String,
    val shortcutHint: String,
    val isEnabled: Boolean,
)

@Immutable
data class TodoHit(
    val fileNode: FileNode,
    val line: Int,
    val tag: String,
    val text: String,
)

@Immutable
data class ColorLiteralHit(
    val line: Int,
    val hexText: String,
    val argbInt: Int,
)

enum class CaseTransformMode(val label: String) {
    CAMEL("camelCase"),
    SNAKE("snake_case"),
    PASCAL("PascalCase"),
    UPPER_SNAKE("UPPER_SNAKE"),
    KEBAB("kebab-case"),
    SORT_LINES("Sort Lines A-Z"),
}

enum class DataGenKind(val label: String) {
    UUID("UUID v4"),
    ISO_TIMESTAMP("ISO UTC Time"),
    UNIX_EPOCH("Unix Epoch"),
    JSON_OBJECT("JSON Stub"),
    LOREM("Lorem Text"),
}

