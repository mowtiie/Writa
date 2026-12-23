package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.compose.MarkdownElement
import com.mikepenz.markdown.compose.components.MarkdownComponents
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownBulletList
import com.mikepenz.markdown.compose.elements.MarkdownOrderedList
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.compose.elements.listDepth
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.MarkdownTypography
import com.mikepenz.markdown.model.NoOpImageTransformerImpl
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.utils.resolveImageAlt
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.markdown_shown_as_plain_text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.jetbrains.compose.resources.stringResource

/*
 * Every use of the third-party renderer goes through this file, so it can be swapped out.
 *
 * - Links open only when [SafeLinks] allows them.
 * - Images are never loaded: no image module is included, and an image shows as its alt text.
 * - What other apps write on top of that is drawn by MarkdownExtras: a little HTML, callouts, footnotes, maths and a
 *   block of properties ([FrontMatter]).
 * - Tables are drawn by [MarkdownTableBlock], fenced code by [MarkdownCodeFenceBlock].
 * - `[[Title]]` links to another note ([NoteLinks]); a click goes to [LocalNoteLinkClick].
 * - A link to a heading of the same note scrolls [MarkdownPreview] to it ([HeadingAnchors]).
 * - Checkboxes call `onTaskToggle` with the offset of their `[` in the content, for [TaskLists.toggle]. Without it
 *   they are read-only.
 */

/** Renders [content] in one go. For short text; a whole note goes in [MarkdownPreview]. */
@Composable
fun MarkdownText(
    content: String,
    modifier: Modifier = Modifier,
    onTaskToggle: ((offset: Int) -> Unit)? = null,
    onLinkBlocked: (String) -> Unit = {},
) {
    RenderMarkdown(
        content,
        modifier.fillMaxWidth(),
        onTaskToggle,
        onLinkBlocked,
    ) { state, components, successModifier ->
        Column(successModifier) { Blocks(state.node.children, components, state.content) }
    }
}

/**
 * A whole note, formatted. Only the blocks on screen are composed, so it needs a bounded height and must not sit
 * inside another vertical scroll. [header] rows scroll with the note. A note past [MarkdownLimits] is shown as plain
 * text under a short notice instead.
 */
@Composable
fun MarkdownPreview(
    content: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onTaskToggle: ((offset: Int) -> Unit)? = null,
    onLinkBlocked: (String) -> Unit = {},
    /** Rows after the note (the notes that link to it), scrolling with it. */
    footer: LazyListScope.() -> Unit = {},
    /** A heading to scroll to once the note is formatted (a link from another note named it). */
    jumpTo: String? = null,
    onJumped: () -> Unit = {},
    // Last, so callers' trailing lambda stays the header.
    header: LazyListScope.() -> Unit = {},
) {
    if (!MarkdownLimits.mayFormat(content)) {
        PlainPreview(content, modifier, contentPadding, header, footer)
        return
    }
    val list = rememberLazyListState()
    // The rows before the note's first block, counted as they are added.
    val rowsAbove = remember { intArrayOf(0) }
    var clicked by remember { mutableStateOf<String?>(null) }
    RenderMarkdown(
        content = content,
        modifier = modifier,
        onTaskToggle = onTaskToggle,
        onLinkBlocked = onLinkBlocked,
        onAnchor = { clicked = it },
        loading = { loadingModifier -> LazyColumn(loadingModifier, contentPadding = contentPadding) { header() } },
    ) { state, components, successModifier ->
        val formattable by produceState<Boolean?>(null, state) {
            value = withContext(Dispatchers.Default) { MarkdownLimits.mayFormat(state.node) }
        }
        when (formattable) {
            null -> {
                LazyColumn(successModifier, contentPadding = contentPadding) { header() }
            }

            false -> {
                PlainPreview(content, successModifier, contentPadding, header, footer)
            }

            true -> {
                val anchor = clicked ?: jumpTo
                LaunchedEffect(anchor, state) {
                    if (anchor == null) return@LaunchedEffect
                    val block = HeadingAnchors.blockOf(state.node, state.content, anchor)
                    if (block != null) {
                        val start = state.node.children[block].startOffset
                        val box = if (FrontMatter.length(content) > 0) 1 else 0
                        val hidden = state.node.children.count { it.startOffset < FrontMatter.length(content) }
                        val row = rowsAbove[0] + box + block - hidden
                        if (start >= FrontMatter.length(content)) {
                            snapshotFlow { list.layoutInfo.totalItemsCount }.first { it > row }
                            list.animateScrollToItem(row)
                        }
                    }
                    if (clicked != null) clicked = null else onJumped()
                }
                val properties = remember(content) { FrontMatter.length(content) }
                // The parser reads the block as a rule and a heading; a box stands in for those.
                val blocks =
                    remember(state.node, properties) {
                        state.node.children.filter {
                            it.startOffset >=
                                properties
                        }
                    }
                val gaps = remember(blocks) { gapsAbove(blocks) }
                LazyColumn(successModifier, state = list, contentPadding = contentPadding) {
                    rowsAbove[0] = countingRows(header)
                    if (properties > 0) {
                        item(contentType = "properties") { PropertiesBox(FrontMatter.properties(content)) }
                    }
                    // One row per block, the gap above it inside the row: a jump to a heading counts rows.
                    itemsIndexed(
                        items = blocks,
                        key = { _, node -> node.startOffset },
                        contentType = { _, node -> node.type },
                    ) { index, node ->
                        Spacer(Modifier.height(scaled(gaps[index])))
                        MarkdownElement(node, components, state.content, includeSpacer = false)
                    }
                    footer()
                }
            }
        }
    }
}

/** Adds [rows] to this list and returns how many there were. */
private fun LazyListScope.countingRows(rows: LazyListScope.() -> Unit): Int {
    var count = 0
    val list = this
    val counting =
        object : LazyListScope by list {
            override fun item(
                key: Any?,
                contentType: Any?,
                content: @Composable LazyItemScope.() -> Unit,
            ) {
                count++
                list.item(key, contentType, content)
            }

            override fun items(
                count: Int,
                key: ((index: Int) -> Any)?,
                contentType: (index: Int) -> Any?,
                itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
            ) {
                countItems(count)
                list.items(count, key, contentType, itemContent)
            }

            private fun countItems(added: Int) {
                count += added
            }
        }
    counting.rows()
    return count
}

@Composable
private fun PlainPreview(
    content: String,
    modifier: Modifier,
    contentPadding: PaddingValues,
    header: LazyListScope.() -> Unit,
    footer: LazyListScope.() -> Unit = {},
) {
    val chunks = remember(content) { MarkdownLimits.plainChunks(content) }
    LazyColumn(modifier, contentPadding = contentPadding) {
        header()
        item(contentType = "notice") {
            Text(
                text = stringResource(Res.string.markdown_shown_as_plain_text),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        items(chunks, contentType = { "plain" }) { chunk ->
            Text(chunk, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
        }
        footer()
    }
}

@Composable
private fun RenderMarkdown(
    content: String,
    modifier: Modifier,
    onTaskToggle: ((offset: Int) -> Unit)?,
    onLinkBlocked: (String) -> Unit,
    onAnchor: (String) -> Unit = {},
    loading: @Composable (Modifier) -> Unit = { Box(it) },
    success: @Composable (State.Success, MarkdownComponents, Modifier) -> Unit,
) {
    val platformHandler = LocalUriHandler.current
    val onNoteLink = LocalNoteLinkClick.current
    val anchor by rememberUpdatedState(onAnchor)
    val safeHandler =
        remember(platformHandler, onLinkBlocked, onNoteLink) {
            SafeUriHandler(platformHandler, onLinkBlocked, onNoteLink) { anchor(it) }
        }
    // `[[Title]]` as links, every offset kept (see NoteLinks), so checkboxes still toggle the right character.
    val prepared = remember(content) { Footnotes.prepare(NoteLinks.prepare(content)) }
    val components = remember(onTaskToggle) { writaComponents(onTaskToggle) }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val tint = MaterialTheme.colorScheme.surfaceContainerHighest
    val highlight = MaterialTheme.colorScheme.secondaryContainer
    val annotator = remember(quiet, tint, highlight) { writaAnnotator(InlineColors(quiet, tint, highlight)) }
    CompositionLocalProvider(LocalUriHandler provides safeHandler) {
        Markdown(
            content = prepared,
            typography = writaTypography(),
            colors =
                markdownColor(
                    codeBackground = MaterialTheme.colorScheme.surfaceContainer,
                    inlineCodeBackground = tint,
                ),
            // No space of the renderer's own between blocks: [gapsAbove] says what goes there.
            padding =
                markdownPadding(
                    block = 0.dp,
                    list = 0.dp,
                    listItemTop = 2.dp,
                    listItemBottom = 2.dp,
                    listIndent = 0.dp,
                ),
            imageTransformer = NoOpImageTransformerImpl(),
            annotator = annotator,
            components = components,
            modifier = modifier,
            loading = loading,
            success = success,
        )
    }
}

/**
 * Headings in the titles' type, stepping down from just below the note's own title to body size; the lowest levels
 * differ by weight and colour. [quiet] is for what a quote holds.
 */
@Composable
internal fun writaTypography(quiet: Boolean = false): MarkdownTypography {
    val serif = LocalSerifFont.current
    val size = LocalDisplayPrefs.current.textSize.scale
    val colors = MaterialTheme.colorScheme
    return with(MaterialTheme.typography) {
        val semiBold = FontWeight.SemiBold
        val text = if (quiet) bodyLarge.copy(color = colors.onSurfaceVariant) else bodyLarge
        val marker = bodyLarge.copy(color = colors.primary)
        markdownTypography(
            h1 = headlineSmall.copy(fontFamily = serif),
            h2 = titleLarge.copy(fontFamily = serif, fontSize = 20.sp * size, lineHeight = 26.sp * size),
            h3 =
                titleLarge.copy(
                    fontFamily = serif,
                    fontSize = 18.sp * size,
                    lineHeight = 24.sp * size,
                    fontWeight = FontWeight.Medium,
                ),
            h4 = bodyLarge.copy(fontWeight = semiBold),
            h5 = bodyMedium.copy(fontWeight = semiBold),
            h6 = bodyMedium.copy(fontWeight = semiBold, color = colors.onSurfaceVariant),
            text = text,
            paragraph = text,
            list = text,
            table = bodyLarge,
            ordered = marker,
            bullet = marker,
            textLink =
                TextLinkStyles(SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline)),
        )
    }
}

private fun writaComponents(onTaskToggle: ((offset: Int) -> Unit)?): MarkdownComponents {
    // Callouts and custom blocks render their children with these same components.
    lateinit var components: MarkdownComponents
    components =
        markdownComponents(
            heading1 = { Heading(it, 1) },
            heading2 = { Heading(it, 2) },
            heading3 = { Heading(it, 3) },
            heading4 = { Heading(it, 4) },
            heading5 = { Heading(it, 5) },
            heading6 = { Heading(it, 6) },
            setextHeading1 = { Heading(it, 1, MarkdownTokenTypes.SETEXT_CONTENT) },
            setextHeading2 = { Heading(it, 2, MarkdownTokenTypes.SETEXT_CONTENT) },
            horizontalRule = { Rule() },
            // Markers in a column of their own, so a list's lines hang at the same place.
            orderedList = { model ->
                MarkdownOrderedList(
                    model.content,
                    model.node,
                    style = model.typography.ordered,
                    depth = model.listDepth,
                    markerModifier = { Modifier.widthIn(min = MARKER_WIDTH) },
                )
            },
            unorderedList = { model ->
                MarkdownBulletList(
                    model.content,
                    model.node,
                    style = model.typography.bullet,
                    depth = model.listDepth,
                    markerModifier = { Modifier.widthIn(min = MARKER_WIDTH) },
                )
            },
            checkbox = { model ->
                val offset = model.node.startOffset
                TaskCheckbox(
                    TaskLists.isChecked(model.content, offset),
                    onTaskToggle?.let { toggle -> { toggle(offset) } },
                )
            },
            // Coloured by the fence's language, in the app's colours; plain without one.
            codeFence = { model -> MarkdownCodeFenceBlock(model.content, model.node, model.typography.code) },
            codeBlock = { model -> MarkdownIndentedCodeBlock(model.content, model.node, model.typography.code) },
            // Writa's own table: columns sized to their content, scrolling sideways, aligned as written.
            table = { model -> MarkdownTableBlock(model.content, model.node) },
            // Only images the renderer lays out as blocks get here; the annotator handles the rest.
            image = { model ->
                val alt = model.node.resolveImageAlt(model.content)
                if (!alt.isNullOrBlank()) {
                    Text(
                        text = alt,
                        style = MaterialTheme.typography.bodyLarge,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            paragraph = { model ->
                val definitions =
                    remember(model.node, model.content) {
                        Footnotes.definitions(model.content, model.node.startOffset, model.node.endOffset)
                    }
                if (definitions.isEmpty()) {
                    MarkdownParagraph(model.content, model.node, style = model.typography.paragraph)
                } else {
                    FootnoteDefinitions(model, definitions)
                }
            },
            blockQuote = { model ->
                val first = model.node.children.firstOrNull { it.type == MarkdownElementTypes.PARAGRAPH }
                val head =
                    first?.let {
                        Callouts.headOf(model.content.substring(it.startOffset, it.endOffset).substringBefore('\n'))
                    }
                if (first != null && head != null) {
                    Callout(model, head, first, components)
                } else {
                    Quote(model, components)
                }
            },
            alert = { model -> Alert(model, components) },
            // Every node the renderer has no component for comes here, so the rest still show their children.
            custom = { type, model ->
                if (type == MarkdownElementTypes.HTML_BLOCK) {
                    HtmlBlock(model)
                } else {
                    model.node.children.forEach { MarkdownElement(it, components, model.content) }
                }
            },
        )
    return components
}

/**
 * A task-list checkbox, sized to sit in line with its text. It grows with the font size, so it stays as big as the
 * line next to it. A tappable one still gets the full 48 dp touch area: Compose widens the touch area of small
 * tappable elements without changing their layout. A read-only one states its role and state itself, because a
 * checkbox without a click handler doesn't.
 */
@Composable
private fun TaskCheckbox(
    checked: Boolean,
    onToggle: (() -> Unit)?,
) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val readOnly =
        if (onToggle == null) {
            Modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(checked)
            }
        } else {
            Modifier
        }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Box(Modifier.padding(end = 8.dp).size(CHECKBOX_SIZE * scale), contentAlignment = Alignment.Center) {
            Checkbox(
                checked = checked,
                onCheckedChange = onToggle?.let { toggle -> { toggle() } },
                modifier =
                    Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }.then(readOnly),
            )
        }
    }
}

/** A Material checkbox without its minimum touch size: the 20 dp box and its padding. */
private val CHECKBOX_SIZE = 24.dp

/** The least width of a bullet or number, and so how far a list's text hangs. */
private val MARKER_WIDTH = 24.dp
