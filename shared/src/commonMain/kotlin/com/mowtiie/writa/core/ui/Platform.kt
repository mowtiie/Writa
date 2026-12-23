package com.mowtiie.writa.core.ui

import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.platform.ClipEntry
import com.mowtiie.writa.feature.notes.Note

/**
 * Ignores touches that arrive while another window covers this one, so an overlay cannot trick the user into
 * tapping the screen's buttons. Meant for the screens that take server or account details. Android only.
 */
@Composable
expect fun FilterObscuredTouches()

/**
 * How the app moves here: springy on the phone, calmer with a mouse, and not at all where the system's animations are
 * off (the phone's own setting reaches Compose by itself).
 */
@Composable
expect fun platformMotionScheme(): MotionScheme

/** Whether the platform can take the theme's colours from the wallpaper (Android 12 and later). */
expect val dynamicColorAvailable: Boolean

/** Whether the system has a battery saver the theme can follow (the phone; Windows apps are not told of one). */
expect val batterySaverAvailable: Boolean

/** A clipboard entry holding [text] as plain text, for Compose's `Clipboard`. */
expect fun plainTextClipEntry(
    label: String,
    text: String,
): ClipEntry

/** Sharing and copying a note's text, as the platform offers them. */
interface NoteTextActions {
    /** False where there is no share sheet (desktop): Share is then not offered. */
    val canShare: Boolean

    fun share(note: Note)

    /** Puts the note's text on the clipboard. True when the app should confirm it itself (the platform doesn't). */
    fun copy(note: Note): Boolean
}

@Composable
expect fun rememberNoteTextActions(): NoteTextActions

/** A note as text to share or copy: its title, then its text as written (Markdown included). */
fun noteText(note: Note): String =
    listOfNotNull(note.title.takeIf { it.isNotBlank() }, note.content?.takeIf { it.isNotBlank() })
        .joinToString("\n\n")

/** The pointer over something dragged left and right, such as the divider between the list and a note. */
expect val ResizeHorizontalPointerIcon: PointerIcon

/** The file pickers for exporting and importing a backup. Each calls back with the chosen file's address. */
interface BackupFilePickers {
    fun chooseExportFile(suggestedName: String)

    /** For the zip of Markdown files. */
    fun chooseMarkdownExportFile(suggestedName: String)

    fun chooseImportFile()
}

@Composable
expect fun rememberBackupFilePickers(
    onExportFileChosen: (String) -> Unit,
    onMarkdownExportFileChosen: (String) -> Unit,
    onImportFileChosen: (String) -> Unit,
): BackupFilePickers

const val BACKUP_MIME_TYPE = "application/json"

/** The pickers for importing Markdown. Each calls back with what was chosen: files (zips among them) or a folder. */
interface MarkdownPickers {
    fun chooseFiles()

    fun chooseFolder()
}

@Composable
expect fun rememberMarkdownPickers(onChosen: (List<String>) -> Unit): MarkdownPickers
