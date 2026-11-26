package com.example.core.filesystem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.WorkspaceEntity
import com.example.domain.model.FileNode
import com.example.domain.model.ProjectTemplateId
import com.example.domain.model.SearchHit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class WorkspaceManager(private val context: Context) {

    private val workspacesRoot: File
        get() = File(context.filesDir, "workspaces").apply { if (!exists()) mkdirs() }

    suspend fun createLocalProject(
        projectName: String,
        template: ProjectTemplateId,
    ): Result<WorkspaceEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val sanitized = projectName.trim()
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "workspace_${System.currentTimeMillis()}" }
            var targetDir = File(workspacesRoot, sanitized)
            var suffix = 1
            while (targetDir.exists()) {
                targetDir = File(workspacesRoot, "${sanitized}_$suffix")
                suffix++
            }
            if (!targetDir.mkdirs()) {
                error("Failed to create workspace directory at ${targetDir.absolutePath}")
            }
            scaffoldTemplate(targetDir, projectName.trim().ifBlank { sanitized }, template)
            WorkspaceEntity(
                id = UUID.randomUUID().toString(),
                name = projectName.trim().ifBlank { sanitized },
                pathOrUri = targetDir.absolutePath,
                isSafTree = false,
                templateId = template.name,
                lastOpenedAt = System.currentTimeMillis(),
            )
        }
    }

    suspend fun registerSafWorkspace(treeUri: Uri): Result<WorkspaceEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            } catch (_: SecurityException) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: SecurityException) {
                    // Persistable permission may be unavailable on transient providers
                }
            }
            val doc = DocumentFile.fromTreeUri(context, treeUri)
                ?: error("Unable to open selected SAF directory")
            val name = doc.name ?: "External Workspace"
            WorkspaceEntity(
                id = treeUri.toString(),
                name = name,
                pathOrUri = treeUri.toString(),
                isSafTree = true,
                templateId = "SAF_IMPORT",
                lastOpenedAt = System.currentTimeMillis(),
            )
        }
    }

    suspend fun loadFileTree(workspace: WorkspaceEntity): Result<List<FileNode>> = withContext(Dispatchers.IO) {
        runCatching {
            if (workspace.isSafTree) {
                val uri = Uri.parse(workspace.pathOrUri)
                val rootDoc = DocumentFile.fromTreeUri(context, uri)
                    ?: error("SAF folder permission expired or directory moved")
                listSafDirectory(rootDoc, "", 0)
            } else {
                val root = File(workspace.pathOrUri)
                if (!root.exists()) error("Workspace directory not found: ${workspace.pathOrUri}")
                listLocalDirectory(root, root, 0)
            }
        }
    }

    private fun listLocalDirectory(root: File, dir: File, depth: Int): List<FileNode> {
        val entries = dir.listFiles()
            ?.filter { it.name != ".git" }
            ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?: return emptyList()

        return entries.map { file ->
            val rel = file.relativeTo(root).path
            val children = if (file.isDirectory && depth < 6) {
                listLocalDirectory(root, file, depth + 1)
            } else {
                emptyList()
            }
            FileNode(
                id = file.absolutePath,
                name = file.name,
                pathOrUri = file.absolutePath,
                relativePath = rel,
                isDirectory = file.isDirectory,
                isSaf = false,
                sizeBytes = if (file.isFile) file.length() else 0L,
                lastModified = file.lastModified(),
                depth = depth,
                children = children,
            )
        }
    }

    private fun listSafDirectory(dir: DocumentFile, parentRel: String, depth: Int): List<FileNode> {
        val entries = dir.listFiles()
            .filter { (it.name ?: "") != ".git" }
            .sortedWith(compareBy<DocumentFile> { !it.isDirectory }.thenBy { (it.name ?: "").lowercase() })

        return entries.map { doc ->
            val name = doc.name ?: "unnamed"
            val rel = if (parentRel.isEmpty()) name else "$parentRel/$name"
            val children = if (doc.isDirectory && depth < 4) {
                listSafDirectory(doc, rel, depth + 1)
            } else {
                emptyList()
            }
            FileNode(
                id = doc.uri.toString(),
                name = name,
                pathOrUri = doc.uri.toString(),
                relativePath = rel,
                isDirectory = doc.isDirectory,
                isSaf = true,
                sizeBytes = if (doc.isFile) doc.length() else 0L,
                lastModified = doc.lastModified(),
                depth = depth,
                children = children,
            )
        }
    }

    suspend fun readFileText(pathOrUri: String, isSaf: Boolean): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (isSaf) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    if (bytes.size > 2_000_000) {
                        error("File exceeds 2 MB safe editor threshold (${bytes.size / 1024} KB)")
                    }
                    String(bytes, Charsets.UTF_8)
                } ?: error("Cannot open SAF file stream")
            } else {
                val file = File(pathOrUri)
                if (!file.exists()) error("File not found: $pathOrUri")
                if (file.length() > 2_000_000L) {
                    error("File exceeds 2 MB safe editor threshold (${file.length() / 1024} KB)")
                }
                file.readText(Charsets.UTF_8)
            }
        }
    }

    suspend fun writeFileText(pathOrUri: String, isSaf: Boolean, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (isSaf) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("SAF provider denied write access")
            } else {
                val file = File(pathOrUri)
                file.parentFile?.let { if (!it.exists()) it.mkdirs() }
                file.writeText(content, Charsets.UTF_8)
            }
        }
    }

    suspend fun createFile(
        workspace: WorkspaceEntity,
        parentDirPathOrUri: String?,
        fileName: String,
        isDirectory: Boolean,
        initialContent: String = "",
    ): Result<FileNode> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = fileName.trim()
            require(cleanName.isNotEmpty() && !cleanName.contains('/') && !cleanName.contains('\\')) {
                "Invalid name: $fileName"
            }
            if (workspace.isSafTree) {
                val parentUri = Uri.parse(parentDirPathOrUri ?: workspace.pathOrUri)
                val parentDoc = DocumentFile.fromTreeUri(context, parentUri)
                    ?: DocumentFile.fromSingleUri(context, parentUri)
                    ?: error("Cannot resolve target SAF folder")
                val created = if (isDirectory) {
                    parentDoc.createDirectory(cleanName) ?: error("Failed to create folder")
                } else {
                    val mime = guessMimeType(cleanName)
                    parentDoc.createFile(mime, cleanName)?.also { doc ->
                        if (initialContent.isNotEmpty()) {
                            writeFileText(doc.uri.toString(), isSaf = true, content = initialContent).getOrThrow()
                        }
                    } ?: error("Failed to create file")
                }
                FileNode(
                    id = created.uri.toString(),
                    name = created.name ?: cleanName,
                    pathOrUri = created.uri.toString(),
                    relativePath = created.name ?: cleanName,
                    isDirectory = created.isDirectory,
                    isSaf = true,
                )
            } else {
                val root = File(workspace.pathOrUri)
                val parent = parentDirPathOrUri?.let { File(it) }?.takeIf { it.isDirectory } ?: root
                val target = File(parent, cleanName)
                if (target.exists()) error("Already exists: $cleanName")
                if (isDirectory) {
                    if (!target.mkdirs()) error("Failed to create folder $cleanName")
                } else {
                    target.writeText(initialContent, Charsets.UTF_8)
                }
                FileNode(
                    id = target.absolutePath,
                    name = target.name,
                    pathOrUri = target.absolutePath,
                    relativePath = target.relativeTo(root).path,
                    isDirectory = target.isDirectory,
                    isSaf = false,
                )
            }
        }
    }

    suspend fun renameNode(node: FileNode, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = newName.trim()
            require(clean.isNotEmpty() && !clean.contains('/')) { "Invalid file name" }
            if (node.isSaf) {
                val uri = Uri.parse(node.pathOrUri)
                val doc = DocumentFile.fromSingleUri(context, uri) ?: error("SAF document not found")
                if (!doc.renameTo(clean)) {
                    DocumentsContract.renameDocument(context.contentResolver, uri, clean)
                        ?: error("SAF provider could not rename item")
                }
            } else {
                val file = File(node.pathOrUri)
                val target = File(file.parentFile, clean)
                if (target.exists()) error("Target already exists: $clean")
                if (!file.renameTo(target)) error("Failed to rename ${node.name}")
            }
        }
    }

    suspend fun deleteNode(node: FileNode): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (node.isSaf) {
                val doc = DocumentFile.fromSingleUri(context, Uri.parse(node.pathOrUri))
                    ?: DocumentFile.fromTreeUri(context, Uri.parse(node.pathOrUri))
                    ?: error("SAF item not found")
                if (!doc.delete()) error("SAF provider could not delete ${node.name}")
            } else {
                val file = File(node.pathOrUri)
                if (!file.deleteRecursively()) error("Failed to delete ${node.name}")
            }
        }
    }

    suspend fun searchInWorkspace(
        nodes: List<FileNode>,
        query: String,
        caseSensitive: Boolean,
        useRegex: Boolean,
    ): List<SearchHit> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val regex = if (useRegex) {
            runCatching {
                Regex(query, if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE))
            }.getOrNull() ?: return@withContext emptyList()
        } else null

        val hits = mutableListOf<SearchHit>()
        val queue = ArrayDeque<FileNode>()
        queue.addAll(nodes)
        while (queue.isNotEmpty() && hits.size < 250) {
            val node = queue.removeFirst()
            if (node.isDirectory) {
                queue.addAll(0, node.children)
            } else if (node.sizeBytes <= 512_000L) {
                val content = readFileText(node.pathOrUri, node.isSaf).getOrNull() ?: continue
                val lines = content.lines()
                for ((idx, line) in lines.withIndex()) {
                    if (hits.size >= 250) break
                    if (regex != null) {
                        val match = regex.find(line)
                        if (match != null) {
                            hits.add(
                                SearchHit(
                                    fileNode = node,
                                    lineNumber = idx + 1,
                                    linePreview = line.trim().take(120),
                                    matchStart = match.range.first,
                                    matchEnd = match.range.last + 1,
                                )
                            )
                        }
                    } else {
                        val pos = line.indexOf(query, ignoreCase = !caseSensitive)
                        if (pos >= 0) {
                            hits.add(
                                SearchHit(
                                    fileNode = node,
                                    lineNumber = idx + 1,
                                    linePreview = line.trim().take(120),
                                    matchStart = pos,
                                    matchEnd = pos + query.length,
                                )
                            )
                        }
                    }
                }
            }
        }
        hits
    }

    private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "json" -> "application/json"
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js" -> "application/javascript"
        "md" -> "text/markdown"
        else -> "text/plain"
    }

    private fun scaffoldTemplate(root: File, name: String, template: ProjectTemplateId) {
        File(root, ".gitignore").writeText(".DS_Store\nbuild/\n*.tmp\n.env\n", Charsets.UTF_8)
        when (template) {
            ProjectTemplateId.BLANK -> {
                File(root, "README.md").writeText("# $name\n\nCreated with MonoCodes.\n", Charsets.UTF_8)
            }
            ProjectTemplateId.KOTLIN -> {
                val src = File(root, "src").apply { mkdirs() }
                File(src, "Main.kt").writeText(
                    """
                    |package app
                    |
                    |data class Task(val id: Int, val title: String, val done: Boolean = false)
                    |
                    |fun main() {
                    |    val tasks = listOf(
                    |        Task(1, "Initialize MonoCodes workspace", true),
                    |        Task(2, "Write Kotlin module", false),
                    |    )
                    |    tasks.forEach { println("[${'$'}{if (it.done) "x" else " "}] ${'$'}{it.title}") }
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "README.md").writeText("# $name (Kotlin)\n", Charsets.UTF_8)
            }
            ProjectTemplateId.PYTHON -> {
                File(root, "main.py").writeText(
                    """
                    |from utils import format_banner
                    |
                    |def main() -> None:
                    |    print(format_banner("$name"))
                    |
                    |if __name__ == "__main__":
                    |    main()
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "utils.py").writeText(
                    """
                    |def format_banner(title: str) -> str:
                    |    border = "=" * (len(title) + 4)
                    |    return f"{border}\n| {title} |\n{border}"
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "requirements.txt").writeText("# Add Python packages here\n", Charsets.UTF_8)
            }
            ProjectTemplateId.WEB -> {
                File(root, "index.html").writeText(
                    """
                    |<!DOCTYPE html>
                    |<html lang="en">
                    |<head>
                    |  <meta charset="UTF-8" />
                    |  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                    |  <title>$name</title>
                    |  <link rel="stylesheet" href="styles.css" />
                    |</head>
                    |<body>
                    |  <main class="shell">
                    |    <h1>$name</h1>
                    |    <p id="status">Ready.</p>
                    |    <button id="actionBtn">Run Check</button>
                    |  </main>
                    |  <script src="app.js"></script>
                    |</body>
                    |</html>
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "styles.css").writeText(
                    """
                    |body {
                    |  background: #09090b;
                    |  color: #f4f4f6;
                    |  font-family: system-ui, sans-serif;
                    |  padding: 24px;
                    |}
                    |.shell {
                    |  border: 1px solid #272730;
                    |  padding: 20px;
                    |  border-radius: 8px;
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "app.js").writeText(
                    """
                    |document.getElementById("actionBtn")?.addEventListener("click", () => {
                    |  const el = document.getElementById("status");
                    |  if (el) el.textContent = "Checked at " + new Date().toISOString();
                    |});
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
            }
            ProjectTemplateId.TYPESCRIPT -> {
                File(root, "index.ts").writeText(
                    """
                    |interface WorkspaceConfig {
                    |  name: string;
                    |  strict: boolean;
                    |}
                    |
                    |const config: WorkspaceConfig = {
                    |  name: "$name",
                    |  strict: true,
                    |};
                    |
                    |export function describe(cfg: WorkspaceConfig): string {
                    |  return `${'$'}{cfg.name} (strict=${'$'}{cfg.strict})`;
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "tsconfig.json").writeText(
                    "{\n  \"compilerOptions\": {\n    \"target\": \"ES2022\",\n    \"strict\": true\n  }\n}\n",
                    Charsets.UTF_8,
                )
            }
            ProjectTemplateId.C_CPP -> {
                File(root, "main.c").writeText(
                    """
                    |#include <stdio.h>
                    |
                    |int main(void) {
                    |    printf("MonoCodes C workspace: %s\n", "$name");
                    |    return 0;
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                File(root, "Makefile").writeText("all:\n\tcc -Wall -O2 main.c -o app\n", Charsets.UTF_8)
            }
            ProjectTemplateId.RUST -> {
                val src = File(root, "src").apply { mkdirs() }
                File(root, "Cargo.toml").writeText(
                    "[package]\nname = \"${name.lowercase().replace(' ', '_')}\"\nversion = \"0.1.0\"\nedition = \"2021\"\n",
                    Charsets.UTF_8,
                )
                File(src, "main.rs").writeText(
                    """
                    |fn main() {
                    |    println!("MonoCodes Rust workspace: $name");
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
            }
            ProjectTemplateId.GO -> {
                File(root, "go.mod").writeText("module monocodes.local/${name.lowercase().replace(' ', '_')}\n\ngo 1.22\n", Charsets.UTF_8)
                File(root, "main.go").writeText(
                    """
                    |package main
                    |
                    |import "fmt"
                    |
                    |func main() {
                    |	fmt.Println("MonoCodes Go workspace:", "$name")
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
            }
            ProjectTemplateId.PHP -> {
                File(root, "index.php").writeText(
                    "<?php\n\ndeclare(strict_types=1);\n\necho \"MonoCodes PHP: $name\\n\";\n",
                    Charsets.UTF_8,
                )
            }
            ProjectTemplateId.JAVA -> {
                File(root, "Main.java").writeText(
                    """
                    |public class Main {
                    |    public static void main(String[] args) {
                    |        System.out.println("MonoCodes Java: $name");
                    |    }
                    |}
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
            }
        }
    }
}
