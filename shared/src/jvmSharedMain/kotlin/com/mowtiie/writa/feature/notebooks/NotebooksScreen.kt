package com.mowtiie.writa.feature.notebooks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.navigation.NotebookAction
import com.mowtiie.writa.navigation.NotebookNavState
import com.mowtiie.writa.navigation.NotebooksEmpty
import com.mowtiie.writa.navigation.actionIcon
import com.mowtiie.writa.navigation.actionLabels
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_archive
import com.mowtiie.writa.shared.generated.resources.drawer_settings
import com.mowtiie.writa.shared.generated.resources.drawer_trash
import com.mowtiie.writa.shared.generated.resources.ic_archive
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_folder
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.ic_settings
import com.mowtiie.writa.shared.generated.resources.notebook_actions
import com.mowtiie.writa.shared.generated.resources.notebook_new
import com.mowtiie.writa.shared.generated.resources.notebook_notes
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notebook_pinned
import com.mowtiie.writa.shared.generated.resources.notebook_recent_heading
import com.mowtiie.writa.shared.generated.resources.notebook_search
import com.mowtiie.writa.shared.generated.resources.notebook_search_none
import com.mowtiie.writa.shared.generated.resources.notebooks_all_notes
import com.mowtiie.writa.shared.generated.resources.notebooks_more_heading
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Where the Notebooks tab leads. */
class NotebooksNavigation(
    val onOpenNotebook: (String) -> Unit = {},
    val onOpenNotes: () -> Unit = {},
    val onOpenArchive: () -> Unit = {},
    val onOpenTrash: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    /** Asks for a new top-level notebook. */
    val onNew: () -> Unit = {},
    /** Asks for something to be done with a notebook: pinning, renaming, moving, deleting, a notebook inside it. */
    val onAction: (id: String, action: NotebookAction) -> Unit = { _, _ -> },
)

/**
 * The Notebooks tab: the notebooks to go into, one level at a time (a notebook's own view lists the ones inside it).
 * From the top: a search over every notebook, All notes, the pinned and recent notebooks, the top-level notebooks
 * with how many notes each holds (the ones inside it included), and Archive, Trash and Settings. Typing in the search
 * replaces all of that with what it finds, each with the path to it. A long press on a notebook offers its actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebooksScreen(
    nav: NotebookNavState,
    navigation: NotebooksNavigation,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()
    // Closed, so each top-level notebook counts what is inside it too.
    val topLevel = remember(nav.all, nav.counts) { NotebookTree.flatten(nav.all, emptySet(), nav.counts) }
    val pinned = remember(nav.all, nav.pinned) { NotebookFinder.existing(nav.all, nav.pinned) }
    val recent =
        remember(nav.all, nav.recent, pinned) {
            NotebookFinder
                .existing(nav.all, nav.recent)
                .filter { match -> pinned.none { it.id == match.id } }
                .take(RECENT_SHOWN)
        }
    val found =
        remember(
            nav.all,
            nav.recent,
            query,
        ) { if (searching) NotebookFinder.find(nav.all, query, nav.recent) else emptyList() }
    val separator = stringResource(Res.string.notebook_path_separator)
    val actions = navigation.onAction
    Scaffold(
        topBar = {
            val new = stringResource(Res.string.notebook_new)
            TopAppBar(
                title = { TopBarTitle(stringResource(Res.string.notebooks_title)) },
                actions = {
                    TooltipIconButton(label = new, onClick = navigation.onNew) {
                        Icon(painterResource(Res.drawable.ic_plus), contentDescription = new)
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.notebook_search)) },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (searching) {
                if (found.isEmpty()) {
                    item {
                        Text(
                            stringResource(Res.string.notebook_search_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                items(found, key = { "found-${it.id}" }) { match ->
                    NotebookListRow(
                        match.id,
                        match.name,
                        supporting =
                            match.path
                                .dropLast(1)
                                .joinToString(separator)
                                .ifEmpty { null },
                        pinned = match.id in nav.pinned,
                        navigation = navigation,
                    )
                }
            } else {
                item {
                    PlaceRow(Res.string.notebooks_all_notes, Res.drawable.ic_notes, navigation.onOpenNotes)
                }
                if (pinned.isNotEmpty()) {
                    item { SectionHeading(Res.string.notebook_pinned) }
                    items(pinned, key = { "pinned-${it.id}" }) { match ->
                        NotebookListRow(
                            match.id,
                            match.name,
                            match.path
                                .dropLast(1)
                                .joinToString(separator)
                                .ifEmpty { null },
                            pinned = true,
                            navigation = navigation,
                        )
                    }
                }
                if (recent.isNotEmpty()) {
                    item { SectionHeading(Res.string.notebook_recent_heading) }
                    items(recent, key = { "recent-${it.id}" }) { match ->
                        NotebookListRow(
                            match.id,
                            match.name,
                            match.path
                                .dropLast(1)
                                .joinToString(separator)
                                .ifEmpty { null },
                            pinned = match.id in nav.pinned,
                            navigation = navigation,
                        )
                    }
                }
                item { SectionHeading(Res.string.notebooks_title) }
                if (topLevel.isEmpty()) item { NotebooksEmpty(navigation.onNew, inset = 16.dp) }
                items(topLevel, key = { "notebook-${it.id}" }) { node ->
                    NotebookListRow(
                        node.id,
                        node.name,
                        supportingCount = node.shownCount,
                        pinned = node.id in nav.pinned,
                        navigation = navigation,
                    )
                }
                item { SectionHeading(Res.string.notebooks_more_heading) }
                item { PlaceRow(Res.string.drawer_archive, Res.drawable.ic_archive, navigation.onOpenArchive) }
                item { PlaceRow(Res.string.drawer_trash, Res.drawable.ic_delete, navigation.onOpenTrash) }
                item { PlaceRow(Res.string.drawer_settings, Res.drawable.ic_settings, navigation.onOpenSettings) }
            }
        }
    }
}

private const val RECENT_SHOWN = 3

@Composable
private fun SectionHeading(title: StringResource) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** A place that is not a notebook: All notes, Archive, Trash, Settings. */
@Composable
private fun PlaceRow(
    label: StringResource,
    icon: DrawableResource,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        modifier = Modifier.combinedClickable(onClick = onClick),
    )
}

/**
 * A notebook to go into: its folder and name, under it where it sits ([supporting]) or how many notes it holds
 * ([supportingCount], the notes inside its notebooks too), and › to say it opens. A tap opens it; a long press, or a
 * screen reader's custom actions, offer pinning, renaming, moving and deleting.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotebookListRow(
    id: String,
    name: String,
    supporting: String? = null,
    supportingCount: Int? = null,
    pinned: Boolean,
    navigation: NotebooksNavigation,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val labels = actionLabels(pinned)
    val menu = stringResource(Res.string.notebook_actions)
    Box {
        ListItem(
            headlineContent = { Text(name, maxLines = 1) },
            supportingContent = {
                val text =
                    supporting ?: supportingCount?.let { pluralStringResource(Res.plurals.notebook_notes, it, it) }
                if (text != null) Text(text, maxLines = 1)
            },
            leadingContent = { Icon(painterResource(Res.drawable.ic_folder), contentDescription = null) },
            trailingContent = { Icon(painterResource(Res.drawable.ic_chevron_right), contentDescription = null) },
            modifier =
                Modifier
                    .combinedClickable(
                        onClick = { navigation.onOpenNotebook(id) },
                        onLongClick = { menuOpen = true },
                        onLongClickLabel = menu,
                    ).semantics {
                        customActions =
                            NotebookAction.entries.map { action ->
                                CustomAccessibilityAction(labels.getValue(action)) {
                                    navigation.onAction(id, action)
                                    true
                                }
                            }
                    },
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            for (action in NotebookAction.entries) {
                DropdownMenuItem(
                    text = { Text(labels.getValue(action)) },
                    leadingIcon = { Icon(painterResource(actionIcon(action, pinned)), contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        navigation.onAction(id, action)
                    },
                )
            }
        }
    }
}
