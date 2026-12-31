package com.example.core.vault

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

enum class CodeLanguage(
    val id: String,
    val displayName: String,
    val badgeLabel: String,
    val extension: String,
    val badgeColorHex: Long
) {
    KOTLIN("kotlin", "Kotlin", "KOTLIN", "kt", 0xFF7F52FF),
    JAVASCRIPT("javascript", "JavaScript", "JAVASCRIPT", "js", 0xFFEAB308),
    TYPESCRIPT("typescript", "TypeScript", "TYPESCRIPT", "ts", 0xFF3B82F6),
    PYTHON("python", "Python", "PYTHON", "py", 0xFF10B981),
    BASH("bash", "Bash / Shell", "BASH", "sh", 0xFF22C55E),
    POWERSHELL("powershell", "PowerShell", "POWERSHELL", "ps1", 0xFF0EA5E9),
    JSON("json", "JSON", "JSON", "json", 0xFFF97316),
    SQL("sql", "SQL", "SQL", "sql", 0xFF06B6D4),
    HTML("html", "HTML / XML", "HTML", "html", 0xFFEF4444),
    CSS("css", "CSS", "CSS", "css", 0xFF38BDF8),
    RUST("rust", "Rust", "RUST", "rs", 0xFFEA580C),
    GO("go", "Go", "GO", "go", 0xFF00ADD8),
    YAML("yaml", "YAML", "YAML", "yml", 0xFFA855F7),
    MARKDOWN("markdown", "Markdown", "MARKDOWN", "md", 0xFF94A3B8),
    TEXT("text", "Plain Text", "TEXT", "txt", 0xFF6B7280);

    val badgeColor: Color get() = Color(badgeColorHex)

    companion object {
        fun fromId(id: String?): CodeLanguage {
            val clean = id?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull {
                it.id == clean || it.extension == clean || it.badgeLabel.lowercase() == clean
            } ?: when (clean) {
                "js" -> JAVASCRIPT
                "ts" -> TYPESCRIPT
                "py" -> PYTHON
                "sh", "shell", "zsh" -> BASH
                "ps", "ps1", "pwsh", "powershell" -> POWERSHELL
                "kt", "kts" -> KOTLIN
                "xml" -> HTML
                "yaml", "yml" -> YAML
                "md" -> MARKDOWN
                else -> TEXT
            }
        }
    }
}

object SyntaxHighlighter {
    private val COLOR_KEYWORD = Color(0xFFC792EA)
    private val COLOR_STRING = Color(0xFFC3E88D)
    private val COLOR_COMMENT = Color(0xFF697098)
    private val COLOR_NUMBER = Color(0xFFF78C6C)
    private val COLOR_TYPE = Color(0xFF82AAFF)
    private val COLOR_KEY = Color(0xFF89DDFF)
    private val COLOR_ANNOTATION = Color(0xFFFFCB6B)
    private val COLOR_DEFAULT = Color(0xFFE2E8F0)

    private val generalKeywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "enum", "sealed", "data",
        "override", "private", "public", "internal", "protected", "suspend", "inline",
        "return", "if", "else", "when", "for", "while", "do", "try", "catch", "finally",
        "throw", "import", "package", "const", "let", "function", "async", "await",
        "export", "default", "from", "new", "this", "super", "true", "false", "null",
        "nil", "None", "True", "False", "def", "elif", "lambda", "with", "as", "pass",
        "break", "continue", "in", "is", "not", "and", "or", "fn", "mut", "pub", "impl",
        "struct", "trait", "match", "use", "func", "go", "defer", "chan", "range",
        "select", "where", "from", "join", "insert", "update", "delete", "create",
        "table", "alter", "drop", "into", "values", "set", "order", "by", "group",
        "having", "limit", "as", "and", "or", "null", "echo", "fi", "then", "done",
        "case", "esac", "export", "local", "type", "extends", "implements", "void"
    )

    fun highlight(code: String, language: CodeLanguage): AnnotatedString {
        if (code.isEmpty()) return AnnotatedString("")
        return buildAnnotatedString {
            append(code)
            addStyle(SpanStyle(color = COLOR_DEFAULT), 0, code.length)

            if (language == CodeLanguage.JSON) {
                highlightJson(code)
                return@buildAnnotatedString
            }
            if (language == CodeLanguage.HTML) {
                highlightMarkup(code)
                return@buildAnnotatedString
            }

            var i = 0
            val n = code.length
            while (i < n) {
                val ch = code[i]
                when {
                    // Single-line comments: // or # or --
                    (ch == '/' && i + 1 < n && code[i + 1] == '/') ||
                        (ch == '#' && language in setOf(CodeLanguage.PYTHON, CodeLanguage.BASH, CodeLanguage.POWERSHELL, CodeLanguage.YAML)) ||
                        (ch == '-' && i + 1 < n && code[i + 1] == '-' && language == CodeLanguage.SQL) -> {
                        val end = code.indexOf('\n', i).let { if (it < 0) n else it }
                        addStyle(SpanStyle(color = COLOR_COMMENT), i, end)
                        i = end
                    }
                    // Block comment /* ... */
                    ch == '/' && i + 1 < n && code[i + 1] == '*' -> {
                        val end = code.indexOf("*/", i + 2).let { if (it < 0) n else it + 2 }
                        addStyle(SpanStyle(color = COLOR_COMMENT), i, end)
                        i = end
                    }
                    // Strings "..." or '...' or `...`
                    ch == '"' || ch == '\'' || ch == '`' -> {
                        val quote = ch
                        var j = i + 1
                        while (j < n) {
                            if (code[j] == '\\') {
                                j += 2
                                continue
                            }
                            if (code[j] == quote) {
                                j++
                                break
                            }
                            j++
                        }
                        addStyle(SpanStyle(color = COLOR_STRING), i, j.coerceAtMost(n))
                        i = j
                    }
                    // Annotations / decorators @Foo
                    ch == '@' && i + 1 < n && code[i + 1].isLetter() -> {
                        var j = i + 1
                        while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                        addStyle(SpanStyle(color = COLOR_ANNOTATION), i, j)
                        i = j
                    }
                    // Numbers
                    ch.isDigit() -> {
                        var j = i + 1
                        while (j < n && (code[j].isLetterOrDigit() || code[j] == '.' || code[j] == '_')) j++
                        addStyle(SpanStyle(color = COLOR_NUMBER), i, j)
                        i = j
                    }
                    // Identifiers & keywords
                    ch.isLetter() || ch == '_' -> {
                        var j = i + 1
                        while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                        val word = code.substring(i, j)
                        val lower = word.lowercase()
                        when {
                            lower in generalKeywords && (language == CodeLanguage.SQL || word == lower) ->
                                addStyle(SpanStyle(color = COLOR_KEYWORD, fontWeight = FontWeight.SemiBold), i, j)
                            word.first().isUpperCase() && word.any { it.isLowerCase() } ->
                                addStyle(SpanStyle(color = COLOR_TYPE), i, j)
                            j < n && code[j] == '(' ->
                                addStyle(SpanStyle(color = COLOR_KEY), i, j)
                        }
                        i = j
                    }
                    else -> i++
                }
            }
        }
    }

    private fun AnnotatedString.Builder.highlightJson(code: String) {
        val keyRegex = Regex(""""(?:\\.|[^"\\])*"\s*:""")
        val strRegex = Regex(""""(?:\\.|[^"\\])*"""")
        val numRegex = Regex("""\b-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?\b""")
        val boolRegex = Regex("""\b(?:true|false|null)\b""")

        strRegex.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = COLOR_STRING), m.range.first, m.range.last + 1)
        }
        keyRegex.findAll(code).forEach { m ->
            val colonIdx = m.value.lastIndexOf(':')
            if (colonIdx > 0) {
                addStyle(
                    SpanStyle(color = COLOR_KEY, fontWeight = FontWeight.SemiBold),
                    m.range.first,
                    m.range.first + colonIdx
                )
            }
        }
        numRegex.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = COLOR_NUMBER), m.range.first, m.range.last + 1)
        }
        boolRegex.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = COLOR_KEYWORD, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
        }
    }

    private fun AnnotatedString.Builder.highlightMarkup(code: String) {
        val tagRegex = Regex("""</?[a-zA-Z0-9:_-]+""")
        val attrRegex = Regex("""\b([a-zA-Z_:][a-zA-Z0-9_.:-]*)\s*=""")
        val strRegex = Regex(""""[^"]*"|'[^']*'""")
        val commentRegex = Regex("""<!--[\s\S]*?-->""")

        tagRegex.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = COLOR_KEYWORD, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
        }
        attrRegex.findAll(code).forEach { m ->
            val g = m.groups[1] ?: return@forEach
            addStyle(SpanStyle(color = COLOR_ANNOTATION), g.range.first, g.range.last + 1)
        }
        strRegex.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = COLOR_STRING), m.range.first, m.range.last + 1)
        }
        commentRegex.findAll(code).forEach { m ->
            addStyle(SpanStyle(color = COLOR_COMMENT), m.range.first, m.range.last + 1)
        }
    }

    fun countLinesAndChars(code: String): Pair<Int, Int> {
        val lines = if (code.isEmpty()) 1 else code.count { it == '\n' } + 1
        return lines to code.length
    }
}
