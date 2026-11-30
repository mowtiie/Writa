package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import com.mowtiie.writa.feature.notes.Note
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

@Composable
actual fun FilterObscuredTouches() = Unit

actual val dynamicColorAvailable: Boolean = false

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

/** Phase 3 brings the native Windows file dialog; until then the desktop app offers no backup files. */
@Composable
actual fun rememberBackupFilePickers(
    onExportFileChosen: (String) -> Unit,
    onImportFileChosen: (String) -> Unit,
): BackupFilePickers =
    remember {
        object : BackupFilePickers {
            override fun chooseExportFile(suggestedName: String) = Unit

            override fun chooseImportFile() = Unit
        }
    }
