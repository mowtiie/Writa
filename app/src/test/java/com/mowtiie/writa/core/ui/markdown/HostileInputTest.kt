package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import org.junit.Test

/**
 * Spike probe: how the parser copes with hostile notes. It prints timings and tree depth instead of asserting limits,
 * because the numbers are what decide the input caps in phase 1.
 */
class HostileInputTest {
    private fun probe(
        name: String,
        content: String,
    ) {
        val started = System.nanoTime()
        val result =
            runCatching {
                val tree = MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(content)
                depth(tree)
            }
        val millis = (System.nanoTime() - started) / 1_000_000
        val outcome = result.fold({ "depth=$it" }, { "FAILED ${it::class.simpleName}" })
        println("SPIKE $name: chars=${content.length} ${millis}ms $outcome")
    }

    private fun depth(node: ASTNode): Int {
        var max = 0
        val stack = ArrayDeque<Pair<ASTNode, Int>>()
        stack.addLast(node to 1)
        while (stack.isNotEmpty()) {
            val (current, level) = stack.removeLast()
            if (level > max) max = level
            current.children.forEach { stack.addLast(it to level + 1) }
        }
        return max
    }

    @Test
    fun probeHostileInputs() {
        probe("quotes x100", ">".repeat(100) + " deep\n")
        probe("quotes x1000", ">".repeat(1_000) + " deep\n")
        probe("quotes x10000", ">".repeat(10_000) + " deep\n")
        probe("lists x200", (0 until 200).joinToString("") { "  ".repeat(it) + "- item\n" })
        probe("lists x1000", (0 until 1_000).joinToString("") { "  ".repeat(it) + "- item\n" })
        probe("brackets x10000", "[".repeat(10_000) + "x" + "](u)".repeat(10_000))
        probe("emphasis x10000", "*".repeat(10_000) + "a" + "*".repeat(10_000))
        probe("unclosed x50000", "**a ".repeat(50_000))
        probe("backticks x20000", "`a".repeat(20_000))
        probe("1MB of text", "Lorem ipsum **dolor** sit _amet_ [link](https://example.com).\n".repeat(16_000))
    }
}
