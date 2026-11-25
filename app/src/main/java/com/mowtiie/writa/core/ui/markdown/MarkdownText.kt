package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.mikepenz.markdown.compose.LazyMarkdownSuccess
import com.mikepenz.markdown.compose.MarkdownSuccess
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.NoOpImageTransformerImpl
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.utils.resolveImageAlt
import org.intellij.markdown.MarkdownElementTypes

/**
 * Renders a note's Markdown. Every use of the third-party renderer goes through here, so it can be swapped out.
 *
 * - Links open only when [SafeLinks] allows them.
 * - Images are never loaded: no image module is included, and an image shows as its alt text.
 * - Checkboxes call [onTaskToggle] with the offset of their `[` in [content], for [TaskLists.toggle]. When it is null
 *   they are read-only.
 * - With [lazy], only the blocks on screen are composed. It needs a bounded height and must not sit inside another
 *   vertical scroll.
 */
@Composable
fun MarkdownText(
    content: String,
    modifier: Modifier = Modifier,
    onTaskToggle: ((offset: Int) -> Unit)? = null,
    onLinkBlocked: (String) -> Unit = {},
    lazy: Boolean = false,
) {
    val platformHandler = LocalUriHandler.current
    val safeHandler = remember(platformHandler, onLinkBlocked) { SafeUriHandler(platformHandler, onLinkBlocked) }
    val components =
        remember(onTaskToggle) {
            markdownComponents(
                checkbox = { model ->
                    val offset = model.node.startOffset
                    Checkbox(
                        checked = TaskLists.isChecked(model.content, offset),
                        onCheckedChange = onTaskToggle?.let { toggle -> { _ -> toggle(offset) } },
                        enabled = onTaskToggle != null,
                    )
                },
                image = { model ->
                    val alt = model.node.resolveImageAlt(model.content)
                    if (!alt.isNullOrBlank()) {
                        Text(
                            text = alt,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }
    // Images inside text become alt text while the text is built, so the renderer never makes an image placeholder.
    // The image component above only covers images the renderer lays out as blocks.
    val altColor = MaterialTheme.colorScheme.onSurfaceVariant
    val annotator =
        remember(altColor) {
            markdownAnnotator { source, child ->
                if (child.type != MarkdownElementTypes.IMAGE) return@markdownAnnotator false
                val alt = child.resolveImageAlt(source)
                if (!alt.isNullOrBlank()) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = altColor)) { append(alt) }
                }
                true
            }
        }
    CompositionLocalProvider(LocalUriHandler provides safeHandler) {
        Markdown(
            content = content,
            imageTransformer = NoOpImageTransformerImpl(),
            annotator = annotator,
            components = components,
            modifier = modifier.fillMaxWidth(),
            success = { state, successComponents, successModifier ->
                if (lazy) {
                    LazyMarkdownSuccess(state, successComponents, successModifier)
                } else {
                    MarkdownSuccess(state, successComponents, successModifier)
                }
            },
        )
    }
}
