package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.platform.ClipEntry
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.backup_dialog_export
import com.mowtiie.writa.shared.generated.resources.backup_dialog_import
import org.jetbrains.compose.resources.stringResource
import java.awt.Cursor
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

@Composable
actual fun FilterObscuredTouches() = Unit

actual val dynamicColorAvailable: Boolean = false

actual val ResizeHorizontalPointerIcon: PointerIcon = PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))

actual val batterySaverAvailable: Boolean = false

@OptIn(ExperimentalComposeUiApi::class)
actual fun plainTextClipEntry(
    label: String,
    text: String,
): ClipEntry = ClipEntry(StringSelection(text))

@Composable
actual fun rememberNoteTextActions(): NoteTextActions = remember { DesktopNoteTextActions }

private object DesktopNoteTextActions : NoteTextActions {
    override val canShare = false

    override fun share(note: Note) = Unit

    override fun copy(note: Note): Boolean {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(noteText(note)), null)
        return true
    }
}

/**
 * Windows' own Save and Open dialogs, over the app's window. Export suggests the backup's name and saves it as .json;
 * import lists JSON files. Cancelling does nothing.
 */
@Composable
actual fun rememberBackupFilePickers(
    onExportFileChosen: (String) -> Unit,
    onImportFileChosen: (String) -> Unit,
): BackupFilePickers {
    val exportTitle = stringResource(Res.string.backup_dialog_export)
    val importTitle = stringResource(Res.string.backup_dialog_import)
    val onExport by rememberUpdatedState(onExportFileChosen)
    val onImport by rememberUpdatedState(onImportFileChosen)
    return remember(exportTitle, importTitle) {
        object : BackupFilePickers {
            override fun chooseExportFile(suggestedName: String) {
                chooseFile(exportTitle, FileDialog.SAVE, suggestedName)?.let { onExport(withJsonExtension(it)) }
            }

            override fun chooseImportFile() {
                chooseFile(importTitle, FileDialog.LOAD, "*$JSON")?.let { onImport(it) }
            }
        }
    }
}

/**
 * The native file dialog, over the active window (so it stays in front of it); the chosen file's path, or null when
 * cancelled. [file] is the name it suggests, or on Windows a pattern such as `*.json` that it lists.
 */
private fun chooseFile(
    title: String,
    mode: Int,
    file: String,
): String? {
    val owner =
        java.awt.Window
            .getWindows()
            .firstOrNull { it.isActive } as? Frame
    val dialog =
        FileDialog(owner, title, mode).apply {
            this.file = file
            if (mode == FileDialog.LOAD) setFilenameFilter { _, name -> name.endsWith(JSON, ignoreCase = true) }
        }
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name).path
}

/** [path], ending in .json: Windows' Save dialog keeps a name typed without it as it is. */
internal fun withJsonExtension(path: String): String = if (path.endsWith(JSON, ignoreCase = true)) path else path + JSON

private const val JSON = ".json"
