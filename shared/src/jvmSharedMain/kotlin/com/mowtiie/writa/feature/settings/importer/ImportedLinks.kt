package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.core.ui.markdown.MarkdownLimits
import com.mowtiie.writa.core.ui.markdown.NoteLinks
import com.mowtiie.writa.core.ui.markdown.parseMarkdown
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode

/**
 * The files being imported, to point the links between them at the notes they become. A relative link to one of them
 * becomes `[[Title]]`, or `[[Title|its words]]` when it says something else, and a `[[link]]` by file name (Obsidian's way) gets the title the note ended up with. Every
 * other link, and everything in code, stays as written.
 */
internal class ImportedLinks(
    /** Each imported file's path, to the title of its note. */
    titles: Map<String, String>,
) {
    private val byPath = titles.mapKeys { it.key.lowercase() }
    private val byName =
        titles.entries.associate { (path, title) -> plainName(path).lowercase() to title }
    private val knownTitles = titles.values.mapTo(HashSet()) { it.lowercase() }

    private val wikiLink = Regex("""\[\[([^\[\]\n]+)]]""")

    fun rewrite(
        body: String,
        path: String,
    ): String {
        if (body.length > MarkdownLimits.MAX_FORMATTED_CHARS || '[' !in body) return body
        val code = NoteLinks.codeRanges(body)
        val edits = (fileLinks(body, path) + wikiLinks(body, code)).sortedByDescending { it.first.first }
        val text = StringBuilder(body)
        for ((range, replacement) in edits) text.replace(range.first, range.last + 1, replacement)
        return text.toString()
    }

    /** `[text](relative/path.md)`. The parser finds no links in code, so none need leaving out. */
    private fun fileLinks(
        body: String,
        path: String,
    ): List<Pair<IntRange, String>> {
        if ("](" !in body) return emptyList()
        val folder = path.split('/').dropLast(1)
        val found = mutableListOf<Pair<IntRange, String>>()
        val stack = ArrayDeque<ASTNode>().apply { add(parseMarkdown(body)) }
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (node.type != MarkdownElementTypes.INLINE_LINK) {
                stack.addAll(node.children)
                continue
            }
            val destination = node.children.firstOrNull { it.type == MarkdownElementTypes.LINK_DESTINATION } ?: continue
            val address = body.substring(destination.startOffset, destination.endOffset)
            val target = resolve(folder, address) ?: continue
            val title = byPath[target.lowercase()]?.takeIf(::canBeLinked) ?: continue
            val words = node.children.firstOrNull { it.type == MarkdownElementTypes.LINK_TEXT }
            val text = words?.let { body.substring(it.startOffset + 1, it.endOffset - 1).trim() }.orEmpty()
            found += (node.startOffset until node.endOffset) to link(title, heading(address), text, target)
        }
        return found
    }

    private fun link(
        title: String,
        heading: String?,
        text: String,
        path: String,
    ): String {
        val target = if (heading == null) title else "$title#$heading"
        // Words that only repeat the note's name add nothing, and some cannot be written inside a link.
        val plain =
            text.isEmpty() ||
                text.equals(title, ignoreCase = true) ||
                text.equals(plainName(path), ignoreCase = true) ||
                text.any { it in "[]|\n" }
        return if (plain) "[[$target]]" else "[[$target|$text]]"
    }

    /** The `#heading` of [destination], if it has one that can be written inside a link. */
    private fun heading(destination: String): String? =
        destination
            .removeSurrounding("<", ">")
            .substringAfter('#', "")
            .let(::percentDecoded)
            .takeIf { it.isNotBlank() && it.none { c -> c in "[]|\n" } }

    private fun wikiLinks(
        body: String,
        code: List<IntRange>,
    ): List<Pair<IntRange, String>> =
        wikiLink
            .findAll(body)
            .filter { match -> code.none { match.range.first in it } }
            .mapNotNull { match ->
                val inside = match.groups[1]!!
                // In a table the pipe of `[[name|text]]` is written `\|`.
                val name = inside.value.takeWhile { it != '|' && it != '#' }.removeSuffix("\\")
                val wanted = name.trim().removeSuffix(".md").lowercase()
                if (wanted.isEmpty() || wanted in knownTitles) return@mapNotNull null
                val title = (byName[wanted] ?: byPath["$wanted.md"])?.takeIf(::canBeLinked) ?: return@mapNotNull null
                (inside.range.first until inside.range.first + name.length) to title
            }.toList()

    /** [destination] as a path from the root of the import, or null if it is not a relative link to a file. */
    private fun resolve(
        folder: List<String>,
        destination: String,
    ): String? {
        val address = destination.removeSurrounding("<", ">").substringBefore('#')
        if (address.isEmpty() || address.startsWith('/') || ':' in address) return null
        val path = folder.toMutableList()
        for (part in percentDecoded(address).split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> path.removeLastOrNull() ?: return null
                else -> path += part
            }
        }
        return path.joinToString("/")
    }

    private fun percentDecoded(address: String): String {
        if ('%' !in address) return address
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < address.length) {
            val escaped = if (address[i] == '%') address.drop(i + 1).take(2) else ""
            val value = escaped.takeIf { it.length == 2 }?.toIntOrNull(16)
            if (value != null) {
                bytes.write(value)
                i += 3
            } else {
                val length = Character.charCount(address.codePointAt(i))
                bytes.write(address.substring(i, i + length).encodeToByteArray())
                i += length
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    /** A title with these in it would not read back as one link. */
    private fun canBeLinked(title: String): Boolean = title.none { it in "[]|#\n" }
}
