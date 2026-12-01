package com.mowtiie.writa.core.ui.markdown

import dev.snipme.highlights.model.SyntaxLanguage
import org.intellij.markdown.MarkdownElementTypes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MarkdownCodeTest {
    private fun language(content: String): String? {
        val node = parseMarkdown(content).children.first { it.type == MarkdownElementTypes.CODE_FENCE }
        return fenceLanguage(content, node)
    }

    @Test
    fun theFenceNamesItsLanguage() {
        assertEquals("kotlin", language("```kotlin\nval a = 1\n```\n"))
        assertEquals("py", language("```py title=\"x\"\nprint(1)\n```\n"))
        assertNull(language("```\nplain\n```\n"))
    }

    @Test
    fun namesAndShortNamesFindTheirLanguageInAnyCase() {
        assertEquals(SyntaxLanguage.KOTLIN, CodeLanguages.of("Kotlin"))
        assertEquals(SyntaxLanguage.KOTLIN, CodeLanguages.of("kt"))
        assertEquals(SyntaxLanguage.TYPESCRIPT, CodeLanguages.of("ts"))
        assertEquals(SyntaxLanguage.SHELL, CodeLanguages.of("bash"))
        assertEquals(SyntaxLanguage.CSHARP, CodeLanguages.of("c#"))
        assertEquals(SyntaxLanguage.GO, CodeLanguages.of("go"))
    }

    @Test
    fun noLanguageOrAnUnknownOneStaysPlain() {
        assertNull(CodeLanguages.of(null))
        assertNull(CodeLanguages.of("mermaid"))
        assertNull(CodeLanguages.of("default")) // the highlighter's guess, never asked for by name
    }
}
