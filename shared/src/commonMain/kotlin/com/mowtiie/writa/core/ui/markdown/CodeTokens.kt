package com.mowtiie.writa.core.ui.markdown

/**
 * Colouring for the languages the highlighter lacks, mostly ones for data and settings: comments, strings, numbers,
 * and the words that give the shape (keys, tag names, keywords). Each language is a list of patterns tried together,
 * so whatever starts first wins: a `#` inside a string is not a comment.
 */
object CodeTokens {
    enum class Kind { Comment, Text, Number, Word }

    data class Token(
        val start: Int,
        val end: Int,
        val kind: Kind,
    )

    class Language internal constructor(
        rules: List<Pair<Kind, String>>,
        ignoreCase: Boolean = false,
    ) {
        private val kinds = rules.map { it.first }

        private val pattern =
            Regex(
                rules.joinToString("|") { "(${it.second})" },
                if (ignoreCase) {
                    setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)
                } else {
                    setOf(RegexOption.MULTILINE)
                },
            )

        fun tokens(code: String): List<Token> =
            pattern
                .findAll(code)
                .mapNotNull { match ->
                    // The rules have no groups of their own, so group n is rule n.
                    val rule = kinds.indices.firstOrNull { match.groups[it + 1] != null } ?: return@mapNotNull null
                    Token(match.range.first, match.range.last + 1, kinds[rule])
                }.toList()
    }

    private const val DOUBLE_QUOTED = """"(?:\\.|[^"\\\n])*""""
    private const val SINGLE_QUOTED = """'(?:\\.|[^'\\\n])*'"""
    private const val NUMBER = """(?<![\w.])-?\d+(?:\.\d+)?(?![\w.])"""
    private const val BLOCK_COMMENT = """/\*[\s\S]*?(?:\*/|\z)"""

    private val markup =
        Language(
            listOf(
                Kind.Comment to """<!--[\s\S]*?(?:-->|\z)""",
                Kind.Word to """(?<=</?)[\w:.-]+|<![A-Za-z]+""",
                Kind.Text to """(?<==)(?:"[^"]*"|'[^']*')""",
            ),
        )

    private val json =
        Language(
            listOf(
                Kind.Word to """$DOUBLE_QUOTED(?=\s*:)|\b(?:true|false|null)\b""",
                Kind.Text to DOUBLE_QUOTED,
                Kind.Number to NUMBER,
                Kind.Comment to """//.*|$BLOCK_COMMENT""",
            ),
        )

    private val yaml =
        Language(
            listOf(
                Kind.Comment to """(?<!\S)#.*""",
                Kind.Word to """^[ \t]*(?:- )?[\w./ -]+(?=:(?:\s|$))|\b(?:true|false|null)\b""",
                Kind.Text to """(?<=[:\[,-] )(?:$DOUBLE_QUOTED|$SINGLE_QUOTED)""",
                Kind.Number to NUMBER,
            ),
        )

    private val sql =
        Language(
            listOf(
                Kind.Comment to """--.*|$BLOCK_COMMENT""",
                Kind.Text to """'(?:''|[^'])*'""",
                Kind.Word to
                    """\b(?:select|from|where|insert|into|values|update|set|delete|create|alter|drop|table|view""" +
                    """|index""" +
                    """|join|left|right|inner|outer|full|cross|on|as|and|or|not|null|is|in|like|between|exists""" +
                    """|group|order|by|having|limit|offset|union|all|distinct|case|when|then|else|end|primary|key""" +
                    """|foreign|references|default|unique|constraint|begin|commit|rollback|grant|revoke|with""" +
                    """|returning|policy|trigger|function|true|false|asc|desc|if)\b""",
                Kind.Number to NUMBER,
            ),
            ignoreCase = true,
        )

    private val css =
        Language(
            listOf(
                Kind.Comment to BLOCK_COMMENT,
                Kind.Text to "$DOUBLE_QUOTED|$SINGLE_QUOTED",
                Kind.Word to """@[\w-]+|(?<=[{;]\s{0,40})[\w-]+(?=\s*:)|^[ \t]+[\w-]+(?=\s*:[^{]*;)""",
                Kind.Number to """#[0-9A-Fa-f]{3,8}\b|(?<![\w-])-?\d*\.?\d+(?:%|[a-z]+)?""",
            ),
        )

    private val powershell =
        Language(
            listOf(
                Kind.Comment to """<#[\s\S]*?(?:#>|\z)|#.*""",
                Kind.Text to "$DOUBLE_QUOTED|$SINGLE_QUOTED",
                Kind.Number to """\$[\w:]+|$NUMBER""",
                Kind.Word to
                    """\b(?:function|param|if|elseif|else|foreach|for|while|do|switch|return|try|catch|finally""" +
                    """|throw|break|continue|in)\b|\b[A-Z][a-z]+-[A-Za-z]+\b""",
            ),
            ignoreCase = true,
        )

    private val batch =
        Language(
            listOf(
                Kind.Comment to """^[ \t]*@?(?:rem\b|::).*""",
                Kind.Text to DOUBLE_QUOTED,
                Kind.Number to """%[\w~]+%?|![\w]+!""",
                Kind.Word to
                    """^:\w+|\b(?:echo|set|if|else|for|in|do|goto|call|exit|setlocal|endlocal|not|exist|defined""" +
                    """|off|on|pause|start|copy|del|mkdir|cd)\b""",
            ),
            ignoreCase = true,
        )

    private val settings =
        Language(
            listOf(
                Kind.Comment to """^[ \t]*[#;].*""",
                Kind.Word to """^[ \t]*\[[^\]\n]*]+|^[ \t]*[^=:\s\[#;][^=:\n]*?(?=[ \t]*[=:])|\b(?:true|false)\b""",
                Kind.Text to "$DOUBLE_QUOTED|$SINGLE_QUOTED",
                Kind.Number to NUMBER,
            ),
        )

    private val byName =
        mapOf(
            "xml" to markup,
            "html" to markup,
            "markup" to markup,
            "svg" to markup,
            "json" to json,
            "jsonc" to json,
            "yaml" to yaml,
            "yml" to yaml,
            "sql" to sql,
            "css" to css,
            "powershell" to powershell,
            "ps1" to powershell,
            "pwsh" to powershell,
            "batch" to batch,
            "bat" to batch,
            "cmd" to batch,
            "properties" to settings,
            "ini" to settings,
            "toml" to settings,
            "conf" to settings,
        )

    /** The language called [name] after a fence (any case), or null. */
    fun of(name: String?): Language? = name?.lowercase()?.let(byName::get)
}
