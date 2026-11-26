package com.example

import com.example.core.language.CodeIntelligenceEngine
import com.example.core.language.LanguageRegistry
import com.example.core.language.SyntaxHighlighter
import com.example.core.plugins.PluginEngine
import com.example.domain.model.CaseTransformMode
import com.example.domain.model.DataGenKind
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.FileNode
import com.example.domain.model.LanguageId
import com.example.ui.theme.MonoVoidPalette
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonoIdeEnginesTest {

    @Test
    fun `syntax highlighter preserves exact character length`() {
        val code = "fun main() {\n    val x = \"hello\" // comment\n    println(42)\n}"
        val highlighted = SyntaxHighlighter.highlight(code, LanguageId.KOTLIN, MonoVoidPalette)
        assertEquals(code.length, highlighted.text.length)
    }

    @Test
    fun `bracket matching and fold regions work accurately`() {
        val code = "fun demo() {\n    if (true) {\n        return\n    }\n}"
        val match = SyntaxHighlighter.findMatchingBracket(code, code.indexOf('{'))
        assertNotNull(match)
        assertEquals(code.lastIndexOf('}'), match?.second)

        val folds = SyntaxHighlighter.computeFoldRegions(code, LanguageId.KOTLIN)
        assertTrue(folds.isNotEmpty())
    }

    @Test
    fun `diagnostics detects unmatched braces and extracts symbols`() {
        val code = "class Sample {\n    fun run() {\n        println(\"ok\")\n}"
        val diagnostics = CodeIntelligenceEngine.analyzeDiagnostics(code, LanguageId.KOTLIN)
        assertTrue(diagnostics.any { it.severity == DiagnosticSeverity.ERROR })

        val symbols = CodeIntelligenceEngine.extractSymbols(code, LanguageId.KOTLIN)
        assertTrue(symbols.any { it.name == "Sample" })
        assertTrue(symbols.any { it.name == "run" })
    }

    @Test
    fun `language registry maps all priority languages`() {
        assertEquals(LanguageId.RUST, LanguageRegistry.detectLanguage("main.rs"))
        assertEquals(LanguageId.PYTHON, LanguageRegistry.detectLanguage("app.py"))
        assertEquals(LanguageId.TYPESCRIPT, LanguageRegistry.detectLanguage("index.ts"))
        assertEquals(LanguageId.GO, LanguageRegistry.detectLanguage("server.go"))
        assertEquals(LanguageId.CPP, LanguageRegistry.detectLanguage("engine.cpp"))
        assertEquals(LanguageId.PHP, LanguageRegistry.detectLanguage("index.php"))
    }

    @Test
    fun `plugin engine auto close pairs and comment toggle work`() {
        val paired = PluginEngine.tryAutoClosePair("fun test", "fun test(", 9)
        assertNotNull(paired)
        assertEquals("fun test()", paired?.first)
        assertEquals(9, paired?.second)

        val (commented, _) = PluginEngine.toggleLineComment("val a = 1", 2, LanguageId.KOTLIN)
        assertEquals("// val a = 1", commented)
        val (uncommented, _) = PluginEngine.toggleLineComment(commented, 4, LanguageId.KOTLIN)
        assertEquals("val a = 1", uncommented)

        val (pyCommented, _) = PluginEngine.toggleLineComment("x = 1", 0, LanguageId.PYTHON)
        assertEquals("# x = 1", pyCommented)
    }

    @Test
    fun `plugin engine line ops transform case and color extraction work`() {
        val (dup, _) = PluginEngine.duplicateLine("alpha\nbeta", 1)
        assertEquals("alpha\nalpha\nbeta", dup)

        val (moved, _) = PluginEngine.moveLine("alpha\nbeta", 0, moveUp = false)
        assertEquals("beta\nalpha", moved)

        val (deleted, _) = PluginEngine.deleteLine("alpha\nbeta", 0)
        assertEquals("beta", deleted)

        val (snake, _) = PluginEngine.transformCaseAtCursor("myUserName = 1", 4, CaseTransformMode.SNAKE)
        assertEquals("my_user_name = 1", snake)

        val (camel, _) = PluginEngine.transformCaseAtCursor("my_user_name", 2, CaseTransformMode.CAMEL)
        assertEquals("myUserName", camel)

        val colors = PluginEngine.extractColorLiterals("val bg = #FF5500\nval fg = 0xFF112233")
        assertEquals(2, colors.size)
        assertEquals("#FF5500", colors[0].hexText)
    }

    @Test
    fun `plugin engine whitespace trim data gen and todo scan work`() {
        val trimmed = PluginEngine.trimTrailingWhitespace("hello   \nworld\t ")
        assertEquals("hello\nworld\n", trimmed)

        assertTrue(PluginEngine.generateData(DataGenKind.UUID).length >= 32)
        assertTrue(PluginEngine.generateData(DataGenKind.ISO_TIMESTAMP).endsWith("Z"))

        val fakeNode = FileNode(
            id = "1",
            name = "Main.kt",
            pathOrUri = "/tmp/Main.kt",
            relativePath = "Main.kt",
            isDirectory = false,
            isSaf = false,
            sizeBytes = 64,
        )
        val todos = runBlocking {
            PluginEngine.scanTodosInFiles(listOf(fakeNode)) { "// TODO: implement LSP diagnostics" }
        }
        assertEquals(1, todos.size)
        assertEquals("TODO", todos[0].tag)
    }
}
