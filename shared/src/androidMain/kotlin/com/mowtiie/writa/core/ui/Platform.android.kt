package com.mowtiie.writa.core.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.mowtiie.writa.core.ui.theme.motionSchemeFor
import com.mowtiie.writa.feature.notes.Note

@Composable
actual fun FilterObscuredTouches() {
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.filterTouchesWhenObscured
        view.filterTouchesWhenObscured = true
        onDispose { view.filterTouchesWhenObscured = previous }
    }
}

/** The phone has no pointer to change; a mouse on it keeps the usual one. */
actual val ResizeHorizontalPointerIcon: PointerIcon = PointerIcon.Default

@Composable
actual fun platformMotionScheme(): MotionScheme = motionSchemeFor(animations = true, expressive = true)

actual val dynamicColorAvailable: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

actual val batterySaverAvailable: Boolean = true

actual fun plainTextClipEntry(
    label: String,
    text: String,
): ClipEntry = ClipEntry(ClipData.newPlainText(label, text))

@Composable
actual fun rememberNoteTextActions(): NoteTextActions {
    val context = LocalContext.current
    return remember(context) { AndroidNoteTextActions(context) }
}

private class AndroidNoteTextActions(
    private val context: Context,
) : NoteTextActions {
    override val canShare = true

    override fun share(note: Note) {
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, note.title)
                putExtra(Intent.EXTRA_TEXT, noteText(note))
            }
        context.startActivity(Intent.createChooser(send, null))
    }

    /** Android 13 and later show their own confirmation. */
    override fun copy(note: Note): Boolean {
        context
            .getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(note.title, noteText(note)))
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
    }
}

@Composable
actual fun rememberMarkdownPickers(onChosen: (List<String>) -> Unit): MarkdownPickers {
    val files =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) onChosen(uris.map { it.toString() })
        }
    val folder =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let { onChosen(listOf(it.toString())) }
        }
    return remember(files, folder) {
        object : MarkdownPickers {
            // Any type: providers disagree about what a .md file is, and many call it unknown.
            override fun chooseFiles() = files.launch(arrayOf("*/*"))

            override fun chooseFolder() = folder.launch(null)
        }
    }
}

@Composable
actual fun rememberBackupFilePickers(
    onExportFileChosen: (String) -> Unit,
    onMarkdownExportFileChosen: (String) -> Unit,
    onImportFileChosen: (String) -> Unit,
): BackupFilePickers {
    val exportFile =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
            uri?.let { onExportFileChosen(it.toString()) }
        }
    val exportZip =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            uri?.let { onMarkdownExportFileChosen(it.toString()) }
        }
    val importFile =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { onImportFileChosen(it.toString()) }
        }
    return remember(exportFile, exportZip, importFile) {
        object : BackupFilePickers {
            override fun chooseExportFile(suggestedName: String) = exportFile.launch(suggestedName)

            override fun chooseMarkdownExportFile(suggestedName: String) = exportZip.launch(suggestedName)

            override fun chooseImportFile() = importFile.launch(arrayOf(BACKUP_MIME_TYPE))
        }
    }
}
