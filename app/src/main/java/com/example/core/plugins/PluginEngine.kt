package com.example.core.plugins

import com.example.data.local.PluginDao
import com.example.data.local.PluginEntity
import com.example.domain.model.CaseTransformMode
import com.example.domain.model.ColorLiteralHit
import com.example.domain.model.DataGenKind
import com.example.domain.model.FileNode
import com.example.domain.model.LanguageId
import com.example.domain.model.PluginId
import com.example.domain.model.TodoHit
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class PluginEngine(private val pluginDao: PluginDao) {

    val bundledPlugins: List<PluginEntity> = listOf(
        PluginEntity(
            id = PluginId.AUTO_CLOSE_PAIRS.rawId,
            name = "Auto-Close Brackets & Quotes",
            category = "Editor",
            summary = "Automatically inserts matching ), }, ], \", and ' pairs around the cursor when typing.",
            shortcutHint = "Auto",
            isEnabled = true,
            sortOrder = 1,
        ),
        PluginEntity(
            id = PluginId.COMMENT_TOGGLE.rawId,
            name = "Smart Line Commenter",
            category = "Editor",
            summary = "Toggles // or # comments on the active line using the file's language syntax.",
            shortcutHint = "Ctrl+/",
            isEnabled = true,
            sortOrder = 2,
        ),
        PluginEntity(
            id = PluginId.LINE_OPERATIONS.rawId,
            name = "Line Duplicator & Mover",
            category = "Refactor",
            summary = "Duplicate the current line, move lines up/down, or delete lines with one tap.",
            shortcutHint = "Ctrl+D / Alt+↑↓",
            isEnabled = true,
            sortOrder = 3,
        ),
        PluginEntity(
            id = PluginId.JSON_POWER_TOOLS.rawId,
            name = "JSON Minify & Key Sorter",
            category = "Formatter",
            summary = "Compacts JSON into a single line or sorts all object keys alphabetically.",
            shortcutHint = "Plugin Bar",
            isEnabled = true,
            sortOrder = 4,
        ),
        PluginEntity(
            id = PluginId.TODO_TRACKER.rawId,
            name = "Workspace TODO & FIXME Tracker",
            category = "Productivity",
            summary = "Scans every file in the active workspace for TODO, FIXME, HACK, and NOTE markers.",
            shortcutHint = "Scan",
            isEnabled = true,
            sortOrder = 5,
        ),
        PluginEntity(
            id = PluginId.DATA_GENERATOR.rawId,
            name = "UUID, Timestamp & Stub Generator",
            category = "Generator",
            summary = "Inserts real UUID v4s, ISO-8601 UTC timestamps, Unix epochs, JSON objects, or placeholder copy.",
            shortcutHint = "Insert",
            isEnabled = true,
            sortOrder = 6,
        ),
        PluginEntity(
            id = PluginId.CASE_TRANSFORMER.rawId,
            name = "Case & Line Transformer",
            category = "Refactor",
            summary = "Converts identifier at cursor between camelCase, snake_case, PascalCase, kebab-case, or sorts lines.",
            shortcutHint = "Transform",
            isEnabled = true,
            sortOrder = 7,
        ),
        PluginEntity(
            id = PluginId.COLOR_REGEX_INSPECTOR.rawId,
            name = "Hex Color & Regex Inspector",
            category = "Inspector",
            summary = "Detects #RRGGBB / 0xAARRGGBB color literals in code with live swatches and regex match counting.",
            shortcutHint = "Live",
            isEnabled = true,
            sortOrder = 8,
        ),
        PluginEntity(
            id = PluginId.MARKDOWN_PREVIEW.rawId,
            name = "Markdown Live Preview",
            category = "Preview",
            summary = "Renders .md files cleanly side-by-side or full-pane in native Compose typography.",
            shortcutHint = "MD Preview",
            isEnabled = true,
            sortOrder = 9,
        ),
        PluginEntity(
            id = PluginId.WHITESPACE_TRIMMER.rawId,
            name = "Trim Trailing Whitespace on Save",
            category = "Hygiene",
            summary = "Automatically strips trailing spaces on every line and normalizes a final newline when saving.",
            shortcutHint = "On Save",
            isEnabled = true,
            sortOrder = 10,
        ),
    )

    suspend fun seedBundledPlugins() {
        pluginDao.insertIfAbsent(bundledPlugins)
    }

    suspend fun setEnabled(id: String, enabled: Boolean) {
        pluginDao.setEnabled(id, enabled)
    }

    companion object {
        fun tryAutoClosePair(previousText: String, newText: String, newCursor: Int): Pair<String, Int>? {
            if (newText.length != previousText.length + 1) return null
            val insertedPos = (newCursor - 1).coerceIn(0, newText.lastIndex)
            val insertedChar = newText[insertedPos]
            val closing = when (insertedChar) {
                '(' -> ')'
                '{' -> '}'
                '[' -> ']'
                '"' -> '"'
                '\'' -> '\''
                else -> return null
            }
            val nextChar = newText.getOrNull(insertedPos + 1)
            if (nextChar != null && !nextChar.isWhitespace() && nextChar !in listOf(')', '}', ']', ',', ';')) {
                return null
            }
            val updated = newText.substring(0, insertedPos + 1) + closing + newText.substring(insertedPos + 1)
            return updated to (insertedPos + 1)
        }

        fun toggleLineComment(text: String, cursor: Int, language: LanguageId): Pair<String, Int> {
            val token = when (language) {
                LanguageId.PYTHON, LanguageId.SHELL -> "#"
                else -> "//"
            }
            val lines = text.split('\n').toMutableList()
            val safeCursor = cursor.coerceIn(0, text.length)
            val lineIdx = text.substring(0, safeCursor).count { it == '\n' }.coerceIn(0, lines.lastIndex)
            val line = lines[lineIdx]
            val leading = line.takeWhile { it == ' ' || it == '\t' }
            val rest = line.drop(leading.length)
            val delta: Int
            lines[lineIdx] = if (rest.startsWith("$token ")) {
                delta = -(token.length + 1)
                leading + rest.removePrefix("$token ")
            } else if (rest.startsWith(token)) {
                delta = -token.length
                leading + rest.removePrefix(token)
            } else {
                delta = token.length + 1
                "$leading$token $rest"
            }
            val updated = lines.joinToString("\n")
            return updated to (safeCursor + delta).coerceIn(0, updated.length)
        }

        fun duplicateLine(text: String, cursor: Int): Pair<String, Int> {
            val lines = text.split('\n').toMutableList()
            val safeCursor = cursor.coerceIn(0, text.length)
            val lineIdx = text.substring(0, safeCursor).count { it == '\n' }.coerceIn(0, lines.lastIndex)
            val line = lines[lineIdx]
            lines.add(lineIdx + 1, line)
            val updated = lines.joinToString("\n")
            return updated to (safeCursor + line.length + 1).coerceIn(0, updated.length)
        }

        fun moveLine(text: String, cursor: Int, moveUp: Boolean): Pair<String, Int> {
            val lines = text.split('\n').toMutableList()
            val safeCursor = cursor.coerceIn(0, text.length)
            val lineIdx = text.substring(0, safeCursor).count { it == '\n' }.coerceIn(0, lines.lastIndex)
            val targetIdx = if (moveUp) lineIdx - 1 else lineIdx + 1
            if (targetIdx !in lines.indices) return text to safeCursor

            val currentLine = lines[lineIdx]
            val swappedLine = lines[targetIdx]
            lines[lineIdx] = swappedLine
            lines[targetIdx] = currentLine
            val updated = lines.joinToString("\n")
            val newCursor = if (moveUp) {
                (safeCursor - swappedLine.length - 1).coerceIn(0, updated.length)
            } else {
                (safeCursor + swappedLine.length + 1).coerceIn(0, updated.length)
            }
            return updated to newCursor
        }

        fun deleteLine(text: String, cursor: Int): Pair<String, Int> {
            val lines = text.split('\n').toMutableList()
            if (lines.size <= 1) return "" to 0
            val safeCursor = cursor.coerceIn(0, text.length)
            val lineIdx = text.substring(0, safeCursor).count { it == '\n' }.coerceIn(0, lines.lastIndex)
            lines.removeAt(lineIdx)
            val updated = lines.joinToString("\n")
            var offset = 0
            for (i in 0 until lineIdx.coerceAtMost(lines.size)) {
                offset += lines[i].length + 1
            }
            return updated to offset.coerceIn(0, updated.length)
        }

        fun minifyJson(text: String): Result<String> = runCatching {
            val trimmed = text.trim()
            if (trimmed.startsWith("[")) JSONArray(trimmed).toString() else JSONObject(trimmed).toString()
        }

        fun sortJsonKeys(text: String, indentSpaces: Int): Result<String> = runCatching {
            val trimmed = text.trim()
            val sorted = sortJsonValue(if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed))
            when (sorted) {
                is JSONObject -> sorted.toString(indentSpaces)
                is JSONArray -> sorted.toString(indentSpaces)
                else -> trimmed
            }
        }

        private fun sortJsonValue(value: Any?): Any? = when (value) {
            is JSONObject -> {
                val out = JSONObject()
                value.keys().asSequence().sorted().forEach { k ->
                    out.put(k, sortJsonValue(value.get(k)))
                }
                out
            }
            is JSONArray -> {
                val out = JSONArray()
                for (i in 0 until value.length()) out.put(sortJsonValue(value.get(i)))
                out
            }
            else -> value
        }

        fun generateData(kind: DataGenKind): String = when (kind) {
            DataGenKind.UUID -> UUID.randomUUID().toString()
            DataGenKind.ISO_TIMESTAMP -> {
                val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                fmt.timeZone = TimeZone.getTimeZone("UTC")
                fmt.format(Date())
            }
            DataGenKind.UNIX_EPOCH -> (System.currentTimeMillis() / 1000L).toString()
            DataGenKind.JSON_OBJECT -> "{\n  \"id\": \"${UUID.randomUUID()}\",\n  \"active\": true,\n  \"count\": 1\n}"
            DataGenKind.LOREM -> "Deterministic offline-first developer workspace sample payload."
        }

        fun transformCaseAtCursor(text: String, cursor: Int, mode: CaseTransformMode): Pair<String, Int> {
            if (mode == CaseTransformMode.SORT_LINES) {
                val sorted = text.lines().sorted().joinToString("\n")
                return sorted to cursor.coerceIn(0, sorted.length)
            }
            val safe = cursor.coerceIn(0, text.length)
            var start = safe
            while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] == '_' || text[start - 1] == '-')) {
                start--
            }
            var end = safe
            while (end < text.length && (text[end].isLetterOrDigit() || text[end] == '_' || text[end] == '-')) {
                end++
            }
            if (start >= end) return text to safe

            val token = text.substring(start, end)
            val words = splitIdentifierWords(token)
            if (words.isEmpty()) return text to safe

            val replacement = when (mode) {
                CaseTransformMode.CAMEL -> words.mapIndexed { idx, w ->
                    if (idx == 0) w.lowercase() else w.lowercase().replaceFirstChar { it.uppercase() }
                }.joinToString("")
                CaseTransformMode.PASCAL -> words.joinToString("") { w ->
                    w.lowercase().replaceFirstChar { it.uppercase() }
                }
                CaseTransformMode.SNAKE -> words.joinToString("_") { it.lowercase() }
                CaseTransformMode.UPPER_SNAKE -> words.joinToString("_") { it.uppercase() }
                CaseTransformMode.KEBAB -> words.joinToString("-") { it.lowercase() }
                CaseTransformMode.SORT_LINES -> token
            }
            val updated = text.replaceRange(start, end, replacement)
            return updated to (start + replacement.length)
        }

        private fun splitIdentifierWords(input: String): List<String> {
            return input
                .replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
                .split('_', '-', ' ')
                .filter { it.isNotBlank() }
        }

        fun extractColorLiterals(text: String): List<ColorLiteralHit> {
            val hits = mutableListOf<ColorLiteralHit>()
            val hexRegex = Regex("""(?:#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})\b)|(?:\b0x([0-9A-Fa-f]{8})\b)""")
            for ((idx, line) in text.lines().withIndex()) {
                for (match in hexRegex.findAll(line)) {
                    val rawHex = match.groupValues[1].ifEmpty { match.groupValues[2] }
                    val argbLong = when (rawHex.length) {
                        6 -> ("FF$rawHex").toLongOrNull(16)
                        8 -> rawHex.toLongOrNull(16)
                        else -> null
                    } ?: continue
                    hits.add(
                        ColorLiteralHit(
                            line = idx + 1,
                            hexText = match.value,
                            argbInt = argbLong.toInt(),
                        )
                    )
                    if (hits.size >= 40) return hits
                }
            }
            return hits
        }

        fun trimTrailingWhitespace(text: String): String {
            if (text.isEmpty()) return text
            val trimmed = text.lines().joinToString("\n") { it.trimEnd() }
            return if (trimmed.endsWith("\n")) trimmed else "$trimmed\n"
        }

        suspend fun scanTodosInFiles(
            nodes: List<FileNode>,
            readText: suspend (FileNode) -> String?,
        ): List<TodoHit> {
            val todoRegex = Regex("""\b(TODO|FIXME|HACK|NOTE)\b[:\s-]*(.*)""")
            val results = mutableListOf<TodoHit>()
            val queue = ArrayDeque<FileNode>()
            queue.addAll(nodes)
            while (queue.isNotEmpty() && results.size < 150) {
                val node = queue.removeFirst()
                if (node.isDirectory) {
                    queue.addAll(0, node.children)
                } else if (node.sizeBytes <= 512_000L) {
                    val content = readText(node) ?: continue
                    content.lines().forEachIndexed { idx, line ->
                        if (results.size >= 150) return@forEachIndexed
                        val m = todoRegex.find(line) ?: return@forEachIndexed
                        results.add(
                            TodoHit(
                                fileNode = node,
                                line = idx + 1,
                                tag = m.groupValues[1],
                                text = m.groupValues[2].trim().ifEmpty { line.trim() }.take(100),
                            )
                        )
                    }
                }
            }
            return results
        }
    }
}
