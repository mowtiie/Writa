package com.mowtiie.writa.core.ui.markdown

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The CommonMark and GFM spec examples, and the compatibility fixtures, through the parser and the plain-text path.
 * A smoke test: nothing may throw, and no ordinary input may be too big to format. It says nothing about whether
 * the result looks right.
 */
class MarkdownSpecTest {
    @Test
    fun `every CommonMark example can be read`() {
        val examples =
            Json.parseToJsonElement(resource("markdown-spec/commonmark-0.31.2.json")).jsonArray.map {
                it.jsonObject
                    .getValue("markdown")
                    .jsonPrimitive.content
            }
        assertEquals(652, examples.size)
        examples.forEachIndexed { index, markdown -> check("CommonMark ${index + 1}", markdown) }
    }

    @Test
    fun `every GFM example can be read`() {
        val examples = gfmExamples(resource("markdown-spec/gfm-0.29.txt"))
        assertTrue("only ${examples.size} examples found", examples.size > 650)
        examples.forEachIndexed { index, markdown -> check("GFM ${index + 1}", markdown) }
    }

    @Test
    fun `every compatibility fixture can be read`() {
        val root = File(requireNotNull(javaClass.classLoader?.getResource("markdown-compat/README.md")).toURI())
        val notes =
            root.parentFile!!
                .walk()
                .filter { it.extension == "md" }
                .toList()
        assertTrue("only ${notes.size} fixtures found", notes.size >= 18)
        // Decoding is the importer's job; here any characters will do.
        notes.forEach { check(it.name, it.readText()) }
    }

    @Test
    fun `the encoding fixtures kept their bytes`() {
        fun bytes(name: String) =
            requireNotNull(javaClass.classLoader?.getResourceAsStream("markdown-compat/encodings/$name"))
                .use { it.readBytes() }

        fun start(name: String) = bytes(name).take(3).map { it.toInt() and 0xFF }

        assertTrue(bytes("crlf.md").decodeToString().contains("\r\n"))
        assertTrue(!bytes("utf8-bom.md").decodeToString().contains('\r'))
        assertEquals(listOf(0xEF, 0xBB, 0xBF), start("utf8-bom.md"))
        assertEquals(listOf(0xFF, 0xFE), start("utf16le-bom.md").take(2))
        assertEquals(listOf(0xFE, 0xFF), start("utf16be-bom.md").take(2))
        assertTrue(bytes("latin1.md").decodeToString().contains('�'))
        assertEquals(0, bytes("empty.md").size)
    }

    private fun check(
        name: String,
        markdown: String,
    ) {
        try {
            val prepared = NoteLinks.prepare(markdown)
            // Link targets are added after the note; what comes before keeps its offsets.
            assertTrue(prepared.length >= markdown.length)
            assertTrue(MarkdownLimits.mayFormat(markdown))
            assertTrue(MarkdownLimits.mayFormat(parseMarkdown(prepared)))
            MarkdownPlain.strip(markdown)
            MarkdownLimits.plainChunks(markdown)
        } catch (failure: Throwable) {
            throw AssertionError("$name failed: ${markdown.take(200)}", failure)
        }
    }

    /** The Markdown half of each example in the spec's own format: fence, Markdown, a lone `.`, HTML, fence. */
    private fun gfmExamples(spec: String): List<String> {
        val fence = "`".repeat(32)
        val examples = mutableListOf<String>()
        var markdown: StringBuilder? = null
        for (line in spec.lineSequence().map { it.removeSuffix("\r") }) {
            when {
                line.startsWith("$fence example") -> {
                    markdown = StringBuilder()
                }

                line == "." && markdown != null -> {
                    // The spec writes tabs as arrows.
                    examples += markdown.toString().replace('→', '\t')
                    markdown = null
                }

                else -> {
                    markdown?.appendLine(line)
                }
            }
        }
        return examples
    }

    private fun resource(path: String): String =
        requireNotNull(javaClass.classLoader?.getResourceAsStream(path)) { "missing $path" }
            .use { it.readBytes().decodeToString() }
}
