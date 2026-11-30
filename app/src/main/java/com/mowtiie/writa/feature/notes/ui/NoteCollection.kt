package com.mowtiie.writa.feature.notes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_action_copy
import com.mowtiie.writa.shared.generated.resources.notes_action_failed
import com.mowtiie.writa.shared.generated.resources.notes_action_share
import com.mowtiie.writa.shared.generated.resources.notes_copied
import com.mowtiie.writa.shared.generated.resources.notes_select
import com.mowtiie.writa.shared.generated.resources.notes_select_all
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

/**
 * Something the user can do to notes, optionally after being asked to confirm. In a selection bar, an action with an
 * [icon] is a button and one without is in the ⋮ menu.
 */
internal class NoteAction(
    val label: String,
    val icon: DrawableResource? = null,
    val confirmation: Confirmation? = null,
    /** Running it leaves the selection as it is, as Select all does; any other action ends it. */
    val keepsSelection: Boolean = false,
    val run: () -> Unit,
)

internal class Confirmation(
    val title: String,
    val message: String,
)

/**
 * A screen that lists some of the notes, such as the archive or the trash. A long press selects a note; while any are
 * selected, a tap selects or unselects one and the top bar acts on all of them ([actionsFor] the selected notes),
 * with Select all, and with Share and Copy text for one note when [canShare]. Without a selection, a tap calls
 * [onOpen], or selects the note when there is none. Screen readers get each note's actions as custom actions.
 *
 * The selection is kept by note id, survives the process being killed, and only includes listed notes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteCollection(
    title: String,
    emptyText: String,
    notes: List<Note>,
    isLoaded: Boolean,
    actionFailed: Boolean,
    onMessageShown: () -> Unit,
    onOpenDrawer: () -> Unit,
    actionsFor: @Composable (List<Note>) -> List<NoteAction>,
    modifier: Modifier = Modifier,
    onOpen: ((Note) -> Unit)? = null,
    canShare: Boolean = false,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val snackbarHost = remember { SnackbarHostState() }
    val failedText = stringResource(Res.string.notes_action_failed)
    LaunchedEffect(actionFailed) {
        if (actionFailed) {
            snackbarHost.showSnackbar(failedText)
            onMessageShown()
        }
    }

    var selection by rememberSaveable(saver = SelectionSaver) { mutableStateOf(emptySet()) }
    val selected = notes.filter { it.id in selection }
    val selecting = selected.isNotEmpty()
    val toggle: (Note) -> Unit = { note ->
        val current = selected.mapTo(LinkedHashSet()) { it.id }
        selection = if (note.id in current) current - note.id else current + note.id
    }
    BackHandler(enabled = selecting) { selection = emptySet() }

    var confirming by remember { mutableStateOf<NoteAction?>(null) }
    // An action ends the selection; one that asks first keeps it until the user confirms.
    val request: (NoteAction) -> Unit = { action ->
        when {
            action.confirmation != null -> {
                confirming = action
            }

            action.keepsSelection -> {
                action.run()
            }

            else -> {
                selection = emptySet()
                action.run()
            }
        }
    }
    val dates = remember { NoteDates() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.notes_copied)

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (selecting) {
                val single = selected.singleOrNull()
                val actions =
                    actionsFor(selected) +
                        buildList {
                            if (canShare && single != null) {
                                add(
                                    NoteAction(
                                        stringResource(Res.string.notes_action_share),
                                    ) { shareNote(context, single) },
                                )
                                add(
                                    NoteAction(stringResource(Res.string.notes_action_copy)) {
                                        if (copyNote(
                                                context,
                                                single,
                                            )
                                        ) {
                                            scope.launch { snackbarHost.showSnackbar(copied) }
                                        }
                                    },
                                )
                            }
                            if (selected.size < notes.size) {
                                add(
                                    NoteAction(stringResource(Res.string.notes_select_all), keepsSelection = true) {
                                        selection = notes.mapTo(LinkedHashSet()) { it.id }
                                    },
                                )
                            }
                        }
                SelectionTopBar(
                    count = selected.size,
                    actions = actions,
                    onAction = request,
                    onClose = { selection = emptySet() },
                    scrollBehavior = scrollBehavior,
                )
            } else {
                TopAppBar(
                    title = { TopBarTitle(title) },
                    navigationIcon = { DrawerButton(onOpenDrawer) },
                    actions = topBarActions,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(
                contentPadding =
                    PaddingValues(start = NoteListMargin, end = NoteListMargin, top = 8.dp, bottom = 16.dp),
                // One segmented group, as on the notes list.
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                    val actions = actionsFor(listOf(note))
                    NoteListItem(
                        note = note,
                        dates = dates,
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = notes.size),
                        onClick = { if (selecting || onOpen == null) toggle(note) else onOpen(note) },
                        onLongClick = { toggle(note) },
                        onLongClickLabel = stringResource(Res.string.notes_select),
                        selected = if (selecting) note.id in selection else null,
                        modifier =
                            Modifier
                                .semantics {
                                    customActions =
                                        actions.map { action ->
                                            CustomAccessibilityAction(action.label) {
                                                request(action)
                                                true
                                            }
                                        }
                                },
                    )
                }
            }
            if (isLoaded && notes.isEmpty()) EmptyLabel(emptyText)
        }
    }

    confirming?.let { action ->
        action.confirmation?.let { confirmation ->
            ConfirmDialog(
                title = confirmation.title,
                message = confirmation.message,
                confirmLabel = action.label,
                onConfirm = {
                    confirming = null
                    selection = emptySet()
                    action.run()
                },
                onDismiss = { confirming = null },
            )
        }
    }
}

private val SelectionSaver =
    Saver<MutableState<Set<Long>>, LongArray>(
        save = { it.value.toLongArray() },
        restore = { mutableStateOf(it.toSet()) },
    )

@Composable
private fun EmptyLabel(text: String) {
    Box(Modifier.fillMaxSize().padding(36.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
