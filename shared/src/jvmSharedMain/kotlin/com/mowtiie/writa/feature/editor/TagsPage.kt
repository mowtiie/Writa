package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.BackHandler
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.feature.notes.TagBranchRow
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.TagTree
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.list.SearchTopBar
import com.mowtiie.writa.feature.notes.ui.BranchChevron
import com.mowtiie.writa.feature.notes.ui.tagIndent
import com.mowtiie.writa.feature.notes.ui.tagTreeSemantics
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_tags_create
import com.mowtiie.writa.shared.generated.resources.editor_tags_empty
import com.mowtiie.writa.shared.generated.resources.editor_tags_search
import com.mowtiie.writa.shared.generated.resources.editor_tags_title
import com.mowtiie.writa.shared.generated.resources.ic_add
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The note's tags on a page of their own, opened from the editor's Tags menu item or its tag line. Every tag in use,
 * as a tree, to tick on or off for this note, as many as wanted. 🔍 in the top bar turns it into a search, which also creates a
 * tag that does not exist yet (Done or Enter). The note's own tags come first, then the others most used first, in
 * the order they had when the page opened. Back closes the search first, then returns to the note; the tags are part
 * of the note's draft, saved with it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TagsPage(
    state: EditorUiState,
    actions: EditorActions,
    onClose: () -> Unit,
) {
    // The search stays open while there's text in it, also after the app is restored.
    var searching by rememberSaveable { mutableStateOf(state.tagInput.isNotEmpty()) }
    val closeSearch = {
        searching = false
        actions.onTagInputChange("")
    }
    BackHandler(onBack = { if (searching) closeSearch() else onClose() })
    OnShortcut(Shortcut.Close) { if (searching) closeSearch() else onClose() }
    val creatable = state.creatableTag
    // The order is fixed when the page opens, so a row does not jump away from the finger that ticked it.
    val opened = rememberSaveable { ArrayList(TagEntry.choices(state.knownTags, state.draft.tags, "").map(Tags::key)) }
    // Unsaved tags go first (the note's own, then the ones made here) and keep their place whether ticked or not.
    val order = (state.pickerTags.map(Tags::key) + opened).distinct()
    // Every tag, whatever is typed: the tree picks what to show and keeps the levels above a match.
    val all = TagEntry.inOrder(TagEntry.choices(state.pickerTags + state.knownTags, state.draft.tags, ""), order)
    // Open to begin with: the way to each tag the note has.
    var open by rememberSaveable {
        mutableStateOf(
            ArrayList(
                state.draft.tags
                    .flatMap(TagPath::ancestors)
                    .map(Tags::key)
                    .distinct(),
            ),
        )
    }
    val rows = TagTree.rows(all, state.tagInput) { Tags.key(it) in open }
    val toggleBranch = { tag: String ->
        val key = Tags.key(tag)
        open = ArrayList(if (key in open) open - key else open + key)
    }
    // A tag made under a closed branch would be out of sight.
    val create = {
        creatable?.let { name -> open = ArrayList(open + TagPath.ancestors(name).map(Tags::key)) }
        actions.onTagCommit()
    }

    Scaffold(
        topBar = {
            val colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            if (searching) {
                SearchTopBar(
                    search = state.tagInput,
                    onChange = actions.onTagInputChange,
                    onClose = closeSearch,
                    scrollBehavior = null,
                    hint = stringResource(Res.string.editor_tags_search),
                    onSubmit = create,
                    colors = colors,
                )
            } else {
                TopAppBar(
                    title = { TopBarTitle(stringResource(Res.string.editor_tags_title)) },
                    navigationIcon = {
                        val up = stringResource(Res.string.navigate_up)
                        TooltipIconButton(label = up, onClick = onClose) {
                            Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                        }
                    },
                    actions = {
                        val search = stringResource(Res.string.notes_menu_search)
                        TooltipIconButton(label = search, onClick = { searching = true }) {
                            Icon(painterResource(Res.drawable.ic_search), contentDescription = search)
                        }
                    },
                    colors = colors,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize()
                .imePadding(),
        ) {
            LazyColumn(
                Modifier.weight(1f).testTag(TAG_CHOICES),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                // Ticked rows are filled: a small gap keeps them apart, as in a segmented list.
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (creatable != null) {
                    item(key = "create") {
                        CreateTagRow(creatable, onClick = create)
                    }
                }
                items(rows, key = { Tags.key(it.tag) }) { row ->
                    TagChoiceRow(
                        row = row,
                        checked = Tags.contains(state.draft.tags, row.tag),
                        onToggle = { actions.onTagToggle(row.tag) },
                        onToggleBranch = { toggleBranch(row.tag) },
                    )
                }
                if (rows.isEmpty() && creatable == null) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(Res.string.editor_tags_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Adds the typed text as a new tag: a single-action list item. */
@Composable
private fun CreateTagRow(
    tag: String,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    ListItem(
        onClick = onClick,
        colors = rowColors().copy(contentColor = primary, leadingContentColor = primary),
        leadingContent = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
        modifier = Modifier.padding(horizontal = RowMargin),
    ) { Text(stringResource(Res.string.editor_tags_create, tag)) }
}

/**
 * A tag to tick on or off: a multi-select list item. It is read out as a checkbox, and a ticked tag shows it twice,
 * with its checkbox and a filled row, so the choice never depends on colour alone.
 */
@Composable
private fun TagChoiceRow(
    row: TagBranchRow,
    checked: Boolean,
    onToggle: () -> Unit,
    onToggleBranch: () -> Unit,
) {
    val chevron: (@Composable () -> Unit)? =
        if (row.hasChildren) {
            { BranchChevron(row.isOpen, row.canToggle, onToggleBranch) }
        } else {
            null
        }
    ListItem(
        checked = checked,
        onCheckedChange = { onToggle() },
        colors = rowColors(),
        leadingContent = { Checkbox(checked = checked, onCheckedChange = null) },
        trailingContent = chevron,
        modifier =
            Modifier
                .padding(start = RowMargin + tagIndent(row.tag), end = RowMargin)
                .tagTreeSemantics(row, onToggleBranch),
    ) { Text(TagPath.name(row.tag)) }
}

/** The page's own colour behind the rows; a ticked row is filled as selected. */
@Composable
private fun rowColors() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** The space between a ticked row's rounded fill and the screen's edges. */
private val RowMargin = 16.dp

/** The tags page's list, for tests that scroll it. */
const val TAG_CHOICES = "tag_choices"
