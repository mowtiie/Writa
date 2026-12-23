package com.mowtiie.writa.feature.editor

import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.ui.markdown.NoteLinks
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.attempt
import com.mowtiie.writa.feature.notes.dateTimeText
import com.mowtiie.writa.navigation.EditorRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.security.GeneralSecurityException
import java.time.Clock
import java.util.Locale

/**
 * Creates or edits one note. Only the note's id comes in through the route; the note itself is read from the local
 * database. What the user typed survives rotation and process death, and the screen closes only after the note was
 * written locally, so a failed save keeps everything on screen.
 */
class EditorViewModel(
    private val savedState: SavedStateHandle,
    private val repository: NoteRepository,
    /**
     * Whether Save leaves the note open, showing it as saved (the desktop), rather than closing the editor (the
     * phone). Archiving and trashing close it either way: the note leaves the list it was opened from.
     */
    private val keepOpenOnSave: Boolean = false,
    /** For the title a note without one gets: the date and time it is saved, in the device's time zone. */
    private val clock: Clock = Clock.systemDefaultZone(),
    private val notebookRepository: NotebookRepository? = null,
    /** The view a note with text opens in, as chosen in Settings. */
    private val preferredMode: EditorMode = EditorMode.Preview,
    /** Told the view each time the user picks one. */
    private val onModeChosen: (EditorMode) -> Unit = {},
    /** Where a new note goes when it was not started in a notebook. */
    private val defaultNotebook: String? = null,
) : ViewModel() {
    private var noteId = savedState.get<Long>(EditorRoute.NOTE_ID_KEY) ?: EditorRoute.NEW_NOTE
    private val hasDraft = savedState.get<Boolean>(KEY_EDITED) == true

    /**
     * What a new note starts as: empty (a checklist: one empty item), with the tag of the tag view it was made from. It is also the note's
     * starting point, so leaving it untouched doesn't ask to discard anything.
     */
    private val blank =
        NoteDraft(
            content =
                if (noteId == EditorRoute.NEW_NOTE && savedState.get<Boolean>(EditorRoute.CHECKLIST_KEY) == true) {
                    CHECKLIST_START
                } else {
                    ""
                },
            tags =
                Tags.normalize(
                    listOfNotNull(
                        savedState.get<String>(EditorRoute.TAG_KEY).takeIf {
                            noteId ==
                                EditorRoute.NEW_NOTE
                        },
                    ),
                ),
            notebookId =
                (savedState.get<String>(EditorRoute.NOTEBOOK_KEY) ?: defaultNotebook)
                    .takeIf { noteId == EditorRoute.NEW_NOTE },
        )

    private val _state =
        MutableStateFlow(
            EditorUiState(
                load = if (noteId == EditorRoute.NEW_NOTE) EditorLoad.Ready else EditorLoad.Loading,
                isNew = noteId == EditorRoute.NEW_NOTE,
                draft = if (hasDraft) restoredDraft() else blank,
                original = blank,
                tagInput = savedState[KEY_TAG_INPUT] ?: "",
                pickerTags = savedState.get<ArrayList<String>>(KEY_PICKER_TAGS).orEmpty(),
                archived = savedState[KEY_ARCHIVED] ?: false,
                contentSelection =
                    TextRange(
                        // A new checklist is typed into after its box.
                        savedState[KEY_SELECTION_START] ?: blank.content.length,
                        savedState[KEY_SELECTION_END] ?: blank.content.length,
                    ),
                mode = savedState.get<String>(KEY_MODE)?.let(EditorMode::valueOf) ?: EditorMode.Write,
            ),
        )
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events: Flow<EditorEvent> = _events.receiveAsFlow()

    init {
        if (!_state.value.isNew) viewModelScope.launch { load() }
        viewModelScope.launch {
            repository.observeKnownTags().collect { tags -> _state.update { it.copy(knownTags = tags) } }
        }
        notebookRepository?.let { notebooks ->
            viewModelScope.launch {
                notebooks.observeNotebooks().collect { all -> _state.update { it.copy(notebooks = all) } }
            }
        }
        // What a `[[` link can point at (notes in Notes and the Archive, but not this one), and which of them link
        // here, by the title as saved: the links follow it once it is.
        viewModelScope.launch {
            val savedTitle = _state.map { if (it.isNew) "" else it.original.title.trim() }.distinctUntilChanged()
            combine(
                repository.observeActive(),
                repository.observeArchived(),
                savedTitle,
            ) { active, archived, title -> Triple(active + archived, title, noteId) }
                .collect { (notes, title, self) ->
                    val others =
                        notes
                            .filter { it.id != self && it.title.isNotBlank() }
                            .sortedByDescending { it.updatedAt.orEmpty() }
                    val backlinks =
                        if (title.isEmpty()) {
                            emptyList()
                        } else {
                            others
                                .filter { NoteLinks.linksTo(it.content.orEmpty(), title) }
                                .map { Backlink(it.id, it.title.trim()) }
                        }
                    _state.update {
                        it.copy(
                            noteTitles =
                                others.map { note ->
                                    note.title.trim()
                                },
                            backlinks = backlinks,
                        )
                    }
                }
        }
    }

    private suspend fun load() {
        noteId = repository.resolveId(noteId)
        val note = repository.get(noteId)
        if (note == null) {
            _state.update { it.copy(load = EditorLoad.Unavailable) }
            return
        }
        val stored = note.toDraft()
        // Once: restored after the app was closed, the note is where the user left it.
        val heading = savedState.remove<String>(EditorRoute.HEADING_KEY)
        _state.update {
            val draft = if (hasDraft) it.draft else stored
            it.copy(
                load = EditorLoad.Ready,
                original = stored,
                updatedAt = note.editedAt(),
                draft = draft,
                archived = if (hasDraft) it.archived else note.archived,
                // A note opens to be read; one with nothing in it yet, to be written. The view chosen before the app
                // was closed comes back as it was.
                mode =
                    when {
                        // A heading is shown in the preview.
                        heading != null -> EditorMode.Preview

                        savedState.contains(KEY_MODE) -> it.mode

                        draft.content.isBlank() -> EditorMode.Write

                        else -> preferredMode
                    },
                jumpTo = heading,
            )
        }
    }

    fun onTitleChange(title: String) = edit { it.copy(draft = it.draft.copy(title = title), titleMissing = false) }

    fun onContentChange(content: String) = edit { it.copy(draft = it.draft.copy(content = content)) }

    /** The cursor moving is not an edit, so it is kept without marking the note as changed. */
    fun onContentSelectionChange(selection: TextRange) {
        _state.update { it.copy(contentSelection = selection) }
        savedState[KEY_SELECTION_START] = selection.start
        savedState[KEY_SELECTION_END] = selection.end
    }

    fun onModeChange(mode: EditorMode) {
        _state.update { it.copy(mode = mode) }
        savedState[KEY_MODE] = mode.name
        onModeChosen(mode)
    }

    fun onPinToggle() = edit { it.copy(draft = it.draft.copy(pinned = !it.draft.pinned)) }

    fun onTagInputChange(text: String) {
        edit { it.copy(tagInput = text) }
        if (',' in text) onTagCommit()
    }

    /** The tag picker opens: the note's tags that no saved note has yet must stay listed even when unticked. */
    fun onTagPickerOpened() =
        edit { state ->
            state.copy(pickerTags = state.draft.tags.filterNot { Tags.contains(state.knownTags, it) })
        }

    /** Adds what was typed in the tag picker's search as new tags. */
    fun onTagCommit() =
        edit {
            val tags = TagEntry.commit(it.draft.tags, it.tagInput)
            val made =
                tags.filterNot { tag ->
                    Tags.contains(it.draft.tags, tag) || Tags.contains(it.knownTags + it.pickerTags, tag)
                }
            it.copy(draft = it.draft.copy(tags = tags), tagInput = "", pickerTags = it.pickerTags + made)
        }

    /** Adds a tag from the picker, or takes it off when the note has it already. The search is left as it is. */
    fun onTagToggle(tag: String) {
        if (Tags.contains(_state.value.draft.tags, tag)) {
            onTagRemove(tag)
            return
        }
        edit { it.copy(draft = it.draft.copy(tags = TagEntry.commit(it.draft.tags, tag))) }
    }

    private fun onTagRemove(tag: String) =
        edit {
            val key = Tags.key(tag)
            it.copy(
                draft =
                    it.draft.copy(
                        tags =
                            it.draft.tags.filterNot { t ->
                                Tags.key(t) == key
                            },
                    ),
            )
        }

    /** Files the note in [notebookId], or in none when null. */
    fun onNotebookPicked(notebookId: String?) = edit { it.copy(draft = it.draft.copy(notebookId = notebookId)) }

    /** Makes a notebook at the top level, for the picker's "New notebook…". */
    suspend fun createNotebook(name: String): NewNotebook =
        try {
            notebookRepository?.create(name, null) ?: NewNotebook.Invalid
        } catch (_: IOException) {
            NewNotebook.Invalid
        } catch (_: GeneralSecurityException) {
            NewNotebook.Invalid
        }

    /** The picker is closed: what was typed in its search is a search, not a tag, so it is dropped. */
    fun onTagPickerClosed() = edit { it.copy(tagInput = "", pickerTags = emptyList()) }

    fun onSave() = save(archived = _state.value.archived)

    fun onArchiveToggle() = save(archived = !_state.value.archived)

    fun onTrash() {
        val current = _state.value
        if (current.isSaving) return
        if (current.isNew) {
            _events.trySend(EditorEvent.Close)
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val trashed = attempt { repository.moveToTrash(repository.resolveId(noteId)) != null }
            finish(trashed, EditorMessage.TrashFailed)
        }
    }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    /**
     * A link in the formatted note to [target], a title or `Title#Heading`: opens the note it means, or asks to create
     * one when none is.
     */
    fun onNoteLink(target: String) {
        viewModelScope.launch {
            // A title may have a # of its own, so the whole of it is tried first.
            val whole = repository.findByTitle(target)
            val hash = target.indexOf('#')
            if (whole != null || hash <= 0) {
                when {
                    whole == null -> _state.update { it.copy(missingLink = target.trim()) }
                    whole.id != noteId -> _events.send(EditorEvent.OpenNote(whole.id))
                }
                return@launch
            }
            val title = target.substring(0, hash).trim()
            val heading = target.substring(hash + 1).trim().ifEmpty { null }
            val note = repository.findByTitle(title)
            when {
                note == null -> _state.update { it.copy(missingLink = title) }
                note.id != noteId -> _events.send(EditorEvent.OpenNote(note.id, heading))
                else -> _state.update { it.copy(jumpTo = heading) }
            }
        }
    }

    fun onJumped() = _state.update { it.copy(jumpTo = null) }

    /** Creates the note the followed link names, empty but for its title, and opens it. */
    fun onCreateLinkedNote() {
        val title = _state.value.missingLink ?: return
        _state.update { it.copy(missingLink = null) }
        viewModelScope.launch {
            val note = repository.create(title, null, emptyList(), pinned = false)
            _events.send(EditorEvent.OpenNote(note.id))
        }
    }

    fun onMissingLinkDismissed() = _state.update { it.copy(missingLink = null) }

    private fun save(archived: Boolean) {
        val current = _state.value
        if (current.isSaving) return
        var draft = current.draft
        if (draft.title.isBlank()) {
            // A note with text but no title is named for when it was saved; one with neither has nothing to save.
            // Nor does a new checklist whose empty item is all there is.
            if (draft.content.isBlank() || (current.isNew && draft.content == blank.content)) {
                _state.update { it.copy(titleMissing = true) }
                return
            }
            draft = draft.copy(title = untitledTitle(clock))
        }
        _state.update { it.copy(isSaving = true, titleMissing = false, draft = draft) }
        val stayOpen = keepOpenOnSave && archived == current.archived
        viewModelScope.launch {
            val saved = attempt { if (current.isNew) create(draft) else update(draft, archived) }
            if (saved && stayOpen) {
                // What was saved is the note now; anything typed while it was saving is still unsaved.
                _state.update {
                    it.copy(isSaving = false, isNew = false, original = draft, updatedAt = lastSaved?.editedAt())
                }
            } else {
                finish(saved, EditorMessage.SaveFailed)
            }
        }
    }

    private suspend fun create(draft: NoteDraft): Boolean {
        val created =
            repository.create(
                draft.title.trim(),
                draft.content.trim().ifEmpty { null },
                draft.tags,
                draft.pinned,
                draft.notebookId,
            )
        // Later saves of a note kept open update the note just made.
        noteId = created.id
        lastSaved = created
        return true
    }

    private suspend fun update(
        draft: NoteDraft,
        archived: Boolean,
    ): Boolean {
        val stored = repository.get(repository.resolveId(noteId)) ?: return false
        val oldTitle = stored.title
        val edited =
            stored.copy(
                title = draft.title.trim(),
                content = draft.content.trim().ifEmpty { null },
                tags = draft.tags,
                pinned = draft.pinned,
                notebookId = draft.notebookId,
                archived = archived,
            )
        lastSaved = repository.save(edited)
        val saved = lastSaved ?: return false
        // Renamed: the links to the old title follow it.
        val updated = repository.renameLinks(saved.id, oldTitle, saved.title)
        if (updated > 0) _state.update { it.copy(message = EditorMessage.LinksUpdated(updated)) }
        return true
    }

    private fun finish(
        succeeded: Boolean,
        failure: EditorMessage,
    ) {
        if (succeeded) {
            _state.update { it.copy(isSaving = false) }
            _events.trySend(EditorEvent.Close)
        } else {
            _state.update { it.copy(isSaving = false, message = failure) }
        }
    }

    private fun edit(change: (EditorUiState) -> EditorUiState) {
        _state.update(change)
        keepDraft(_state.value)
    }

    private fun keepDraft(state: EditorUiState) {
        savedState[KEY_EDITED] = true
        savedState[KEY_TITLE] = state.draft.title
        savedState[KEY_CONTENT] = state.draft.content
        savedState[KEY_TAGS] = ArrayList(state.draft.tags)
        savedState[KEY_PINNED] = state.draft.pinned
        savedState[KEY_NOTEBOOK] = state.draft.notebookId
        savedState[KEY_TAG_INPUT] = state.tagInput
        savedState[KEY_PICKER_TAGS] = ArrayList(state.pickerTags)
        savedState[KEY_ARCHIVED] = state.archived
    }

    private fun restoredDraft() =
        NoteDraft(
            title = savedState[KEY_TITLE] ?: "",
            content = savedState[KEY_CONTENT] ?: "",
            tags = savedState.get<ArrayList<String>>(KEY_TAGS).orEmpty(),
            pinned = savedState[KEY_PINNED] ?: false,
            notebookId = savedState[KEY_NOTEBOOK],
        )

    /** The note as the last save stored it, for when it was edited. */
    private var lastSaved: Note? = null

    /** When the note was last edited; a note not uploaded yet has only its creation time. */
    private fun Note.editedAt(): String? = updatedAt ?: createdAt

    private fun Note.toDraft() = NoteDraft(title, content.orEmpty(), tags, pinned, notebookId)

    private companion object {
        const val CHECKLIST_START = "- [ ] "
        const val KEY_EDITED = "edited"
        const val KEY_TITLE = "title"
        const val KEY_CONTENT = "content"
        const val KEY_TAGS = "tags"
        const val KEY_PINNED = "pinned"
        const val KEY_NOTEBOOK = "notebook_id"
        const val KEY_TAG_INPUT = "tag_input"
        const val KEY_PICKER_TAGS = "picker_tags"
        const val KEY_ARCHIVED = "archived"
        const val KEY_SELECTION_START = "selection_start"
        const val KEY_SELECTION_END = "selection_end"
        const val KEY_MODE = "mode"
    }
}

/** The title a note saved without one gets: the date and time ([dateTimeText]). */
internal fun untitledTitle(
    clock: Clock,
    locale: Locale = Locale.getDefault(),
): String = dateTimeText(clock, locale)
