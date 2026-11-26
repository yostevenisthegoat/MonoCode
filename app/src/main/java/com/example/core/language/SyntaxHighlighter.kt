package com.example.core.language

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.domain.model.FoldRegion
import com.example.domain.model.LanguageId
import com.example.ui.theme.MonoPalette

object SyntaxHighlighter {

    private const val MAX_HIGHLIGHT_CHARS = 60_000

    fun highlight(
        text: String,
        language: LanguageId,
        palette: MonoPalette,
    ): AnnotatedString {
        if (text.isEmpty() || language == LanguageId.PLAIN_TEXT || text.length > MAX_HIGHLIGHT_CHARS) {
            return AnnotatedString(text)
        }

        val keywords = LanguageRegistry.keywordsFor(language)
        val types = LanguageRegistry.typesFor(language)
        val kwStyle = SpanStyle(color = palette.syntaxKeyword, fontWeight = FontWeight.SemiBold)
        val typeStyle = SpanStyle(color = palette.syntaxType, fontWeight = FontWeight.Medium)
        val strStyle = SpanStyle(color = palette.syntaxString)
        val numStyle = SpanStyle(color = palette.syntaxNumber)
        val commentStyle = SpanStyle(color = palette.syntaxComment, fontStyle = FontStyle.Italic)
        val annStyle = SpanStyle(color = palette.syntaxAnnotation)
        val fnStyle = SpanStyle(color = palette.syntaxFunction)
        val punctStyle = SpanStyle(color = palette.syntaxPunctuation)

        return buildAnnotatedString {
            append(text)
            val n = text.length
            var i = 0

            val supportsHashComment = language in setOf(
                LanguageId.PYTHON, LanguageId.SHELL, LanguageId.PHP, LanguageId.C, LanguageId.CPP
            )
            val supportsSlashComment = language !in setOf(LanguageId.PYTHON, LanguageId.HTML, LanguageId.XML, LanguageId.MARKDOWN)
            val isMarkup = language == LanguageId.HTML || language == LanguageId.XML

            while (i < n) {
                val c = text[i]

                // Line comments // or # (for Python/Shell)
                if (supportsSlashComment && c == '/' && i + 1 < n && text[i + 1] == '/') {
                    val start = i
                    while (i < n && text[i] != '\n') i++
                    addStyle(commentStyle, start, i)
                    continue
                }
                if (supportsHashComment && c == '#' && language != LanguageId.C && language != LanguageId.CPP) {
                    val start = i
                    while (i < n && text[i] != '\n') i++
                    addStyle(commentStyle, start, i)
                    continue
                }
                // C/C++ preprocessor directives (#include, #define)
                if ((language == LanguageId.C || language == LanguageId.CPP) && c == '#') {
                    val start = i
                    while (i < n && text[i] != '\n') i++
                    addStyle(annStyle, start, i)
                    continue
                }

                // Block comments /* ... */
                if (supportsSlashComment && c == '/' && i + 1 < n && text[i + 1] == '*') {
                    val start = i
                    i += 2
                    while (i + 1 < n && !(text[i] == '*' && text[i + 1] == '/')) i++
                    i = (i + 2).coerceAtMost(n)
                    addStyle(commentStyle, start, i)
                    continue
                }

                // HTML / XML comments <!-- ... -->
                if (isMarkup && c == '<' && i + 3 < n && text.startsWith("<!--", i)) {
                    val start = i
                    val endIdx = text.indexOf("-->", i + 4)
                    i = if (endIdx == -1) n else endIdx + 3
                    addStyle(commentStyle, start, i)
                    continue
                }

                // Strings "..." or '...' or `...`
                if (c == '"' || c == '\'' || (c == '`' && language in setOf(LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT, LanguageId.GO, LanguageId.KOTLIN))) {
                    val quote = c
                    val start = i
                    i++
                    while (i < n) {
                        val ch = text[i]
                        if (ch == '\\' && i + 1 < n) {
                            i += 2
                            continue
                        }
                        if (ch == quote) {
                            i++
                            break
                        }
                        if (ch == '\n' && quote != '`') break
                        i++
                    }
                    // JSON keys get distinct highlight if followed by ':'
                    if (language == LanguageId.JSON) {
                        var peek = i
                        while (peek < n && (text[peek] == ' ' || text[peek] == '\t')) peek++
                        if (peek < n && text[peek] == ':') {
                            addStyle(typeStyle, start, i)
                        } else {
                            addStyle(strStyle, start, i)
                        }
                    } else {
                        addStyle(strStyle, start, i)
                    }
                    continue
                }

                // Annotations @Entity, @Composable
                if (c == '@' && i + 1 < n && (text[i + 1].isLetter() || text[i + 1] == '_')) {
                    val start = i
                    i++
                    while (i < n && (text[i].isLetterOrDigit() || text[i] == '_')) i++
                    addStyle(annStyle, start, i)
                    continue
                }

                // Markup tags <div, </div
                if (isMarkup && c == '<') {
                    val start = i
                    i++
                    if (i < n && text[i] == '/') i++
                    while (i < n && (text[i].isLetterOrDigit() || text[i] == '-' || text[i] == '_' || text[i] == ':')) i++
                    addStyle(kwStyle, start, i)
                    continue
                }

                // Numbers
                if (c.isDigit()) {
                    val start = i
                    if (c == '0' && i + 1 < n && (text[i + 1] == 'x' || text[i + 1] == 'X' || text[i + 1] == 'b')) {
                        i += 2
                    }
                    while (i < n && (text[i].isLetterOrDigit() || text[i] == '.' || text[i] == '_')) i++
                    addStyle(numStyle, start, i)
                    continue
                }

                // Identifiers & keywords
                if (c.isLetter() || c == '_') {
                    val start = i
                    while (i < n && (text[i].isLetterOrDigit() || text[i] == '_')) i++
                    val word = text.substring(start, i)
                    when {
                        word in keywords -> addStyle(kwStyle, start, i)
                        word in types -> addStyle(typeStyle, start, i)
                        i < n && text[i] == '(' -> addStyle(fnStyle, start, i)
                        word.firstOrNull()?.isUpperCase() == true -> addStyle(typeStyle, start, i)
                    }
                    continue
                }

                // Punctuation / braces
                if (c in "{}()[].,;:+-*/%=&|!<>?") {
                    addStyle(punctStyle, i, i + 1)
                }
                i++
            }
        }
    }

    fun findMatchingBracket(text: String, cursorIndex: Int): Pair<Int, Int>? {
        if (text.isEmpty()) return null
        val checkIndices = listOf(cursorIndex, cursorIndex - 1).filter { it in text.indices }
        val openChars = mapOf('(' to ')', '{' to '}', '[' to ']')
        val closeChars = mapOf(')' to '(', '}' to '{', ']' to '[')

        for (idx in checkIndices) {
            val ch = text[idx]
            if (ch in openChars) {
                val target = openChars.getValue(ch)
                var depth = 0
                for (j in idx until text.length) {
                    if (text[j] == ch) depth++
                    else if (text[j] == target) {
                        depth--
                        if (depth == 0) return idx to j
                    }
                }
            } else if (ch in closeChars) {
                val target = closeChars.getValue(ch)
                var depth = 0
                for (j in idx downTo 0) {
                    if (text[j] == ch) depth++
                    else if (text[j] == target) {
                        depth--
                        if (depth == 0) return j to idx
                    }
                }
            }
        }
        return null
    }

    fun computeFoldRegions(text: String, language: LanguageId): List<FoldRegion> {
        val lines = text.lines()
        if (lines.size < 3) return emptyList()
        val regions = mutableListOf<FoldRegion>()
        if (language == LanguageId.PYTHON) {
            for (i in lines.indices) {
                val trimmed = lines[i].trimEnd()
                if (trimmed.endsWith(":") && !trimmed.trimStart().startsWith("#")) {
                    val baseIndent = lines[i].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                    var endLine = i
                    for (j in (i + 1) until lines.size) {
                        val line = lines[j]
                        if (line.isBlank()) continue
                        val indent = line.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                        if (indent <= baseIndent) break
                        endLine = j
                    }
                    if (endLine > i + 1) {
                        regions.add(FoldRegion(startLine = i + 1, endLine = endLine + 1, label = trimmed.trim()))
                    }
                }
            }
            return regions
        }

        val stack = ArrayDeque<Pair<Int, String>>()
        for ((index, line) in lines.withIndex()) {
            val openCount = line.count { it == '{' }
            val closeCount = line.count { it == '}' }
            repeat(openCount) {
                stack.addLast(index + 1 to line.trim().take(40))
            }
            repeat(closeCount) {
                val start = stack.removeLastOrNull()
                if (start != null && (index + 1) - start.first >= 2) {
                    regions.add(FoldRegion(startLine = start.first, endLine = index + 1, label = start.second))
                }
            }
        }
        return regions.sortedBy { it.startLine }
    }

    fun applyAutoIndent(previousText: String, newText: String, tabSize: Int, useSpaces: Boolean): Pair<String, Int>? {
        if (newText.length != previousText.length + 1) return null
        // Detect single newline insertion
        var diffIdx = -1
        for (i in previousText.indices) {
            if (previousText[i] != newText[i]) {
                diffIdx = i
                break
            }
        }
        if (diffIdx == -1) diffIdx = newText.lastIndex
        if (newText.getOrNull(diffIdx) != '\n') return null

        val lineStart = newText.lastIndexOf('\n', diffIdx - 1).let { if (it == -1) 0 else it + 1 }
        val prevLine = newText.substring(lineStart, diffIdx)
        val leadingWs = prevLine.takeWhile { it == ' ' || it == '\t' }
        val trimmed = prevLine.trimEnd()
        val extraUnit = if (useSpaces) " ".repeat(tabSize) else "\t"
        val shouldIncrease = trimmed.endsWith("{") || trimmed.endsWith(":") || trimmed.endsWith("(") || trimmed.endsWith("[")
        val nextChar = newText.getOrNull(diffIdx + 1)
        val insertIndent = if (shouldIncrease) leadingWs + extraUnit else leadingWs

        return if (trimmed.endsWith("{") && nextChar == '}') {
            val insertion = "$insertIndent\n$leadingWs"
            val updated = newText.substring(0, diffIdx + 1) + insertion + newText.substring(diffIdx + 1)
            updated to (diffIdx + 1 + insertIndent.length)
        } else if (insertIndent.isNotEmpty()) {
            val updated = newText.substring(0, diffIdx + 1) + insertIndent + newText.substring(diffIdx + 1)
            updated to (diffIdx + 1 + insertIndent.length)
        } else {
            null
        }
    }
}
