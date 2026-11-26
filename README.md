# MonoCodes

An open-source, offline-first, Android-native Integrated Development Environment (IDE) built with Kotlin and Jetpack Compose for the Mono Ecosystem.

## Philosophy
- 100% Free & Open Source under **Apache License 2.0**
- Zero ads, zero subscriptions, zero paywalls, zero mandatory accounts, zero telemetry
- Offline-first local workspace storage & Android Storage Access Framework (SAF) support
- Honest hardware & runtime reporting—real Android `/system/bin/sh` shell and Eclipse JGit integration

## Core Features
- **Multi-Language Code Editor**: Syntax highlighting for Kotlin, Java, Python, JavaScript, TypeScript, HTML, CSS, JSON, C, C++, Rust, PHP, Go, Shell, XML, and Markdown; line numbers, code folding, bracket matching, auto-indentation, undo/redo, find & replace, go-to-line, formatting, minimap, split editor panes, and debounced autosave.
- **Code Intelligence**: Local lexical analyzer for symbol outline, go-to-definition, bracket/string/JSON diagnostics, and context-aware autocomplete.
- **Project Explorer & SAF**: Local workspaces from starter templates plus Android Storage Access Framework (`OpenDocumentTree`) integration, nested directories, file operations, and project-wide regex/text search.
- **Real Android Shell Terminal**: Multi-tab interactive `/system/bin/sh` process via `ProcessBuilder` with `stdout`/`stderr` streaming, command history, environment inspector, and live runtime binary detection.
- **Version Control (Eclipse JGit)**: `git init`, `git clone`, `git status`, stage/unstage, commit, branch management, merge, unified diff viewer, commit history, and Android Keystore AES-GCM encrypted HTTPS credentials.
- **Sandboxed Extension Ecosystem**: Theme and snippet extension loader (`.monoext.json`) with explicit permission inspection.

## Architecture & Dependencies
- **UI**: Jetpack Compose + Material 3 (`androidx.compose.*`), adaptive phone/tablet workbench
- **Persistence**: Room (`androidx.room.*`) + Android Keystore (`AES/GCM/NoPadding`)
- **File Access**: AndroidX `DocumentFile` (SAF) + local app-private workspace storage
- **Git**: Eclipse JGit (`org.eclipse.jgit`, EDL 1.0 / BSD)
- **Fonts**: JetBrains Mono, Inter, Space Grotesk (SIL Open Font License 1.1)

## Building
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```
