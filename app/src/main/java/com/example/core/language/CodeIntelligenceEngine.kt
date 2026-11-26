package com.example.core.language

import com.example.domain.model.CompletionItem
import com.example.domain.model.CompletionKind
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LanguageId
import com.example.domain.model.SnippetDefinition
import com.example.domain.model.SymbolDef
import org.json.JSONArray
import org.json.JSONObject

object CodeIntelligenceEngine {

    fun analyzeDiagnostics(text: String, language: LanguageId): List<DiagnosticItem> {
        if (text.isBlank()) return emptyList()
        val diagnostics = mutableListOf<DiagnosticItem>()

        // 1. Real JSON structural validation
        if (language == LanguageId.JSON) {
            val trimmed = text.trim()
            try {
                if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
            } catch (e: Exception) {
                val msg = e.message ?: "Invalid JSON syntax"
                val lineGuess = Regex("character (\\d+)").find(msg)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { charPos ->
                    text.take(charPos.coerceAtMost(text.length)).count { it == '\n' } + 1
                } ?: 1
                diagnostics.add(
                    DiagnosticItem(
                        line = lineGuess,
                        column = 1,
                        message = msg,
                        severity = DiagnosticSeverity.ERROR,
                        source = "JSON Parser",
                    )
                )
            }
        }

        // 2. Bracket & quote balance analysis across lines
        val stack = ArrayDeque<Triple<Char, Int, Int>>() // char, line, col
        val pairs = mapOf('(' to ')', '{' to '}', '[' to ']')
        val closingToOpening = mapOf(')' to '(', '}' to '{', ']' to '[')
        val lines = text.lines()

        for ((lineIdx, line) in lines.withIndex()) {
            val lineNum = lineIdx + 1
            // Check TODO / FIXME markers
            val todoIdx = line.indexOf("TODO").takeIf { it >= 0 } ?: line.indexOf("FIXME")
            if (todoIdx >= 0) {
                diagnostics.add(
                    DiagnosticItem(
                        line = lineNum,
                        column = todoIdx + 1,
                        message = line.substring(todoIdx).trim().take(80),
                        severity = DiagnosticSeverity.INFO,
                        source = "MonoAnalyzer",
                    )
                )
            }

            if (language == LanguageId.MARKDOWN || language == LanguageId.PLAIN_TEXT) continue

            var i = 0
            var inSingle = false
            var inDouble = false
            while (i < line.length) {
                val ch = line[i]
                if (!inSingle && !inDouble) {
                    if (ch == '/' && i + 1 < line.length && line[i + 1] == '/') break
                    if (ch == '#' && language in setOf(LanguageId.PYTHON, LanguageId.SHELL)) break
                }
                if (ch == '\\' && (inSingle || inDouble)) {
                    i += 2
                    continue
                }
                if (ch == '"' && !inSingle) {
                    inDouble = !inDouble
                } else if (ch == '\'' && !inDouble && language != LanguageId.RUST) {
                    inSingle = !inSingle
                } else if (!inSingle && !inDouble) {
                    if (ch in pairs) {
                        stack.addLast(Triple(ch, lineNum, i + 1))
                    } else if (ch in closingToOpening) {
                        val expectedOpen = closingToOpening.getValue(ch)
                        val top = stack.lastOrNull()
                        if (top == null || top.first != expectedOpen) {
                            diagnostics.add(
                                DiagnosticItem(
                                    line = lineNum,
                                    column = i + 1,
                                    message = "Unmatched closing '$ch'",
                                    severity = DiagnosticSeverity.ERROR,
                                    source = "BracketAnalyzer",
                                )
                            )
                        } else {
                            stack.removeLast()
                        }
                    }
                }
                i++
            }
            if (inDouble && language != LanguageId.HTML && language != LanguageId.XML) {
                diagnostics.add(
                    DiagnosticItem(
                        line = lineNum,
                        column = line.length.coerceAtLeast(1),
                        message = "Unclosed string literal",
                        severity = DiagnosticSeverity.ERROR,
                        source = "LexAnalyzer",
                    )
                )
            }
        }

        while (stack.isNotEmpty()) {
            val (ch, lineNum, col) = stack.removeLast()
            diagnostics.add(
                DiagnosticItem(
                    line = lineNum,
                    column = col,
                    message = "Unclosed '$ch'",
                    severity = DiagnosticSeverity.ERROR,
                    source = "BracketAnalyzer",
                )
            )
        }

        return diagnostics.sortedWith(compareBy({ it.severity.ordinal }, { it.line }))
    }

    fun extractSymbols(text: String, language: LanguageId): List<SymbolDef> {
        if (text.isBlank()) return emptyList()
        val symbols = mutableListOf<SymbolDef>()
        val lines = text.lines()

        val patterns: List<Pair<String, Regex>> = when (language) {
            LanguageId.KOTLIN -> listOf(
                "class" to Regex("""\b(?:data\s+|sealed\s+|open\s+)?(class|interface|object|enum\s+class)\s+([A-Za-z_]\w*)"""),
                "fun" to Regex("""\b(?:suspend\s+)?fun\s+(?:<[^>]+>\s*)?([A-Za-z_]\w*)\s*\("""),
                "prop" to Regex("""^\s*(?:val|var)\s+([A-Za-z_]\w*)"""),
            )
            LanguageId.JAVA -> listOf(
                "class" to Regex("""\b(class|interface|enum|record)\s+([A-Za-z_]\w*)"""),
                "method" to Regex("""\b(?:public|private|protected|static|final|\s)+[\w<>\[\]]+\s+([A-Za-z_]\w*)\s*\("""),
            )
            LanguageId.PYTHON -> listOf(
                "class" to Regex("""^\s*class\s+([A-Za-z_]\w*)"""),
                "def" to Regex("""^\s*(?:async\s+)?def\s+([A-Za-z_]\w*)\s*\("""),
            )
            LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> listOf(
                "class" to Regex("""\b(class|interface|type|enum)\s+([A-Za-z_]\w*)"""),
                "fn" to Regex("""\b(?:async\s+)?function\s+([A-Za-z_]\w*)\s*\("""),
                "const" to Regex("""^\s*(?:export\s+)?(?:const|let|var)\s+([A-Za-z_]\w*)"""),
            )
            LanguageId.RUST -> listOf(
                "type" to Regex("""\b(struct|enum|trait|impl)\s+([A-Za-z_]\w*)"""),
                "fn" to Regex("""\b(?:pub\s+)?(?:async\s+)?fn\s+([A-Za-z_]\w*)"""),
            )
            LanguageId.GO -> listOf(
                "type" to Regex("""\btype\s+([A-Za-z_]\w*)\s+(?:struct|interface)"""),
                "func" to Regex("""\bfunc\s+(?:\([^)]+\)\s*)?([A-Za-z_]\w*)\s*\("""),
            )
            LanguageId.C, LanguageId.CPP -> listOf(
                "struct" to Regex("""\b(struct|class|enum)\s+([A-Za-z_]\w*)"""),
                "fn" to Regex("""^[A-Za-z_][\w:*&<>\s]+\s+([A-Za-z_]\w*)\s*\([^;]*\)\s*\{?"""),
            )
            LanguageId.PHP -> listOf(
                "class" to Regex("""\b(class|interface|trait)\s+([A-Za-z_]\w*)"""),
                "fn" to Regex("""\bfunction\s+([A-Za-z_]\w*)\s*\("""),
            )
            LanguageId.MARKDOWN -> listOf(
                "heading" to Regex("""^(#{1,4})\s+(.+)$"""),
            )
            else -> emptyList()
        }

        for ((idx, line) in lines.withIndex()) {
            for ((kind, regex) in patterns) {
                val match = regex.find(line) ?: continue
                val name = match.groupValues.lastOrNull { it.isNotBlank() } ?: continue
                symbols.add(
                    SymbolDef(
                        name = name.trim(),
                        kind = kind,
                        line = idx + 1,
                        detail = line.trim().take(60),
                    )
                )
                break
            }
        }
        return symbols
    }

    fun getCompletions(
        text: String,
        cursorOffset: Int,
        language: LanguageId,
        extensionSnippets: List<SnippetDefinition>,
    ): List<CompletionItem> {
        val safeCursor = cursorOffset.coerceIn(0, text.length)
        var start = safeCursor
        while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] == '_')) {
            start--
        }
        val prefix = text.substring(start, safeCursor)
        if (prefix.length < 1) return emptyList()

        val items = linkedMapOf<String, CompletionItem>()

        // 1. Snippets (built-in + enabled extensions)
        val allSnippets = LanguageRegistry.builtInSnippetsFor(language) +
            extensionSnippets.filter { it.language.equals(language.name, ignoreCase = true) || it.language == "*" }
        for (snippet in allSnippets) {
            if (snippet.trigger.startsWith(prefix, ignoreCase = true)) {
                items["sn:${snippet.trigger}"] = CompletionItem(
                    label = snippet.trigger,
                    insertText = snippet.body,
                    detail = snippet.description,
                    kind = CompletionKind.SNIPPET,
                )
            }
        }

        // 2. Symbols & identifiers in current file
        val symbolDefs = extractSymbols(text, language)
        for (sym in symbolDefs) {
            if (sym.name.startsWith(prefix, ignoreCase = true) && sym.name != prefix) {
                items["sym:${sym.name}"] = CompletionItem(
                    label = sym.name,
                    insertText = sym.name,
                    detail = "${sym.kind} · line ${sym.line}",
                    kind = CompletionKind.SYMBOL,
                )
            }
        }

        // 3. Keywords & Types
        for (kw in LanguageRegistry.keywordsFor(language)) {
            if (kw.startsWith(prefix, ignoreCase = true) && kw != prefix) {
                items.putIfAbsent(
                    "kw:$kw",
                    CompletionItem(label = kw, insertText = kw, detail = "${language.displayName} keyword", kind = CompletionKind.KEYWORD)
                )
            }
        }
        for (tp in LanguageRegistry.typesFor(language)) {
            if (tp.startsWith(prefix, ignoreCase = true) && tp != prefix) {
                items.putIfAbsent(
                    "ty:$tp",
                    CompletionItem(label = tp, insertText = tp, detail = "${language.displayName} type", kind = CompletionKind.TYPE)
                )
            }
        }

        // 4. Local words in file
        val wordRegex = Regex("""\b[A-Za-z_][A-Za-z0-9_]{2,}\b""")
        for (match in wordRegex.findAll(text.take(25_000))) {
            val w = match.value
            if (w != prefix && w.startsWith(prefix, ignoreCase = true)) {
                items.putIfAbsent(
                    "sym:$w",
                    CompletionItem(label = w, insertText = w, detail = "identifier", kind = CompletionKind.SYMBOL)
                )
            }
            if (items.size >= 18) break
        }

        return items.values.take(16)
    }

    fun formatCode(text: String, language: LanguageId, tabSize: Int, useSpaces: Boolean): Result<String> {
        return when (language) {
            LanguageId.JSON -> runCatching {
                val trimmed = text.trim()
                if (trimmed.startsWith("[")) {
                    JSONArray(trimmed).toString(tabSize)
                } else {
                    JSONObject(trimmed).toString(tabSize)
                }
            }
            LanguageId.PYTHON, LanguageId.MARKDOWN, LanguageId.PLAIN_TEXT -> Result.success(
                text.lines().joinToString("\n") { it.trimEnd() }
            )
            else -> Result.success(formatBraceLanguage(text, tabSize, useSpaces))
        }
    }

    private fun formatBraceLanguage(text: String, tabSize: Int, useSpaces: Boolean): String {
        val unit = if (useSpaces) " ".repeat(tabSize) else "\t"
        var indent = 0
        val out = StringBuilder()
        val lines = text.lines()
        for ((idx, rawLine) in lines.withIndex()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (idx < lines.lastIndex) out.append('\n')
                continue
            }
            val startsWithClose = trimmed.startsWith("}") || trimmed.startsWith("]") || trimmed.startsWith(")")
            val effectiveIndent = if (startsWithClose) (indent - 1).coerceAtLeast(0) else indent
            out.append(unit.repeat(effectiveIndent)).append(trimmed)
            if (idx < lines.lastIndex) out.append('\n')

            val opens = trimmed.count { it == '{' }
            val closes = trimmed.count { it == '}' }
            indent = (indent + opens - closes).coerceAtLeast(0)
        }
        return out.toString()
    }
}
