package com.mowtiie.writa.feature.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.ListDetailPanes
import com.mowtiie.writa.core.ui.PaneHint
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.markdown.MarkdownPreview
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.ui.ConfirmDialog
import com.mowtiie.writa.feature.notes.ui.LocalOpenNote
import com.mowtiie.writa.feature.notes.ui.NoteSearchActions
import com.mowtiie.writa.feature.notes.ui.TagFilterActions
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_restore_from_trash
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever_message_many
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever_title_many
import com.mowtiie.writa.shared.generated.resources.trash_pane_empty
import com.mowtiie.writa.shared.generated.resources.trash_preview_notice
import com.mowtiie.writa.shared.generated.resources.trash_restore
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The desktop's trash, laid out as Notes and Archive are: the list in its pane, and the note picked shown beside it,
 * read only, with Restore and Delete forever. A note leaves the pane once it leaves the trash.
 */
@Composable
internal fun TrashWithPreview(
    state: TrashUiState,
    actions: TrashActions,
    onOpenDrawer: () -> Unit,
    searchActions: NoteSearchActions = NoteSearchActions(),
    tagFilterActions: TagFilterActions = TagFilterActions(),
) {
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Gone from the trash (restored, deleted, or deleted on another device): nothing to show.
    val open = state.notes.firstOrNull { it.id == openId }
    ListDetailPanes(
        detailOpen = open != null,
        list = {
            CompositionLocalProvider(LocalOpenNote provides open?.id) {
                TrashScreen(
                    state,
                    actions,
                    onOpenDrawer,
                    onOpenNote = { openId = it },
                    searchActions = searchActions,
                    tagFilterActions = tagFilterActions,
                )
            }
        },
        detail = {
            if (open != null) {
                TrashedNote(
                    note = open,
                    onRestore = { actions.onRestore(listOf(open.id)) },
                    onDeleteForever = { actions.onDeleteForever(listOf(open.id)) },
                    onClose = { openId = null },
                )
            }
        },
        empty = { PaneHint(stringResource(Res.string.trash_pane_empty)) },
    )
}

/** A note in the trash, read only: its bar has Restore and Delete forever (after asking), and a line says why. */
@Composable
internal fun TrashedNote(
    note: Note,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    onClose: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    // Its own surface, so the bar and the text take the theme's colours.
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
            ) {
                val up = stringResource(Res.string.navigate_up)
                TooltipIconButton(label = up, onClick = onClose) {
                    Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { confirmDelete = true }) {
                    Icon(
                        painterResource(Res.drawable.ic_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.trash_delete_forever), color = MaterialTheme.colorScheme.error)
                }
                FilledTonalButton(onClick = onRestore) {
                    Icon(
                        painterResource(Res.drawable.ic_restore_from_trash),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.trash_restore))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(Res.string.trash_preview_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                )
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val content = note.content.orEmpty()
                val modifier = Modifier.widthIn(max = ReadingWidth).fillMaxSize()
                val padding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
                val header: LazyListScope.() -> Unit = { noteHeader(note) }
                if (LocalRenderMarkdown.current) {
                    MarkdownPreview(content = content, modifier = modifier, contentPadding = padding, header = header)
                } else {
                    LazyColumn(modifier = modifier, contentPadding = padding) {
                        header()
                        item(contentType = "text") {
                            Text(
                                content,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = pluralStringResource(Res.plurals.trash_delete_forever_title_many, 1, 1),
            message = pluralStringResource(Res.plurals.trash_delete_forever_message_many, 1, 1),
            confirmLabel = stringResource(Res.string.trash_delete_forever),
            onConfirm = {
                confirmDelete = false
                onDeleteForever()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** The title and the tags, above the text. */
private fun LazyListScope.noteHeader(note: Note) {
    if (note.title.isNotBlank()) {
        item(contentType = "title") {
            Text(
                text = note.title,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = LocalSerifFont.current,
                modifier = Modifier.semantics { heading() },
            )
        }
    }
    if (note.tags.isNotEmpty()) {
        item(contentType = "tags") {
            Text(
                text = note.tags.joinToString("  ") { "#$it" },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** The text's widest, as in the editor. */
private val ReadingWidth = 720.dp
