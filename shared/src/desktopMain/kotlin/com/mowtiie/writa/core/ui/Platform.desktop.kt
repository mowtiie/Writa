package com.mowtiie.writa.core.ui

import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.platform.ClipEntry
import com.mowtiie.writa.core.ui.theme.motionSchemeFor
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.backup_dialog_export
import com.mowtiie.writa.shared.generated.resources.backup_dialog_export_markdown
import com.mowtiie.writa.shared.generated.resources.backup_dialog_import
import com.mowtiie.writa.shared.generated.resources.markdown_dialog_files
import com.mowtiie.writa.shared.generated.resources.markdown_dialog_folder
import org.jetbrains.compose.resources.stringResource
import java.awt.Cursor
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import kotlin.concurrent.thread

@Composable
actual fun FilterObscuredTouches() = Unit

@Composable
actual fun platformMotionScheme(): MotionScheme = motionSchemeFor(windowsAnimations, expressive = false)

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
 * Windows' Open dialog for several files and zips, and its folder dialog. The folder dialog runs on a thread of its
 * own, so the app keeps painting behind it.
 */
@Composable
actual fun rememberMarkdownPickers(onChosen: (List<String>) -> Unit): MarkdownPickers {
    val filesTitle = stringResource(Res.string.markdown_dialog_files)
    val folderTitle = stringResource(Res.string.markdown_dialog_folder)
    val chosen by rememberUpdatedState(onChosen)
    return remember(filesTitle, folderTitle) {
        object : MarkdownPickers {
            private var choosingFolder = false

            override fun chooseFiles() {
                val dialog =
                    FileDialog(activeFrame(), filesTitle, FileDialog.LOAD).apply {
                        isMultipleMode = true
                        file = "*.md;*.markdown;*.zip"
                    }
                dialog.isVisible = true
                val files = dialog.files.map { it.path }
                if (files.isNotEmpty()) chosen(files)
            }

            override fun chooseFolder() {
                if (choosingFolder) return
                choosingFolder = true
                val owner = activeFrame()
                thread(name = "folder-dialog", isDaemon = true) {
                    val folder = runCatching { WindowsFolderDialog.choose(owner, folderTitle) }.getOrNull()
                    EventQueue.invokeLater {
                        choosingFolder = false
                        folder?.let { chosen(listOf(it)) }
                    }
                }
            }
        }
    }
}

private fun activeFrame(): Frame? =
    java.awt.Window
        .getWindows()
        .firstOrNull { it.isActive } as? Frame

/**
 * Windows' own Save and Open dialogs, over the app's window. Export suggests a name and saves with its extension;
 * import lists JSON files. Cancelling does nothing.
 */
@Composable
actual fun rememberBackupFilePickers(
    onExportFileChosen: (String) -> Unit,
    onMarkdownExportFileChosen: (String) -> Unit,
    onImportFileChosen: (String) -> Unit,
): BackupFilePickers {
    val exportTitle = stringResource(Res.string.backup_dialog_export)
    val markdownTitle = stringResource(Res.string.backup_dialog_export_markdown)
    val importTitle = stringResource(Res.string.backup_dialog_import)
    val onExport by rememberUpdatedState(onExportFileChosen)
    val onExportZip by rememberUpdatedState(onMarkdownExportFileChosen)
    val onImport by rememberUpdatedState(onImportFileChosen)
    return remember(exportTitle, markdownTitle, importTitle) {
        object : BackupFilePickers {
            override fun chooseExportFile(suggestedName: String) {
                chooseFile(exportTitle, FileDialog.SAVE, suggestedName)?.let { onExport(withExtension(it, JSON)) }
            }

            override fun chooseMarkdownExportFile(suggestedName: String) {
                chooseFile(
                    markdownTitle,
                    FileDialog.SAVE,
                    suggestedName,
                )?.let { onExportZip(withExtension(it, ".zip")) }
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
    val dialog =
        FileDialog(activeFrame(), title, mode).apply {
            this.file = file
            if (mode == FileDialog.LOAD) setFilenameFilter { _, name -> name.endsWith(JSON, ignoreCase = true) }
        }
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name).path
}

/** [path], ending in [extension]: Windows' Save dialog keeps a name typed without it as it is. */
internal fun withExtension(
    path: String,
    extension: String,
): String = if (path.endsWith(extension, ignoreCase = true)) path else path + extension

private const val JSON = ".json"
