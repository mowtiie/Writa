package com.mowtiie.writa.feature.notes.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_selected
import com.mowtiie.writa.shared.generated.resources.notes_selection_close
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The top bar while notes are selected: ✕ ends the selection ([onClose]) and the title counts the notes. [actions]
 * with an icon are buttons in the bar; the rest are in its ⋮ menu, which is left out when it would be empty.
 * Choosing one calls [onAction].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectionTopBar(
    count: Int,
    actions: List<NoteAction>,
    onAction: (NoteAction) -> Unit,
    onClose: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val (buttons, menu) = actions.partition { it.icon != null }
    val barColor = MaterialTheme.colorScheme.surfaceContainer
    TopAppBar(
        navigationIcon = {
            val close = stringResource(Res.string.notes_selection_close)
            TooltipIconButton(label = close, onClick = onClose) {
                Icon(painterResource(Res.drawable.ic_close), contentDescription = close)
            }
        },
        title = {
            TopBarTitle(
                pluralStringResource(Res.plurals.notes_selected, count, count),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        actions = {
            for (action in buttons) {
                TooltipIconButton(label = action.label, onClick = { onAction(action) }) {
                    Icon(painterResource(checkNotNull(action.icon)), contentDescription = action.label)
                }
            }
            // The menu shares a box with its button so it opens under ⋮.
            if (menu.isNotEmpty()) {
                Box {
                    val more = stringResource(Res.string.notes_menu_more)
                    TooltipIconButton(label = more, onClick = { menuOpen = true }) {
                        Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = more)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        for (action in menu) {
                            DropdownMenuItem(
                                text = { Text(action.label) },
                                onClick = {
                                    menuOpen = false
                                    onAction(action)
                                },
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor, scrolledContainerColor = barColor),
        scrollBehavior = scrollBehavior,
    )
}

/** A note as text to share or copy: its title, then its text as written (Markdown included). */
internal fun noteText(note: Note): String =
    listOfNotNull(note.title.takeIf { it.isNotBlank() }, note.content?.takeIf { it.isNotBlank() })
        .joinToString("\n\n")

internal fun shareNote(
    context: Context,
    note: Note,
) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            putExtra(Intent.EXTRA_TEXT, noteText(note))
        }
    context.startActivity(Intent.createChooser(send, null))
}

/**
 * Puts the note's text on the clipboard. True when the app should say so itself: Android 13 and later show their
 * own confirmation.
 */
internal fun copyNote(
    context: Context,
    note: Note,
): Boolean {
    context
        .getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText(note.title, noteText(note)))
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
}
