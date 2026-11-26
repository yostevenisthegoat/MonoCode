# MonoCodes

An open-source, offline-first, Android-native Integrated Development Environment (IDE) built with Kotlin and Jetpack Compose for the Mono Ecosystem, inspired by Visual Studio Code.

## Showcase

<table>
  <tr>
    <td align="center">
      <img src="docs/assets/monocodes-ide-showcase.png" alt="MonoCodes Android IDE Showcase" width="260" />
    </td>
    <td align="center">
      <img src="docs/assets/monocodes-languages.png" alt="MonoCodes 17 Code Language Support" width="260" />
    </td>
    <td align="center">
      <img src="docs/assets/monocodes-philosophy.png" alt="MonoCodes Open Source Free No Ads" width="260" />
    </td>
  </tr>
</table>

## Philosophy
- 100% Free & Open Source under **Apache License 2.0**
- Zero ads, zero subscriptions, zero paywalls, zero mandatory accounts, zero telemetry
- Offline-first local workspace storage & Android Storage Access Framework (SAF) support
- Honest hardware & runtime reporting—real Android `/system/bin/sh` shell and Eclipse JGit integration

## Core Features

### VS Code-Style Workbench & Adaptive UI
- **Adaptive Phone & Tablet Layouts**: Modal navigation drawer + bottom quick strip on phones; vertical Activity Rail, resizable sidebar, and side-by-side split views on tablets and foldables.
- **Start Screen & Recent Workspaces**: One-tap launch to create projects, open device folders, launch the shell terminal, explore plug-ins, or reopen recent workspaces.
- **Multi-Tab Editor Strip & Breadcrumbs**: Language badges, dirty indicators, close controls, and a live breadcrumbs bar (`workspace › path › active symbol`) with jump-to-symbol navigation.
- **Quick Open (`Ctrl+P`) & Command Palette (`Ctrl+Shift+P`)**: Fast file search and full IDE command launcher.
- **Split Editor Mode**: Edit two files side-by-side on wide screens or stacked on smaller screens.
- **Interactive Status Bar & Bottom Panel**: Displays Git branch, Error/Warning counts, active Plug-ins count (`Plugins: X/10`), cursor `Ln/Col`, indentation mode, clickable Language Mode picker (`17` languages), and a resizable Terminal / Problems / Build Output panel.

### Code Editor & Language Intelligence
- **17 Supported Languages & Formats**: Kotlin, Java, Python, JavaScript, TypeScript, HTML, CSS, JSON, C, C++, Rust, PHP, Go, Shell, Markdown, XML, and Plain Text.
- **Syntax Highlighting & Bracket Matching**: Token colorization and live matching bracket highlights around the cursor.
- **Diagnostics, Folding & Symbols Outline**: Real-time delimiter/JSON diagnostics, gutter code folding, and clickable symbol outlines (`class`, `fun`, `def`, `struct`, `interface`).
- **Editing Utilities**: Auto-indentation, Undo/Redo (`Ctrl+Z` / `Ctrl+Y`), Find & Replace (`Aa` & Regex `.*`), Go to Line (`Ctrl+G`), Format Document, optional Minimap, 1.2s debounced AutoSave, autocomplete chips, and a quick-insert developer symbol strip.

### Project Explorer, Templates & Search
- **10 Starter Project Templates**: Blank, Kotlin, Python 3, Web (HTML/CSS/JS), TypeScript, C/C++, Rust, Go, PHP, and Java.
- **External Folder Access (SAF)**: Open and edit external device folders via Android Storage Access Framework (`OpenDocumentTree`) with zero broad storage permissions.
- **File Management & Workspace Search**: Nested directories, create/rename/delete files & folders, automatic tab restoration per workspace, and project-wide text/regex search.

### 10 Built-in Toggleable Coding Plug-ins
1. **Auto-Close Brackets & Quotes**: Auto-inserts matching `)`, `}`, `]`, `"`, and `'` pairs.
2. **Smart Line Commenter (`Ctrl+/`)**: Toggles `//` or `#` comments based on active language.
3. **Line Duplicator & Mover (`Ctrl+D`)**: Duplicate current line, move lines up/down, or delete lines.
4. **JSON Minify & Key Sorter**: Compact JSON or recursively sort JSON object keys A–Z.
5. **Workspace TODO & FIXME Tracker**: Scans all workspace files for `TODO`, `FIXME`, `HACK`, and `NOTE` markers with jump-to-line.
6. **UUID, Timestamp & Stub Generator**: Insert UUID v4, ISO-8601 UTC timestamp, Unix epoch, JSON stub, or sample text at the cursor.
7. **Case & Line Transformer**: Convert identifiers (`camelCase`, `snake_case`, `PascalCase`, `UPPER_SNAKE`, `kebab-case`) or sort lines A–Z.
8. **Hex Color & Regex Inspector**: Detects `#RRGGBB` and `0xAARRGGBB` color literals with live color swatches and line jump.
9. **Markdown Live Preview**: Native Jetpack Compose Markdown preview (side-by-side on wide screens, toggleable on phones).
10. **Trim Trailing Whitespace on Save**: Strips trailing spaces per line and ensures a trailing newline on save.

### Sandboxed Extensions Ecosystem (14 Bundled + Custom Import)
- **6 Color Themes**: Mono Void, Mono Carbon, Mono Graphite, Mono High Contrast, VS Dark+, and Nordic Mono.
- **8 Language Snippet Packs**: Kotlin & Compose, Python 3, Web (HTML/CSS/JS/TS), Rust & Go, C & C++, Java & PHP, Markdown & Docs, and Shell & DevOps.
- **Custom `.monoext.json` Import**: Load community theme/snippet JSON packs with explicit sandbox permission review (no untrusted native code execution).

### Real Android Shell Terminal & Git (Eclipse JGit)
- **Interactive Shell (`/system/bin/sh`)**: Multi-tab terminal sessions via `ProcessBuilder` with command history, interrupt/restart, `.sh` script execution, and real device toolchain binary detection.
- **Version Control**: `git init`, `git clone`, `git status`, stage/unstage, commit, branch create/checkout/merge, diff viewer, commit history, pull/push, and Android KeyStore AES-GCM encrypted HTTPS credentials.

## Architecture & Dependencies
- **UI**: Jetpack Compose + Material 3 (`androidx.compose.*`), adaptive phone/tablet workbench
- **Persistence**: Room (`androidx.room.*`) + Android KeyStore (`AES/GCM/NoPadding`)
- **File Access**: AndroidX `DocumentFile` (SAF) + local app-private workspace storage
- **Git**: Eclipse JGit (`org.eclipse.jgit`, EDL 1.0 / BSD)
- **Fonts**: JetBrains Mono, Inter, Space Grotesk (SIL Open Font License 1.1)

## Building & Automated GitHub Releases
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```
Every push to `main` runs `.github/workflows/build-apk.yml` using Java 17 and Gradle 9.3.1 to build a dynamically named APK (`MonoCodes-v1.0.apk`) and publish it to GitHub Releases with auto-generated `"What's New"` commit release notes.

