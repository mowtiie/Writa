package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.UndoState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.BackHandler
import com.mowtiie.writa.core.ui.CollectEvents
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.EditorOpenMode
import com.mowtiie.writa.core.ui.FadeBetween
import com.mowtiie.writa.core.ui.IconButton
import com.mowtiie.writa.core.ui.IconToggleButton
import com.mowtiie.writa.core.ui.Loading
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.MenuEntry
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TextButton
import com.mowtiie.writa.core.ui.TextFieldMenu
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.WritaMenu
import com.mowtiie.writa.core.ui.markdown.FormatAction
import com.mowtiie.writa.core.ui.markdown.LinkQuery
import com.mowtiie.writa.core.ui.markdown.ListContinuationInput
import com.mowtiie.writa.core.ui.markdown.LocalNoteLinkClick
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.markdown.LocalTableEdit
import com.mowtiie.writa.core.ui.markdown.LocatedTable
import com.mowtiie.writa.core.ui.markdown.MarkdownFormatting
import com.mowtiie.writa.core.ui.markdown.MarkdownPreview
import com.mowtiie.writa.core.ui.markdown.NoteLinks
import com.mowtiie.writa.core.ui.markdown.TableAction
import com.mowtiie.writa.core.ui.markdown.TableCell
import com.mowtiie.writa.core.ui.markdown.TableDocument
import com.mowtiie.writa.core.ui.markdown.TableEditing
import com.mowtiie.writa.core.ui.markdown.TableTransfer
import com.mowtiie.writa.core.ui.markdown.format
import com.mowtiie.writa.core.ui.markdown.listIndentKeys
import com.mowtiie.writa.core.ui.markdown.setHeading
import com.mowtiie.writa.core.ui.markdown.tableAction
import com.mowtiie.writa.core.ui.markdown.toggleTask
import com.mowtiie.writa.core.ui.menuItemIcon
import com.mowtiie.writa.core.ui.plainTextClipEntry
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.core.ui.tabMovesFocus
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.core.ui.theme.NoteTextTheme
import com.mowtiie.writa.core.ui.theme.NotebookMark
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.NotebookPickerSheet
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_backlinks
import com.mowtiie.writa.shared.generated.resources.editor_content_placeholder
import com.mowtiie.writa.shared.generated.resources.editor_discard
import com.mowtiie.writa.shared.generated.resources.editor_discard_message
import com.mowtiie.writa.shared.generated.resources.editor_discard_title
import com.mowtiie.writa.shared.generated.resources.editor_error_empty_title
import com.mowtiie.writa.shared.generated.resources.editor_format_bold
import com.mowtiie.writa.shared.generated.resources.editor_format_checklist
import com.mowtiie.writa.shared.generated.resources.editor_format_code
import com.mowtiie.writa.shared.generated.resources.editor_format_heading
import com.mowtiie.writa.shared.generated.resources.editor_format_indent
import com.mowtiie.writa.shared.generated.resources.editor_format_italic
import com.mowtiie.writa.shared.generated.resources.editor_format_link
import com.mowtiie.writa.shared.generated.resources.editor_format_list
import com.mowtiie.writa.shared.generated.resources.editor_format_numbered_list
import com.mowtiie.writa.shared.generated.resources.editor_format_outdent
import com.mowtiie.writa.shared.generated.resources.editor_format_quote
import com.mowtiie.writa.shared.generated.resources.editor_format_strikethrough
import com.mowtiie.writa.shared.generated.resources.editor_format_table
import com.mowtiie.writa.shared.generated.resources.editor_heading_level
import com.mowtiie.writa.shared.generated.resources.editor_heading_none
import com.mowtiie.writa.shared.generated.resources.editor_hint_content
import com.mowtiie.writa.shared.generated.resources.editor_hint_title
import com.mowtiie.writa.shared.generated.resources.editor_keep_editing
import com.mowtiie.writa.shared.generated.resources.editor_link_create
import com.mowtiie.writa.shared.generated.resources.editor_link_missing_message
import com.mowtiie.writa.shared.generated.resources.editor_link_missing_title
import com.mowtiie.writa.shared.generated.resources.editor_links_updated
import com.mowtiie.writa.shared.generated.resources.editor_loading
import com.mowtiie.writa.shared.generated.resources.editor_menu_archive
import com.mowtiie.writa.shared.generated.resources.editor_menu_delete
import com.mowtiie.writa.shared.generated.resources.editor_menu_pin
import com.mowtiie.writa.shared.generated.resources.editor_menu_save
import com.mowtiie.writa.shared.generated.resources.editor_menu_tags
import com.mowtiie.writa.shared.generated.resources.editor_menu_unarchive
import com.mowtiie.writa.shared.generated.resources.editor_menu_unpin
import com.mowtiie.writa.shared.generated.resources.editor_mode_edit
import com.mowtiie.writa.shared.generated.resources.editor_mode_preview
import com.mowtiie.writa.shared.generated.resources.editor_mode_split
import com.mowtiie.writa.shared.generated.resources.editor_mode_write
import com.mowtiie.writa.shared.generated.resources.editor_preview_empty
import com.mowtiie.writa.shared.generated.resources.editor_redo
import com.mowtiie.writa.shared.generated.resources.editor_save_failed
import com.mowtiie.writa.shared.generated.resources.editor_title_edit
import com.mowtiie.writa.shared.generated.resources.editor_title_new
import com.mowtiie.writa.shared.generated.resources.editor_trash_failed
import com.mowtiie.writa.shared.generated.resources.editor_unavailable
import com.mowtiie.writa.shared.generated.resources.editor_undo
import com.mowtiie.writa.shared.generated.resources.ic_archive
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_format_bold
import com.mowtiie.writa.shared.generated.resources.ic_format_checklist
import com.mowtiie.writa.shared.generated.resources.ic_format_code
import com.mowtiie.writa.shared.generated.resources.ic_format_h1
import com.mowtiie.writa.shared.generated.resources.ic_format_h2
import com.mowtiie.writa.shared.generated.resources.ic_format_h3
import com.mowtiie.writa.shared.generated.resources.ic_format_h4
import com.mowtiie.writa.shared.generated.resources.ic_format_h5
import com.mowtiie.writa.shared.generated.resources.ic_format_h6
import com.mowtiie.writa.shared.generated.resources.ic_format_heading
import com.mowtiie.writa.shared.generated.resources.ic_format_indent_decrease
import com.mowtiie.writa.shared.generated.resources.ic_format_indent_increase
import com.mowtiie.writa.shared.generated.resources.ic_format_italic
import com.mowtiie.writa.shared.generated.resources.ic_format_link
import com.mowtiie.writa.shared.generated.resources.ic_format_list
import com.mowtiie.writa.shared.generated.resources.ic_format_list_numbered
import com.mowtiie.writa.shared.generated.resources.ic_format_quote
import com.mowtiie.writa.shared.generated.resources.ic_format_strikethrough
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.ic_notebook
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_pin
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.ic_redo
import com.mowtiie.writa.shared.generated.resources.ic_save
import com.mowtiie.writa.shared.generated.resources.ic_table
import com.mowtiie.writa.shared.generated.resources.ic_undo
import com.mowtiie.writa.shared.generated.resources.ic_visibility
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notebook_choose
import com.mowtiie.writa.shared.generated.resources.notebook_none
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notebook_pick_title
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_message
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_title
import com.mowtiie.writa.shared.generated.resources.table_copied_csv
import com.mowtiie.writa.shared.generated.resources.table_edit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * True on the desktop: the editor bar holds Write / Preview / Split and the save state, formatting floats over the
 * text, and Save keeps the note open. The phone's editor is unchanged.
 */
val LocalDesktopEditor = staticCompositionLocalOf { false }

/** What the user can do in the editor. */
class EditorActions(
    val onTitleChange: (String) -> Unit = {},
    val onContentChange: (String) -> Unit = {},
    val onContentSelectionChange: (TextRange) -> Unit = {},
    val onModeChange: (EditorMode) -> Unit = {},
    val onPinToggle: () -> Unit = {},
    val onTagInputChange: (String) -> Unit = {},
    val onTagCommit: () -> Unit = {},
    val onTagToggle: (String) -> Unit = {},
    val onTagPickerOpened: () -> Unit = {},
    val onTagPickerClosed: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onArchiveToggle: () -> Unit = {},
    val onTrash: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onClose: () -> Unit = {},
    /** The user chose to keep editing after being asked to close (see [EditorScreen]'s `closeRequests`). */
    val onCloseCancelled: () -> Unit = {},
    /** A `[[Title]]` link was clicked in the formatted note. */
    val onNoteLink: (String) -> Unit = {},
    val onCreateLinkedNote: () -> Unit = {},
    val onMissingLinkDismissed: () -> Unit = {},
    /** Opens another note (one a link led to): over this one on the phone, in its place on the desktop. */
    val onOpenNote: (Long, String?) -> Unit = { _, _ -> },
    val onJumped: () -> Unit = {},
    /** Files the note in a notebook, or in none (null). */
    val onNotebookPicked: (String?) -> Unit = {},
    /** Makes a notebook at the top level, from the picker. */
    val onCreateNotebook: suspend (String) -> NewNotebook = { NewNotebook.Invalid },
)

/** Opens the notebook picker for the note in the editor; the line above the title calls it. */
internal val LocalOpenNotebook = staticCompositionLocalOf<() -> Unit> { {} }

/** How the editor opens another note a link leads to; provided by whatever hosts the editor. */
val LocalNoteOpener = staticCompositionLocalOf<(Long, String?) -> Unit> { { _, _ -> } }

/** The view a note with text opens in: the chosen one, or the one last used. */
private fun DisplayPrefs.preferredMode(): EditorMode =
    when (openMode) {
        EditorOpenMode.Preview -> EditorMode.Preview
        EditorOpenMode.Write -> EditorMode.Write
        EditorOpenMode.LastUsed -> if (lastModeWrite) EditorMode.Write else EditorMode.Preview
    }

@Composable
fun EditorDestination(
    onClose: () -> Unit,
    viewModel: EditorViewModel =
        LocalDesktopEditor.current.let { desktop ->
            val prefs = LocalDisplayPrefs.current
            appViewModel { app ->
                EditorViewModel(
                    createSavedStateHandle(),
                    app.noteRepository,
                    keepOpenOnSave = desktop,
                    notebookRepository = app.notebookRepository,
                    preferredMode = prefs.preferredMode(),
                    onModeChosen = { mode ->
                        app.applicationScope.launch {
                            app.settingsStore.setLastModeWrite(mode != EditorMode.Preview)
                        }
                    },
                    defaultNotebook = prefs.defaultNotebook,
                )
            }
        },
    closeRequests: Int = 0,
    onCloseCancelled: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openNote = LocalNoteOpener.current
    val actions =
        remember(viewModel, onClose, onCloseCancelled, openNote) {
            EditorActions(
                onTitleChange = viewModel::onTitleChange,
                onContentChange = viewModel::onContentChange,
                onContentSelectionChange = viewModel::onContentSelectionChange,
                onModeChange = viewModel::onModeChange,
                onNotebookPicked = viewModel::onNotebookPicked,
                onCreateNotebook = viewModel::createNotebook,
                onPinToggle = viewModel::onPinToggle,
                onTagInputChange = viewModel::onTagInputChange,
                onTagCommit = viewModel::onTagCommit,
                onTagToggle = viewModel::onTagToggle,
                onTagPickerOpened = viewModel::onTagPickerOpened,
                onTagPickerClosed = viewModel::onTagPickerClosed,
                onSave = viewModel::onSave,
                onArchiveToggle = viewModel::onArchiveToggle,
                onTrash = viewModel::onTrash,
                onMessageShown = viewModel::onMessageShown,
                onClose = onClose,
                onCloseCancelled = onCloseCancelled,
                onNoteLink = viewModel::onNoteLink,
                onCreateLinkedNote = viewModel::onCreateLinkedNote,
                onMissingLinkDismissed = viewModel::onMissingLinkDismissed,
                onOpenNote = openNote,
                onJumped = viewModel::onJumped,
            )
        }
    // `[[Title]]` links in the formatted note go to the view model, which finds the note.
    CompositionLocalProvider(LocalNoteLinkClick provides actions.onNoteLink) {
        EditorScreen(state, actions, viewModel.events, closeRequests)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    actions: EditorActions,
    events: Flow<EditorEvent> = emptyFlow(),
    /**
     * Raised by a host that wants the editor gone (the desktop's list opening another note in its place): each new
     * value is handled as Back is, so unsaved changes are still asked about first.
     */
    closeRequests: Int = 0,
) {
    CollectEvents(events) { event ->
        when (event) {
            EditorEvent.Close -> actions.onClose()
            is EditorEvent.OpenNote -> actions.onOpenNote(event.id, event.heading)
        }
    }
    state.missingLink?.let { title -> MissingNoteDialog(title, actions) }

    val snackbarHost = remember { SnackbarHostState() }
    val message = state.message?.let { messageText(it) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHost.showSnackbar(message)
            actions.onMessageShown()
        }
    }

    var showDiscard by rememberSaveable { mutableStateOf(false) }
    var showTrash by rememberSaveable { mutableStateOf(false) }
    var tagsOpen by rememberSaveable { mutableStateOf(false) }
    var notebookOpen by rememberSaveable { mutableStateOf(false) }
    val requestClose = { if (state.hasUnsavedChanges) showDiscard = true else actions.onClose() }
    BackHandler(enabled = !tagsOpen, onBack = requestClose)
    val currentRequestClose by rememberUpdatedState(requestClose)
    LaunchedEffect(closeRequests) { if (closeRequests > 0) currentRequestClose() }
    // The desktop's keys (nothing on the phone): Esc is Back, so unsaved changes are still asked about.
    val editable = state.load == EditorLoad.Ready && !tagsOpen && !showDiscard && !showTrash
    OnShortcut(Shortcut.Save, enabled = editable && !state.isSaving) { actions.onSave() }
    OnShortcut(Shortcut.Close, enabled = !tagsOpen && !showDiscard && !showTrash) { currentRequestClose() }
    // The desktop edits the tags in place, under the title; the phone opens the tags page.
    val tagField = if (LocalDesktopEditor.current) remember { InlineTagField() } else null
    val openTags = {
        actions.onTagPickerOpened()
        if (tagField != null) tagField.isOpen = true else tagsOpen = true
    }

    val ready = state.load == EditorLoad.Ready
    // Held here rather than in the pages, so the text and its undo history survive a visit to the tags page.
    val content = if (ready) rememberContentField(state, actions) else null
    // The table editor, for the table at an offset in the note (from the formatted note, or the Table button).
    var editingTable by remember { mutableStateOf<LocatedTable?>(null) }
    var pickingTable by remember { mutableStateOf(false) }
    val insertTable: (() -> Unit)? = content?.let { { pickingTable = true } }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copiedCsv = stringResource(Res.string.table_copied_csv)
    val copyTable: (TableDocument, Boolean) -> Unit = { table, say ->
        scope.launch {
            clipboard.setClipEntry(plainTextClipEntry(copiedCsv, TableTransfer.toCsv(table)))
            if (say) snackbarHost.showSnackbar(copiedCsv)
        }
    }
    val copyTableAt: ((Int) -> Unit)? =
        content?.let { field ->
            { offset -> TableDocument.at(field.text.toString(), offset)?.let { copyTable(it.table, true) } }
        }
    val editTable: ((Int) -> Boolean)? =
        content?.let { field ->
            { offset: Int -> TableDocument.at(field.text.toString(), offset)?.also { editingTable = it } != null }
        }

    if (tagsOpen && ready) {
        TagsPage(
            state = state,
            actions = actions,
            onClose = {
                tagsOpen = false
                actions.onTagPickerClosed()
            },
        )
    } else {
        CompositionLocalProvider(
            LocalInlineTagField provides tagField,
            LocalTableEdit provides editTable,
            LocalTableInsert provides insertTable,
            LocalTableCopy provides copyTableAt,
            LocalOpenNotebook provides { notebookOpen = true },
        ) {
            EditorScaffold(state, actions, content, snackbarHost, requestClose, { showTrash = true }, openTags)
        }
    }

    if (notebookOpen && ready) {
        NotebookPickerSheet(
            notebooks = state.notebooks,
            selectedId = state.draft.notebookId,
            onPick = actions.onNotebookPicked,
            onCreate = actions.onCreateNotebook,
            onDismiss = { notebookOpen = false },
            sideSheet = LocalDesktopEditor.current,
        )
    }
    if (pickingTable && content != null) {
        TableSizeDialog(
            onPick = { columns, rows ->
                pickingTable = false
                val edit = TableEditing.insert(content.text, content.selection.end, columns, rows)
                content.edit {
                    replace(edit.start, edit.end, edit.replacement)
                    selection = TextRange(edit.selectionStart, edit.selectionEnd)
                }
            },
            onDismiss = { pickingTable = false },
        )
    }
    editingTable?.let { located ->
        TableEditorDialog(
            initial = located.table,
            // The table's text replaced in one go: one step to undo.
            onDone = { table ->
                content?.edit { replace(located.start, located.end, table.toMarkdown()) }
                editingTable = null
            },
            onCancel = { editingTable = null },
            // The dialog says so itself: the snackbar is behind it.
            onCopy = { table -> copyTable(table, false) },
        )
    }
    if (showDiscard) {
        AlertDialog(
            onDismissRequest = {
                showDiscard = false
                actions.onCloseCancelled()
            },
            title = { Text(stringResource(Res.string.editor_discard_title)) },
            text = { DialogContent { Text(stringResource(Res.string.editor_discard_message)) } },
            confirmButton = {
                TextButton(onClick = {
                    showDiscard = false
                    actions.onClose()
                }) { Text(stringResource(Res.string.editor_discard)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscard = false
                    actions.onCloseCancelled()
                }) { Text(stringResource(Res.string.editor_keep_editing)) }
            },
        )
    }
    if (showTrash) {
        AlertDialog(
            onDismissRequest = { showTrash = false },
            title = { Text(stringResource(Res.string.notes_trash_confirm_title)) },
            text = { DialogContent { Text(stringResource(Res.string.notes_trash_confirm_message)) } },
            confirmButton = {
                TextButton(onClick = {
                    showTrash = false
                    actions.onTrash()
                }) { Text(stringResource(Res.string.editor_menu_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showTrash = false }) { Text(stringResource(Res.string.notes_confirm_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScaffold(
    state: EditorUiState,
    actions: EditorActions,
    content: TextFieldState?,
    snackbarHost: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onTrash: () -> Unit,
    onOpenTags: () -> Unit,
) {
    val desktop = LocalDesktopEditor.current
    val focus = LocalFocusManager.current
    val onModeSelect: (EditorMode) -> Unit = { mode ->
        // Nothing to type into on the preview.
        if (mode == EditorMode.Preview) focus.clearFocus()
        actions.onModeChange(mode)
    }
    val markdown = LocalRenderMarkdown.current
    OnShortcut(Shortcut.NextView, enabled = desktop && markdown && state.load == EditorLoad.Ready) {
        onModeSelect(EditorMode.entries[(state.mode.ordinal + 1) % EditorMode.entries.size])
    }
    Scaffold(
        topBar = {
            if (desktop) {
                DesktopEditorTopBar(state, actions, onNavigateUp, onTrash, onOpenTags, onModeSelect)
            } else {
                EditorTopBar(
                    state = state,
                    actions = actions,
                    onNavigateUp = onNavigateUp,
                    onTrash = onTrash,
                    onOpenTags = onOpenTags,
                    onModeSelect = if (markdown) onModeSelect else null,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost, Modifier.navigationBarsPadding()) },
        containerColor = MaterialTheme.colorScheme.background,
        // The pages reach the bottom edge: the format toolbar's colour runs behind the navigation bar, and each page
        // keeps its own content clear of it.
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        bottomBar = { if (desktop && state.load == EditorLoad.Ready) EditorStatusLine(state, actions, content) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            when (state.load) {
                EditorLoad.Loading -> {
                    LoadingNote()
                }

                EditorLoad.Unavailable -> {
                    UnavailableNote()
                }

                EditorLoad.Ready -> {
                    if (content != null) {
                        NoteTextTheme {
                            if (desktop) {
                                DesktopEditorPages(state, actions, content, onOpenTags)
                            } else {
                                EditorPages(state, actions, content, onOpenTags)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorTopBar(
    state: EditorUiState,
    actions: EditorActions,
    onNavigateUp: () -> Unit,
    onTrash: () -> Unit,
    onOpenTags: () -> Unit,
    /** Write ⇄ Preview; null for plain-text notes, which have no preview. */
    onModeSelect: ((EditorMode) -> Unit)?,
) {
    val editable = state.load == EditorLoad.Ready
    TopAppBar(
        // No title: the note is the page.
        title = {},
        navigationIcon = {
            val up = stringResource(Res.string.navigate_up)
            TooltipIconButton(label = up, onClick = onNavigateUp) {
                Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
            }
        },
        actions = {
            if (!editable) return@TopAppBar
            // Save and Write ⇄ Preview sit in the bar; everything else is in ⋮. The toggle shows where it goes: a
            // pencil to write while reading, an eye to read while writing.
            val save = stringResource(Res.string.editor_menu_save)
            TooltipIconButton(label = save, onClick = actions.onSave, enabled = !state.isSaving) {
                Icon(painterResource(Res.drawable.ic_save), contentDescription = save)
            }
            if (onModeSelect != null) {
                val previewing = state.mode == EditorMode.Preview
                val label =
                    stringResource(if (previewing) Res.string.editor_mode_edit else Res.string.editor_mode_preview)
                TooltipIconButton(
                    label = label,
                    onClick = { onModeSelect(if (previewing) EditorMode.Write else EditorMode.Preview) },
                ) {
                    Icon(
                        painterResource(if (previewing) Res.drawable.ic_edit else Res.drawable.ic_visibility),
                        contentDescription = label,
                    )
                }
            }
            EditorMoreMenu(state, actions, onTrash, onOpenTags)
        },
        // The page's colour, scrolled or not.
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.background,
            ),
    )
}

/** The overflow button and its menu: pin, tags, and for a saved note archive and move to the trash. */
@Composable
internal fun EditorMoreMenu(
    state: EditorUiState,
    actions: EditorActions,
    onTrash: () -> Unit,
    onOpenTags: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    // The menu shares a box with its button so it opens under ⋮, not at the start of the actions.
    Box {
        val more = stringResource(Res.string.notes_menu_more)
        TooltipIconButton(label = more, onClick = { menuOpen = true }) {
            Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = more)
        }
        val pinned = state.draft.pinned
        val note =
            listOf(
                MenuEntry(
                    stringResource(pinToggleLabel(pinned)),
                    // Filled when pinned, outlined when not, as in the list.
                    leadingIcon = menuItemIcon(if (pinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline),
                ) {
                    menuOpen = false
                    actions.onPinToggle()
                },
                MenuEntry(stringResource(Res.string.editor_menu_tags), menuItemIcon(Res.drawable.ic_label)) {
                    menuOpen = false
                    onOpenTags()
                },
            )
        // Only a saved note can be archived or moved to the trash.
        val filing =
            if (state.isNew) {
                emptyList()
            } else {
                listOf(
                    MenuEntry(
                        stringResource(archiveToggleLabel(state.archived)),
                        leadingIcon = menuItemIcon(Res.drawable.ic_archive),
                        enabled = !state.isSaving,
                    ) {
                        menuOpen = false
                        actions.onArchiveToggle()
                    },
                    MenuEntry(
                        stringResource(Res.string.editor_menu_delete),
                        leadingIcon = menuItemIcon(Res.drawable.ic_delete),
                        enabled = !state.isSaving,
                    ) {
                        menuOpen = false
                        onTrash()
                    },
                )
            }
        WritaMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, groups = { listOf(note, filing) })
    }
}

/** The note's text to write in, or its preview, as the top bar's toggle chose; kept in the view model. */
@Composable
private fun EditorPages(
    state: EditorUiState,
    actions: EditorActions,
    content: TextFieldState,
    onOpenTags: () -> Unit,
) {
    if (!LocalRenderMarkdown.current) {
        // Plain text: just the fields, as before Markdown support.
        WithoutPersonalizedLearning { WritePage(state, actions, content, onOpenTags, markdown = false) }
        return
    }
    FadeBetween(state.mode, key = { it }, Modifier.fillMaxSize()) { mode ->
        if (mode == EditorMode.Preview) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                NotePreview(state, content, Modifier.widthIn(max = writingWidth()), onJumped = actions.onJumped)
            }
        } else {
            WithoutPersonalizedLearning { WritePage(state, actions, content, onOpenTags) }
        }
    }
}

/**
 * The content field's text and selection. The field owns them while the editor is open and the view model mirrors
 * them; it starts from the view model's copy, which is what comes back after the app is restored. Nothing is pushed
 * back into the field, because a mirror one frame behind would undo what was just typed.
 */
@Composable
private fun rememberContentField(
    state: EditorUiState,
    actions: EditorActions,
): TextFieldState {
    // Not saveable: the view model already keeps the text, and a long note shouldn't be saved twice.
    val field =
        remember {
            val text = state.draft.content
            val selection = state.contentSelection
            TextFieldState(
                text,
                TextRange(selection.start.coerceIn(0, text.length), selection.end.coerceIn(0, text.length)),
            )
        }
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(field) {
        var reportedText = field.text.toString()
        var reportedSelection = field.selection
        snapshotFlow { field.text to field.selection }.collect { (text, selection) ->
            if (!text.contentEquals(reportedText)) {
                reportedText = text.toString()
                currentActions.onContentChange(reportedText)
            }
            if (selection != reportedSelection) {
                reportedSelection = selection
                currentActions.onContentSelectionChange(selection)
            }
        }
    }
    return field
}

@Composable
internal fun WritePage(
    state: EditorUiState,
    actions: EditorActions,
    content: TextFieldState,
    onOpenTags: () -> Unit,
    markdown: Boolean = true,
    /** The desktop's page: a centred writing column, its formatting in the bar above it (not a bar under it). */
    desktop: Boolean = false,
    /** The note's text, for the desktop's format bar to hand the focus back to. */
    contentFocus: FocusRequester = remember { FocusRequester() },
) {
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(state.titleMissing) { if (state.titleMissing) titleFocus.requestFocus() }
    LaunchedEffect(Unit) { if (state.isNew && state.draft.title.isEmpty()) titleFocus.requestFocus() }

    // The toolbar is for the text, so it shows only while the text is being edited: while the content has focus, or
    // the toolbar itself (a keyboard user tabbing from the text to its buttons).
    var contentFocused by remember { mutableStateOf(false) }
    var toolbarFocused by remember { mutableStateOf(false) }
    val showToolbar = markdown && (contentFocused || toolbarFocused)
    // The formatting from the keyboard (the desktop's), while the note's text has the focus.
    for ((shortcut, action) in FormatKeys) {
        OnShortcut(shortcut, enabled = markdown && contentFocused) { content.format(action) }
    }
    for ((level, shortcut) in Shortcut.TextStyles.withIndex()) {
        OnShortcut(shortcut, enabled = markdown && contentFocused) { content.setHeading(level) }
    }

    if (desktop) {
        // A column of at most [writingWidth], centred, so long lines stay readable on a wide window.
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = writingWidth())
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 24.dp),
            ) {
                val emptyTitle = stringResource(Res.string.editor_error_empty_title)
                val titleError = if (state.titleMissing) emptyTitle else null
                TitleField(
                    title = state.draft.title,
                    onTitleChange = actions.onTitleChange,
                    error = titleError,
                    modifier = Modifier.focusRequester(titleFocus),
                )
                // The tags are in the footer, as Joplin has them.
                Spacer(Modifier.height(16.dp))
                // The right-click menu: the platform's text actions, then (for Markdown) the formatting.
                TextFieldMenu(items = { if (markdown) formattingMenuItems(content) else emptyList() }) {
                    ContentField(
                        content = content,
                        markdown = markdown,
                        noteTitles = state.noteTitles,
                        modifier =
                            Modifier
                                .onFocusChanged { contentFocused = it.hasFocus }
                                .focusRequester(contentFocus)
                                .then(if (markdown) Modifier.listIndentKeys(content) else Modifier),
                    )
                }
            }
        }
        return
    }

    // The toolbar sits above the keyboard; the fields scroll in the space left. Without the toolbar, the fields keep
    // clear of the navigation bar themselves.
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .then(if (showToolbar) Modifier else Modifier.navigationBarsPadding()),
    ) {
        // On a wide window (a tablet) the column stays readable, in the middle; the whole width scrolls it.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            Column(Modifier.widthIn(max = writingWidth()).fillMaxWidth().padding(16.dp)) {
                val titleError = if (state.titleMissing) stringResource(Res.string.editor_error_empty_title) else null
                NotebookChip(state, Modifier.align(Alignment.Start))
                TitleField(state.draft.title, actions.onTitleChange, titleError, Modifier.focusRequester(titleFocus))
                if (state.draft.tags.isNotEmpty()) TagLine(state.draft.tags, onOpenTags)
                // The one line on the page: it parts the note's title and tags from its text.
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                ContentField(
                    content = content,
                    markdown = markdown,
                    noteTitles = state.noteTitles,
                    modifier =
                        Modifier
                            .onFocusChanged { contentFocused = it.hasFocus }
                            .focusRequester(contentFocus)
                            .then(if (markdown) Modifier.listIndentKeys(content) else Modifier)
                            // The desktop's window answers these; on the phone, a hardware keyboard's reach the field.
                            .then(
                                if (markdown &&
                                    LocalShortcuts.current == null
                                ) {
                                    Modifier.formatKeys(content)
                                } else {
                                    Modifier
                                },
                            ),
                )
            }
        }
        if (showToolbar) {
            // What the cursor's line is, for the buttons that depend on it.
            val headingLevel by remember(content) {
                derivedStateOf { MarkdownFormatting.headingLevel(content.text, content.selection.start) }
            }
            val canIndent by remember(content) {
                derivedStateOf {
                    MarkdownFormatting.canIndent(
                        content.text,
                        content.selection.start,
                        content.selection.end,
                    )
                }
            }
            val canOutdent by remember(content) {
                derivedStateOf {
                    MarkdownFormatting.canOutdent(content.text, content.selection.start, content.selection.end)
                }
            }
            val active by remember(content) {
                derivedStateOf {
                    MarkdownFormatting.activeStyles(content.text, content.selection.start, content.selection.end)
                }
            }
            val editTable = LocalTableEdit.current
            val insertTable = LocalTableInsert.current
            val tableCell by remember(content) {
                derivedStateOf { TableEditing.cellAt(content.text, content.selection.start) }
            }
            FormatToolbar(
                modifier = Modifier.onFocusChanged { toolbarFocused = it.hasFocus },
                onAction = { action ->
                    content.formatOrEditTable(action, editTable, insertTable)
                    contentFocus.requestFocus()
                },
                headingLevel = headingLevel,
                fixed = {
                    // `undoState` is still experimental in foundation 1.13; `UndoState` itself is stable.
                    @OptIn(ExperimentalFoundationApi::class)
                    val history = content.undoState
                    UndoRedoButtons(history, afterChange = { contentFocus.requestFocus() })
                    ToolbarDivider()
                },
                enabled = { button ->
                    when (button) {
                        FormatButton.Indent -> canIndent
                        FormatButton.Outdent -> canOutdent
                        else -> true
                    }
                },
                checked = { button -> if (button.action in FormatToggles) button.action in active else null },
                context = {
                    tableCell?.let { cell ->
                        PhoneTableButtons(
                            cell,
                            onEdit =
                                editTable?.let { edit ->
                                    { edit(content.selection.start) }
                                },
                        ) { action ->
                            content.tableAction(action)
                            contentFocus.requestFocus()
                        }
                        ToolbarDivider()
                    }
                },
            )
        }
    }
}

/** The phone toolbar's table buttons: a row below, a column to the right, delete either, and Edit table. */
@Composable
private fun PhoneTableButtons(
    cell: TableCell,
    onEdit: (() -> Unit)?,
    onAction: (TableAction) -> Unit,
) {
    for (button in listOf(
        TableActionButtons.rowBelow,
        TableActionButtons.columnRight,
        TableActionButtons.deleteRow,
        TableActionButtons.deleteColumn,
    )) {
        IconButton(onClick = { onAction(button.action) }, enabled = TableActionButtons.enabled(button, cell)) {
            Icon(painterResource(button.icon), contentDescription = stringResource(button.label))
        }
    }
    if (onEdit != null) {
        val label = stringResource(Res.string.table_edit)
        IconButton(onClick = { onEdit() }) {
            Icon(painterResource(Res.drawable.ic_edit), contentDescription = label)
        }
    }
}

/**
 * The note's title, without a box: large serif type, as Preview and the notes list set it, with a placeholder until
 * something is typed. Screen readers hear "Title" as its label. A missing title shows below it and as a semantic error.
 */
@Composable
private fun TitleField(
    title: String,
    onTitleChange: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(Res.string.editor_hint_title)
    val style = MaterialTheme.typography.headlineMedium.copy(fontFamily = LocalSerifFont.current)
    val focus = LocalFocusManager.current
    BasicTextField(
        value = title,
        onValueChange = onTitleChange,
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        maxLines = TITLE_MAX_LINES,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier =
            modifier
                .fillMaxWidth()
                // A title has no use for a tab: Tab goes on to the note's text.
                .tabMovesFocus(focus)
                .semantics {
                    contentDescription = label
                    // The editor has no title in its bar: the note's own title is what names the screen.
                    heading()
                    error?.let { error(it) }
                },
        decorationBox = { innerTextField ->
            Box {
                if (title.isEmpty()) Placeholder(label, style)
                innerTextField()
            }
        },
    )
    if (error != null) {
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/**
 * The note's text, without a box: body type with a placeholder until something is typed, labelled "Content". While a
 * `[[` link is typed in Markdown, the other notes' titles are suggested under the cursor ([LinkSuggestions]).
 */
@Composable
private fun ContentField(
    content: TextFieldState,
    markdown: Boolean,
    modifier: Modifier = Modifier,
    noteTitles: List<String> = emptyList(),
) {
    val label = stringResource(Res.string.editor_hint_content)
    val placeholder = stringResource(Res.string.editor_content_placeholder)
    val style = MaterialTheme.typography.bodyLarge
    val focus = LocalFocusManager.current
    val layout = remember { TextLayoutHolder() }
    var focused by remember { mutableStateOf(false) }
    val suggestions = rememberLinkSuggestions(content, noteTitles, enabled = markdown && focused)
    // A table is lined up as the cursor leaves it, so its pipes stay tidy without stopping to line them up by hand.
    if (markdown) {
        LaunchedEffect(content) {
            var table: Int? = null
            snapshotFlow { content.selection.start }.collect { cursor ->
                fun tableAt(at: Int) =
                    if (TableEditing.isIn(
                            content.text,
                            at,
                        )
                    ) {
                        TableDocument.at(content.text.toString(), at)?.start
                    } else {
                        null
                    }
                val left = table
                val here = tableAt(cursor)
                if (left != null && left != here) {
                    TableEditing.lineUp(content.text, left, cursor)?.let { edit ->
                        content.edit {
                            replace(edit.start, edit.end, edit.replacement)
                            selection = TextRange(edit.selectionStart)
                        }
                    }
                    table = tableAt(content.selection.start)
                } else {
                    table = here
                }
            }
        }
    }
    Box {
        BasicTextField(
            state = content,
            inputTransformation = if (markdown) ListContinuationInput else null,
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = CONTENT_MIN_LINES),
            textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            onTextLayout = { getResult -> layout.get = getResult },
            // The suggestions' keys come first; in a list, Tab indents (the caller's listIndentKeys sees it next);
            // anywhere else it leaves the text.
            modifier =
                Modifier
                    .onPreviewKeyEvent(suggestions::onKey)
                    .onFocusChanged { focused = it.hasFocus }
                    .then(modifier)
                    .fillMaxWidth()
                    .tabMovesFocus(focus)
                    .semantics { contentDescription = label },
            decorator =
                TextFieldDecorator { innerTextField ->
                    Box {
                        if (content.text.isEmpty()) Placeholder(placeholder, style)
                        innerTextField()
                    }
                },
        )
        LinkSuggestions(suggestions, suggestions.titles, suggestions.query?.start, layout)
    }
}

/** The field's text layout, kept for placing the suggestions at the cursor. */
private class TextLayoutHolder {
    var get: () -> TextLayoutResult? = { null }
}

/** What is suggested while a `[[` link is typed in [content], and the keys that work the list. */
private class LinkSuggestionState(
    private val content: TextFieldState,
) {
    // Set on each composition from the text, so plain fields: the keys and the list read the latest.
    var query: LinkQuery? = null
    var titles: List<String> = emptyList()
    var highlight by mutableIntStateOf(0)

    /** Where the link starts whose suggestions were dismissed (Esc, a click elsewhere): none until another starts. */
    var dismissedAt by mutableStateOf<Int?>(null)

    val shown: Boolean get() = titles.isNotEmpty()

    fun pick(title: String) {
        val query = query ?: return
        val cursor = content.selection.start
        val edit = NoteLinks.complete(content.text, query, cursor, title)
        content.edit {
            replace(edit.start, edit.end, edit.replacement)
            selection = TextRange(edit.selectionStart)
        }
    }

    fun dismiss() {
        dismissedAt = query?.start
    }

    fun onKey(event: KeyEvent): Boolean {
        if (!shown || event.type != KeyEventType.KeyDown) return false
        when (event.key) {
            Key.DirectionDown -> highlight = (highlight + 1).coerceAtMost(titles.lastIndex)
            Key.DirectionUp -> highlight = (highlight - 1).coerceAtLeast(0)
            Key.Enter, Key.NumPadEnter, Key.Tab -> titles.getOrNull(highlight)?.let(::pick)
            else -> return false
        }
        return true
    }
}

@Composable
private fun rememberLinkSuggestions(
    content: TextFieldState,
    noteTitles: List<String>,
    enabled: Boolean,
): LinkSuggestionState {
    val state = remember(content) { LinkSuggestionState(content) }
    val query by remember(content) {
        derivedStateOf {
            val selection = content.selection
            if (selection.collapsed) NoteLinks.queryAt(content.text, selection.start) else null
        }
    }
    val active = query?.takeIf { enabled && it.start != state.dismissedAt }
    state.query = active
    state.titles = active?.let { NoteLinks.suggest(noteTitles, it.query) }.orEmpty()
    LaunchedEffect(active?.query) { state.highlight = 0 }
    // A new link (or none) forgets the last one's dismissal.
    LaunchedEffect(query?.start) { if (query?.start != state.dismissedAt) state.dismissedAt = null }
    // Esc closes the list, not the note (registered while it shows, so after the editor's).
    OnShortcut(Shortcut.Close, enabled = state.shown) { state.dismiss() }
    return state
}

/**
 * The titles for the link being typed, just under the cursor, most likely first. It doesn't take the focus, so typing
 * goes on narrowing it; ↑ ↓ move through it, Enter or Tab (or a click) completes the link, Esc closes it.
 */
@Composable
private fun LinkSuggestions(
    state: LinkSuggestionState,
    // Passed in, not read from [state]: they are plain fields, so a change must come as an argument to redraw.
    titles: List<String>,
    anchor: Int?,
    layout: TextLayoutHolder,
) {
    if (titles.isEmpty() || anchor == null) return
    val cursor = layout.get()?.getCursorRect(anchor)
    val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
    val offset = cursor?.let { IntOffset(it.left.roundToInt(), it.bottom.roundToInt() + gap) } ?: IntOffset.Zero
    Popup(
        offset = offset,
        onDismissRequest = state::dismiss,
        properties = PopupProperties(focusable = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.widthIn(min = 200.dp, max = 320.dp),
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                titles.forEachIndexed { index, title ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .then(
                                    if (index == state.highlight) {
                                        Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                                    } else {
                                        Modifier
                                    },
                                ).clickable { state.pick(title) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            painterResource(Res.drawable.ic_notes),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/** What an empty field is for, in its own type but quieter. Not read out: the field's label says it already. */
@Composable
private fun Placeholder(
    text: String,
    style: TextStyle,
) {
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

/**
 * Where the note is filed, as a chip: the notebook icon and the notebook's path (`Work › Projects`), or "No notebook".
 * A tap opens the picker. Not shown until there is a notebook to choose, or the note is in one. Given less room than
 * its name needs, the name is shortened with an ellipsis.
 */
@Composable
internal fun NotebookChip(
    state: EditorUiState,
    modifier: Modifier = Modifier,
) {
    val path = NotebookTree.path(state.notebooks, state.draft.notebookId)
    val filed = path.map { it.name }
    if (state.notebooks.isEmpty() && filed.isEmpty()) return
    val separator = stringResource(Res.string.notebook_path_separator)
    val text = if (filed.isEmpty()) stringResource(Res.string.notebook_none) else filed.joinToString(separator)
    val open = LocalOpenNotebook.current
    val choose = stringResource(Res.string.notebook_choose)
    Surface(
        onClick = open,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        // A 48dp touch target, which also spaces the chip from the title.
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .semantics { onClick(label = choose, action = null) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            NotebookIcon(path.isNotEmpty())
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/**
 * What leads a note's notebook chip: the colour of its top-level notebook, or the folder while it is in none. Both
 * take the same room, so the line does not move when a notebook is chosen.
 */
@Composable
private fun NotebookIcon(filed: Boolean) {
    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
        if (filed) {
            NotebookMark()
        } else {
            Icon(
                painterResource(Res.drawable.ic_notebook),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The note's tags as a quiet line under the title, as Preview shows them. A tap opens the tags page. */
@Composable
private fun TagLine(
    tags: List<String>,
    onOpenTags: () -> Unit,
) {
    Text(
        text = tags.joinToString("  ") { "#$it" },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        // A 48dp touch target, which also spaces the line from the title.
        modifier =
            Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClickLabel = stringResource(Res.string.editor_menu_tags), onClick = onOpenTags),
    )
}

/**
 * Formatting for the content field. Each button works on the content's selection, even while another field has focus.
 * [fixed] stays in place at the start (for undo and redo); the formatting buttons scroll beside it, in groups with a
 * divider between them. A toggle ([checked] not null) is lit while the selection has it.
 */
@Composable
private fun FormatToolbar(
    onAction: (FormatAction) -> Unit,
    headingLevel: Int = 0,
    enabled: (FormatButton) -> Boolean = { true },
    checked: (FormatButton) -> Boolean? = { null },
    fixed: @Composable RowScope.() -> Unit = {},
    /** Buttons for where the cursor is (in a table), first in the scrolling part. */
    context: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // A pill floating over the foot of the page (a prototype), clear of the navigation bar when the keyboard is closed.
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.semantics { isTraversalGroup = true },
        ) {
            // The toolbar's own row doesn't centre its children, which leaves a divider at the top.
            Row(verticalAlignment = Alignment.CenterVertically) {
                fixed()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
                ) {
                    context()
                    for ((index, group) in FormatButton.groups.withIndex()) {
                        if (index > 0) ToolbarDivider()
                        for (button in group) {
                            if (button == FormatButton.Heading) {
                                HeadingButton(headingLevel, onClick = { onAction(button.action) })
                            } else {
                                val icon: @Composable () -> Unit = {
                                    Icon(
                                        painterResource(button.icon),
                                        contentDescription = stringResource(button.label),
                                    )
                                }
                                val on = checked(button)
                                if (on != null) {
                                    IconToggleButton(
                                        checked = on,
                                        onCheckedChange = { onAction(button.action) },
                                        enabled = enabled(button),
                                        colors = formatToggleColors(),
                                        content = icon,
                                    )
                                } else {
                                    IconButton(
                                        onClick = { onAction(button.action) },
                                        enabled = enabled(button),
                                        content = icon,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Undo and redo for the content field: typing, toolbar actions and ticked checkboxes, each toolbar action as its own
 * step. The history covers the content only and starts empty each time the editor opens. Each button is disabled when
 * there's nothing to undo or redo.
 */
@Composable
private fun UndoRedoButtons(
    history: UndoState,
    afterChange: () -> Unit,
) {
    IconButton(
        onClick = {
            history.undo()
            afterChange()
        },
        enabled = history.canUndo,
    ) {
        Icon(painterResource(Res.drawable.ic_undo), contentDescription = stringResource(Res.string.editor_undo))
    }
    IconButton(
        onClick = {
            history.redo()
            afterChange()
        },
        enabled = history.canRedo,
    ) {
        Icon(painterResource(Res.drawable.ic_redo), contentDescription = stringResource(Res.string.editor_redo))
    }
}

/**
 * Steps the cursor's line through heading levels. It shows the line's level (H1 to H6, or the plain heading icon when
 * the line isn't one), in the accent colour when it's a heading, and says the level to screen readers.
 */
@Composable
internal fun HeadingButton(
    level: Int,
    onClick: () -> Unit,
) {
    val state =
        if (level == 0) {
            stringResource(Res.string.editor_heading_none)
        } else {
            stringResource(Res.string.editor_heading_level, level)
        }
    IconButton(onClick = onClick, modifier = Modifier.semantics { stateDescription = state }) {
        Icon(
            painterResource(headingIcons.getOrElse(level) { Res.drawable.ic_format_heading }),
            contentDescription = stringResource(Res.string.editor_format_heading),
            tint = if (level == 0) LocalContentColor.current else MaterialTheme.colorScheme.primary,
        )
    }
}

/** The Heading button's icon for each level; index 0 is a line that isn't a heading. */
internal val headingIcons =
    listOf(
        Res.drawable.ic_format_heading,
        Res.drawable.ic_format_h1,
        Res.drawable.ic_format_h2,
        Res.drawable.ic_format_h3,
        Res.drawable.ic_format_h4,
        Res.drawable.ic_format_h5,
        Res.drawable.ic_format_h6,
    )

/** A short line between groups of toolbar buttons. Decoration only: screen readers skip it. */
@Composable
internal fun ToolbarDivider() {
    VerticalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 4.dp).height(24.dp),
    )
}

/** The formatting the keyboard reaches, besides the text styles. */
internal val FormatKeys =
    listOf(
        Shortcut.Bold to FormatAction.Bold,
        Shortcut.Italic to FormatAction.Italic,
        Shortcut.Link to FormatAction.Link,
        Shortcut.Strikethrough to FormatAction.Strikethrough,
        Shortcut.Code to FormatAction.Code,
        Shortcut.NumberedList to FormatAction.NumberedList,
        Shortcut.BulletList to FormatAction.BulletList,
        Shortcut.Checklist to FormatAction.Checklist,
        Shortcut.Outdent to FormatAction.Outdent,
        Shortcut.Indent to FormatAction.Indent,
    )

/**
 * The formatting keys answered by the note's text field itself: the phone's, with a hardware keyboard (a Bluetooth
 * keyboard, a keyboard cover, DeX). The same keys as the desktop's, from the same lists.
 */
internal fun Modifier.formatKeys(content: TextFieldState): Modifier =
    onPreviewKeyEvent { event ->
        val shortcut = Shortcut.of(event) ?: return@onPreviewKeyEvent false
        content.answerFormatKey(shortcut)
    }

/** Formats the text as [shortcut] says, when it is a formatting or text style key; false for any other. */
internal fun TextFieldState.answerFormatKey(shortcut: Shortcut): Boolean {
    FormatKeys.firstOrNull { it.first == shortcut }?.let { (_, action) ->
        format(action)
        return true
    }
    val level = Shortcut.TextStyles.indexOf(shortcut)
    if (level < 0) return false
    setHeading(level)
    return true
}

/** The toolbar's buttons in their order on screen, each with the group it belongs to. */
internal enum class FormatButton(
    val action: FormatAction,
    val icon: DrawableResource,
    val label: StringResource,
    val group: Group,
) {
    Bold(FormatAction.Bold, Res.drawable.ic_format_bold, Res.string.editor_format_bold, Group.Text),
    Italic(FormatAction.Italic, Res.drawable.ic_format_italic, Res.string.editor_format_italic, Group.Text),
    Strikethrough(
        FormatAction.Strikethrough,
        Res.drawable.ic_format_strikethrough,
        Res.string.editor_format_strikethrough,
        Group.Text,
    ),
    Heading(FormatAction.Heading, Res.drawable.ic_format_heading, Res.string.editor_format_heading, Group.Text),
    BulletList(FormatAction.BulletList, Res.drawable.ic_format_list, Res.string.editor_format_list, Group.Lists),
    NumberedList(
        FormatAction.NumberedList,
        Res.drawable.ic_format_list_numbered,
        Res.string.editor_format_numbered_list,
        Group.Lists,
    ),
    Checklist(
        FormatAction.Checklist,
        Res.drawable.ic_format_checklist,
        Res.string.editor_format_checklist,
        Group.Lists,
    ),
    Indent(FormatAction.Indent, Res.drawable.ic_format_indent_increase, Res.string.editor_format_indent, Group.Lists),
    Outdent(
        FormatAction.Outdent,
        Res.drawable.ic_format_indent_decrease,
        Res.string.editor_format_outdent,
        Group.Lists,
    ),
    Quote(FormatAction.Quote, Res.drawable.ic_format_quote, Res.string.editor_format_quote, Group.Blocks),
    Code(FormatAction.Code, Res.drawable.ic_format_code, Res.string.editor_format_code, Group.Blocks),
    Link(FormatAction.Link, Res.drawable.ic_format_link, Res.string.editor_format_link, Group.Blocks),
    Table(FormatAction.Table, Res.drawable.ic_table, Res.string.editor_format_table, Group.Blocks),
    ;

    /** Text styles; lists and their nesting; quotes, code and links. */
    enum class Group { Text, Lists, Blocks }

    companion object {
        val groups: List<List<FormatButton>> = Group.entries.map { group -> entries.filter { it.group == group } }
    }
}

internal fun modeLabel(mode: EditorMode) =
    when (mode) {
        EditorMode.Write -> Res.string.editor_mode_write
        EditorMode.Preview -> Res.string.editor_mode_preview
        EditorMode.Split -> Res.string.editor_mode_split
    }

private const val LONG_NOTE_CHARS = 5_000
private const val PREVIEW_PAUSE_MS = 150L

/**
 * The note as it reads once formatted. The title and tags scroll with it. It shows the content field's own text, so
 * a tapped checkbox's offset matches the text it changes; the change goes through the field like typing, so it can be
 * undone and is saved with the rest of the note.
 */
@Composable
internal fun NotePreview(
    state: EditorUiState,
    content: TextFieldState,
    modifier: Modifier = Modifier,
    onJumped: () -> Unit = {},
    /** Beside the field being typed in: a long note is formatted again once the typing pauses. */
    settles: Boolean = false,
) {
    val draft = state.draft
    var settled by remember(content) { mutableStateOf(content.text.toString()) }
    if (settles) {
        LaunchedEffect(content) {
            snapshotFlow { content.text.toString() }.collectLatest {
                if (it.length > LONG_NOTE_CHARS) delay(PREVIEW_PAUSE_MS)
                settled = it
            }
        }
    }
    val text = if (settles) settled else content.text.toString()
    val openNote = LocalNoteOpener.current
    val chip = !LocalDesktopEditor.current
    // Scrolls behind the navigation bar, with room to read the end of the note above it.
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    MarkdownPreview(
        content = text,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + navigationBar),
        onTaskToggle = { offset ->
            // A box of the text as it was is left alone; the tick shows at once.
            if (content.text.contentEquals(text)) {
                content.toggleTask(offset)
                settled = content.text.toString()
            }
        },
        footer = { backlinks(state.backlinks) { openNote(it, null) } },
        jumpTo = state.jumpTo,
        onJumped = onJumped,
    ) {
        // The chip Write has, in the same place, so nothing moves between the two. The desktop's is in its bar.
        if (chip) item(contentType = "notebook") { NotebookChip(state) }
        if (draft.title.isNotBlank()) {
            item(contentType = "title") {
                Text(
                    text = draft.title,
                    // As Write's title field sets it.
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = LocalSerifFont.current,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        if (draft.tags.isNotEmpty()) {
            item(contentType = "tags") {
                Text(
                    text = draft.tags.joinToString("  ") { "#$it" },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        if (text.isBlank()) {
            item(contentType = "empty") {
                Text(
                    text = stringResource(Res.string.editor_preview_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        } else {
            item(contentType = "gap") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LoadingNote() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Loading()
        Text(
            text = stringResource(Res.string.editor_loading),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun UnavailableNote() {
    Box(Modifier.fillMaxSize().padding(36.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.editor_unavailable),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun messageText(message: EditorMessage): String =
    when (message) {
        EditorMessage.SaveFailed -> {
            stringResource(Res.string.editor_save_failed)
        }

        EditorMessage.TrashFailed -> {
            stringResource(Res.string.editor_trash_failed)
        }

        is EditorMessage.LinksUpdated -> {
            pluralStringResource(
                Res.plurals.editor_links_updated,
                message.count,
                message.count,
            )
        }
    }

private const val TITLE_MAX_LINES = 2
private const val CONTENT_MIN_LINES = 10

private fun pinToggleLabel(pinned: Boolean) = if (pinned) Res.string.editor_menu_unpin else Res.string.editor_menu_pin

private fun archiveToggleLabel(archived: Boolean) =
    if (archived) Res.string.editor_menu_unarchive else Res.string.editor_menu_archive

/** "Linked from" at the end of the formatted note: the notes that link here, each opening that note. */
private fun LazyListScope.backlinks(
    links: List<Backlink>,
    onOpen: (Long) -> Unit,
) {
    if (links.isEmpty()) return
    item(contentType = "backlinks") {
        Column(Modifier.padding(top = 24.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                pluralStringResource(Res.plurals.editor_backlinks, links.size, links.size),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
            )
            for (link in links) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onOpen(link.id) }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_notes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        link.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        }
    }
}

/** A link was followed to a note that doesn't exist: offers to create it, then opens it. */
@Composable
private fun MissingNoteDialog(
    title: String,
    actions: EditorActions,
) {
    AlertDialog(
        onDismissRequest = actions.onMissingLinkDismissed,
        title = { Text(stringResource(Res.string.editor_link_missing_title, title)) },
        text = { DialogContent { Text(stringResource(Res.string.editor_link_missing_message)) } },
        confirmButton = {
            TextButton(onClick = actions.onCreateLinkedNote) { Text(stringResource(Res.string.editor_link_create)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onMissingLinkDismissed) {
                Text(stringResource(Res.string.notes_confirm_cancel))
            }
        },
    )
}

/** The formatting [action] on the text; Table edits the table the cursor is in ([editTable]) or starts one. */
internal fun TextFieldState.formatOrEditTable(
    action: FormatAction,
    editTable: ((Int) -> Boolean)?,
    insertTable: (() -> Unit)? = null,
) {
    if (action == FormatAction.Table) {
        if (editTable?.invoke(selection.start) == true) return
        // Out of a table: how big a new one is, when the editor can ask.
        if (insertTable != null) return insertTable()
    }
    format(action)
}

/** Asks how big a new table is, then inserts it at the cursor; provided by the editor. */
val LocalTableInsert = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Copies the table at an offset in the note as CSV, and says so; provided by the editor. */
val LocalTableCopy = staticCompositionLocalOf<((Int) -> Unit)?> { null }
