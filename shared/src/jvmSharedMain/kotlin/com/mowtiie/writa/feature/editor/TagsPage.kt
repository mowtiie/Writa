package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.BackHandler
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.columnTopBarColors
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.list.SearchTopBar
import com.mowtiie.writa.feature.tags.NewTagDialog
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_tags_create
import com.mowtiie.writa.shared.generated.resources.editor_tags_empty
import com.mowtiie.writa.shared.generated.resources.editor_tags_none
import com.mowtiie.writa.shared.generated.resources.editor_tags_search
import com.mowtiie.writa.shared.generated.resources.editor_tags_title
import com.mowtiie.writa.shared.generated.resources.ic_add
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_new_label
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.tag_new
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The note's tags on a page of their own, opened from the editor's Tags menu item or its tag line. Every tag in use,
 * to tick on or off for this note, as many as wanted. 🔍 in the top bar turns it into a search, which also creates a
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
    val choices = TagEntry.inOrder(state.tagChoices, order)
    var naming by rememberSaveable { mutableStateOf(false) }
    if (naming) {
        NewTagDialog(
            existing = state.knownTags,
            onCreate = { name ->
                actions.onTagInputChange(name)
                actions.onTagCommit()
            },
            onDismiss = { naming = false },
            message = null,
        )
    }

    ReadableColumn {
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
                        onSubmit = actions.onTagCommit,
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
                            CreateTagRow(creatable, onClick = actions.onTagCommit)
                        }
                    }
                    items(choices, key = { Tags.key(it) }) { tag ->
                        val checked = Tags.contains(state.draft.tags, tag)
                        TagChoiceRow(tag, checked, onToggle = { actions.onTagToggle(tag) })
                    }
                    if (choices.isEmpty() && creatable == null) {
                        item(key = "empty") {
                            NoTags(searching, onCreate = { naming = true }, Modifier.fillParentMaxSize())
                        }
                    }
                }
            }
        }
    }
}

/**
 * No tag exists yet: said in the middle of the page, with a button that names the first one. While searching, the
 * search is that way, so only the words show.
 */
@Composable
private fun NoTags(
    searching: Boolean,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(36.dp),
    ) {
        Icon(
            painterResource(Res.drawable.ic_label),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Text(
            text = stringResource(if (searching) Res.string.editor_tags_empty else Res.string.editor_tags_none),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
        if (!searching) {
            Button(onClick = onCreate, modifier = Modifier.padding(top = 24.dp)) {
                Icon(painterResource(Res.drawable.ic_new_label), contentDescription = null, Modifier.size(18.dp))
                Text(stringResource(Res.string.tag_new), Modifier.padding(start = 8.dp))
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
    tag: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        checked = checked,
        onCheckedChange = { onToggle() },
        colors = rowColors(),
        leadingContent = { Checkbox(checked = checked, onCheckedChange = null) },
        modifier = Modifier.padding(horizontal = RowMargin),
    ) { Text(tag) }
}

/** The page's own colour behind the rows; a ticked row is filled as selected. */
@Composable
private fun rowColors() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** The space between a ticked row's rounded fill and the screen's edges. */
private val RowMargin = 16.dp

/** The tags page's list, for tests that scroll it. */
const val TAG_CHOICES = "tag_choices"
