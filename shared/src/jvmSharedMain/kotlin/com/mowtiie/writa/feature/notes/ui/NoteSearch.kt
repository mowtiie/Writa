package com.mowtiie.writa.feature.notes.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteListQuery
import com.mowtiie.writa.feature.notes.SearchTextCache
import com.mowtiie.writa.feature.notes.SearchableNotes
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_empty_search
import com.mowtiie.writa.shared.generated.resources.notes_empty_tags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A list's search and sort, as Archive and Trash show them: what is typed, whether the search is open, the order. */
data class NoteSearchState(
    val search: String = "",
    val isSearchOpen: Boolean = false,
    val sort: Sort = Sort.NEWEST,
)

/** What the user can do with a list's search and sort. */
class NoteSearchActions(
    val onOpen: () -> Unit = {},
    val onChange: (String) -> Unit = {},
    val onClose: () -> Unit = {},
    val onSortSelected: (Sort) -> Unit = {},
)

/** A list's notes as searched and sorted, with how many it has in all (to tell "none match" from "none"). */
class SearchedNotes(
    val notes: List<Note>,
    val total: Int,
    val search: NoteSearchState,
    val tagFilter: TagFilterState,
)

/**
 * Search and sort for Archive and Trash, as Notes has them. What is typed, and whether the search is open, survive the
 * app being restored ([savedState]); the order is Notes' own setting, so the lists are sorted alike. Closing the
 * search forgets what was typed.
 */
class NoteSearch(
    private val savedState: SavedStateHandle,
    private val settingsStore: SettingsStore,
    private val scope: CoroutineScope,
) {
    private val search = MutableStateFlow(savedState[KEY_SEARCH] ?: "")
    private val open = MutableStateFlow(savedState[KEY_SEARCH_OPEN] ?: false)
    private val sort: Flow<Sort> = settingsStore.settings.map { it.sort }.distinctUntilChanged()

    private val state: Flow<NoteSearchState> = combine(search, open, sort, ::NoteSearchState)
    private val filter = TagFilter(savedState)
    val tagActions = filter.actions

    private val searchTexts = SearchTextCache()

    /** [notes], searched, filtered by tag and sorted. */
    fun apply(notes: Flow<List<Note>>): Flow<SearchedNotes> =
        combine(
            notes.map {
                it to SearchableNotes(it, searchTexts)
            },
            state,
            filter.choice,
        ) { (all, searchable), state, choice ->
            val query =
                NoteListQuery(state.search, sort = state.sort, tags = choice.selected, matchAll = choice.matchAll)
            SearchedNotes(searchable.apply(query), all.size, state, filter.state(all, choice))
        }

    val actions =
        NoteSearchActions(
            onOpen = {
                savedState[KEY_SEARCH_OPEN] = true
                open.value = true
            },
            onChange = { text ->
                savedState[KEY_SEARCH] = text
                search.value = text
            },
            onClose = {
                savedState[KEY_SEARCH_OPEN] = false
                savedState[KEY_SEARCH] = ""
                open.value = false
                search.value = ""
            },
            onSortSelected = { sort -> scope.launch { settingsStore.setSort(sort) } },
        )

    private companion object {
        const val KEY_SEARCH = "search"
        const val KEY_SEARCH_OPEN = "searchOpen"
    }
}

/** What an empty list says: [none] when it has no notes, or that none match the [search] or the tag filter. */
@Composable
internal fun emptyText(
    search: String,
    total: Int,
    none: StringResource,
    filtering: Boolean = false,
): String =
    when {
        total > 0 && search.isNotBlank() -> stringResource(Res.string.notes_empty_search, search.trim())
        total > 0 && filtering -> stringResource(Res.string.notes_empty_tags)
        else -> stringResource(none)
    }
