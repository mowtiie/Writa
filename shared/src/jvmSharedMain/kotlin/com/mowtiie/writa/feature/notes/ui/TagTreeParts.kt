package com.mowtiie.writa.feature.notes.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.feature.notes.TagBranchRow
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.tag_collapse
import com.mowtiie.writa.shared.generated.resources.tag_expand
import com.mowtiie.writa.shared.generated.resources.tag_level
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val TagIndent = 20.dp

/** Deeper tags are indented no further, so their names keep some room. */
private const val MAX_INDENTED_LEVELS = 6

/** How far a tag's row is indented for its level in a tag tree. */
internal fun tagIndent(tag: String): Dp = TagIndent * minOf(TagPath.depth(tag), MAX_INDENTED_LEVELS)

/** Opens or closes a branch of a tag tree. */
@Composable
internal fun BranchChevron(
    isOpen: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painterResource(Res.drawable.ic_chevron_right),
            contentDescription = stringResource(if (isOpen) Res.string.tag_collapse else Res.string.tag_expand),
            modifier = Modifier.rotate(if (isOpen) 90f else 0f),
        )
    }
}

/**
 * For a row with a checkbox in a tag tree: screen readers get its level and, on a branch, opening and closing as an
 * action of the row. A top-level tag with nothing under it is left as it was.
 */
@Composable
internal fun Modifier.tagTreeSemantics(
    row: TagBranchRow,
    onToggleBranch: () -> Unit,
): Modifier {
    val depth = TagPath.depth(row.tag)
    if (depth == 0 && !row.hasChildren) return this
    val description = "${TagPath.name(row.tag)}, ${stringResource(Res.string.tag_level, depth + 1)}"
    val action = stringResource(if (row.isOpen) Res.string.tag_collapse else Res.string.tag_expand)
    return semantics {
        contentDescription = description
        if (row.canToggle) {
            customActions =
                listOf(
                    CustomAccessibilityAction(action) {
                        onToggleBranch()
                        true
                    },
                )
        }
    }
}
