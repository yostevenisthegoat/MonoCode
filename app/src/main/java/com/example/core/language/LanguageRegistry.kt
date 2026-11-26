package com.example.core.language

import com.example.domain.model.LanguageId
import com.example.domain.model.SnippetDefinition

object LanguageRegistry {

    fun detectLanguage(fileName: String): LanguageId {
        val lower = fileName.lowercase()
        if (lower == "makefile" || lower == "dockerfile") return LanguageId.SHELL
        if (lower.endsWith(".monoext.json")) return LanguageId.JSON
        val ext = lower.substringAfterLast('.', "")
        return LanguageId.entries.firstOrNull { ext in it.extensions } ?: LanguageId.PLAIN_TEXT
    }

    fun keywordsFor(language: LanguageId): Set<String> = when (language) {
        LanguageId.KOTLIN -> setOf(
            "package", "import", "class", "interface", "object", "fun", "val", "var",
            "if", "else", "when", "for", "while", "do", "return", "break", "continue",
            "try", "catch", "finally", "throw", "is", "as", "in", "out", "by", "where",
            "private", "protected", "public", "internal", "open", "abstract", "override",
            "sealed", "data", "enum", "companion", "suspend", "inline", "tailrec", "operator",
            "true", "false", "null", "this", "super", "init", "constructor", "typealias",
        )
        LanguageId.JAVA -> setOf(
            "package", "import", "class", "interface", "enum", "record", "extends", "implements",
            "public", "private", "protected", "static", "final", "abstract", "synchronized",
            "volatile", "transient", "native", "void", "return", "if", "else", "switch", "case",
            "default", "for", "while", "do", "break", "continue", "try", "catch", "finally",
            "throw", "throws", "new", "instanceof", "true", "false", "null", "this", "super",
        )
        LanguageId.PYTHON -> setOf(
            "def", "class", "import", "from", "as", "return", "yield", "if", "elif", "else",
            "for", "while", "break", "continue", "pass", "try", "except", "finally", "raise",
            "with", "lambda", "async", "await", "global", "nonlocal", "assert", "del",
            "and", "or", "not", "in", "is", "True", "False", "None", "self", "match", "case",
        )
        LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> setOf(
            "import", "export", "from", "default", "function", "class", "extends", "implements",
            "interface", "type", "enum", "namespace", "const", "let", "var", "if", "else",
            "switch", "case", "for", "while", "do", "break", "continue", "return", "try",
            "catch", "finally", "throw", "new", "typeof", "instanceof", "in", "of", "async",
            "await", "yield", "true", "false", "null", "undefined", "this", "super", "public",
            "private", "protected", "readonly", "as", "keyof",
        )
        LanguageId.RUST -> setOf(
            "fn", "let", "mut", "const", "static", "struct", "enum", "trait", "impl", "type",
            "pub", "mod", "use", "crate", "super", "self", "Self", "if", "else", "match",
            "for", "while", "loop", "break", "continue", "return", "async", "await", "move",
            "ref", "unsafe", "where", "as", "in", "dyn", "true", "false", "Some", "None", "Ok", "Err",
        )
        LanguageId.GO -> setOf(
            "package", "import", "func", "var", "const", "type", "struct", "interface", "map",
            "chan", "if", "else", "switch", "case", "default", "select", "for", "range",
            "break", "continue", "return", "go", "defer", "fallthrough", "goto", "true", "false", "nil",
        )
        LanguageId.C, LanguageId.CPP -> setOf(
            "include", "define", "ifdef", "ifndef", "endif", "pragma", "struct", "union", "enum",
            "typedef", "class", "namespace", "using", "template", "typename", "public", "private",
            "protected", "virtual", "override", "const", "constexpr", "static", "extern", "inline",
            "void", "return", "if", "else", "switch", "case", "default", "for", "while", "do",
            "break", "continue", "goto", "sizeof", "new", "delete", "try", "catch", "throw",
            "nullptr", "NULL", "true", "false", "auto", "this",
        )
        LanguageId.PHP -> setOf(
            "php", "echo", "print", "function", "fn", "class", "interface", "trait", "extends",
            "implements", "namespace", "use", "public", "private", "protected", "static",
            "final", "abstract", "const", "return", "if", "elseif", "else", "switch", "case",
            "default", "for", "foreach", "as", "while", "do", "break", "continue", "try", "catch",
            "finally", "throw", "new", "match", "true", "false", "null",
        )
        LanguageId.CSS -> setOf(
            "important", "media", "import", "keyframes", "from", "to", "flex", "grid", "block",
            "inline", "none", "auto", "solid", "relative", "absolute", "fixed", "sticky",
        )
        LanguageId.HTML, LanguageId.XML -> setOf(
            "DOCTYPE", "html", "head", "body", "div", "span", "script", "style", "link", "meta",
            "section", "main", "header", "footer", "nav", "button", "input", "form", "title",
        )
        LanguageId.JSON -> setOf("true", "false", "null")
        LanguageId.SHELL -> setOf(
            "if", "then", "else", "elif", "fi", "for", "in", "do", "done", "while", "case",
            "esac", "function", "return", "exit", "export", "local", "echo", "cd", "ls", "grep",
            "cat", "mkdir", "rm", "cp", "mv", "pwd", "chmod", "true", "false",
        )
        else -> emptySet()
    }

    fun typesFor(language: LanguageId): Set<String> = when (language) {
        LanguageId.KOTLIN -> setOf(
            "String", "Int", "Long", "Double", "Float", "Boolean", "Unit", "Any", "Nothing",
            "List", "MutableList", "Map", "MutableMap", "Set", "Sequence", "Flow", "StateFlow",
            "Result", "Pair", "Triple", "ByteArray", "File",
        )
        LanguageId.JAVA -> setOf(
            "String", "Integer", "Long", "Double", "Boolean", "Object", "List", "ArrayList",
            "Map", "HashMap", "Set", "Optional", "int", "long", "double", "float", "boolean", "char", "byte",
        )
        LanguageId.PYTHON -> setOf(
            "int", "float", "str", "bool", "list", "dict", "set", "tuple", "bytes", "Any", "Optional", "print", "len", "range",
        )
        LanguageId.TYPESCRIPT, LanguageId.JAVASCRIPT -> setOf(
            "string", "number", "boolean", "object", "unknown", "never", "void", "any",
            "Promise", "Array", "Record", "Map", "Set", "console", "window", "document",
        )
        LanguageId.RUST -> setOf(
            "i8", "i16", "i32", "i64", "isize", "u8", "u16", "u32", "u64", "usize", "f32", "f64",
            "bool", "char", "str", "String", "Vec", "Option", "Result", "Box", "Arc", "HashMap",
        )
        LanguageId.GO -> setOf(
            "string", "int", "int64", "uint", "float64", "bool", "byte", "rune", "error", "any", "fmt",
        )
        LanguageId.C, LanguageId.CPP -> setOf(
            "int", "long", "short", "char", "float", "double", "bool", "size_t", "uint8_t",
            "uint32_t", "int32_t", "int64_t", "std", "string", "vector", "map", "unique_ptr",
        )
        else -> emptySet()
    }

    fun builtInSnippetsFor(language: LanguageId): List<SnippetDefinition> = when (language) {
        LanguageId.KOTLIN -> listOf(
            SnippetDefinition("fun", "fun name(param: String): Unit {\n    \n}", "Function declaration", "kotlin"),
            SnippetDefinition("data", "data class Model(\n    val id: String,\n    val name: String,\n)", "Data class", "kotlin"),
            SnippetDefinition("main", "fun main() {\n    println(\"Hello MonoCodes\")\n}", "Main entry point", "kotlin"),
        )
        LanguageId.PYTHON -> listOf(
            SnippetDefinition("def", "def func_name(arg: str) -> None:\n    pass\n", "Python function", "python"),
            SnippetDefinition("ifmain", "if __name__ == \"__main__\":\n    main()\n", "Main guard", "python"),
        )
        LanguageId.JAVASCRIPT, LanguageId.TYPESCRIPT -> listOf(
            SnippetDefinition("fn", "function name(params) {\n  \n}", "Function", "javascript"),
            SnippetDefinition("log", "console.log()", "Console log", "javascript"),
        )
        LanguageId.RUST -> listOf(
            SnippetDefinition("fn", "fn main() {\n    println!(\"Hello\");\n}", "Main function", "rust"),
            SnippetDefinition("struct", "struct Item {\n    id: u64,\n}", "Struct definition", "rust"),
        )
        LanguageId.GO -> listOf(
            SnippetDefinition("func", "func main() {\n\tfmt.Println(\"Hello\")\n}", "Go main", "go"),
        )
        LanguageId.HTML -> listOf(
            SnippetDefinition("html5", "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\">\n  <title>App</title>\n</head>\n<body>\n  \n</body>\n</html>", "HTML5 boilerplate", "html"),
        )
        else -> emptyList()
    }
}
