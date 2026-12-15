package com.mowtiie.writa.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.feature.settings.importer.FolderTags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.markdown_import_count
import com.mowtiie.writa.shared.generated.resources.markdown_import_duplicates
import com.mowtiie.writa.shared.generated.resources.markdown_import_files
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder_full
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder_last
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder_none
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder_notebooks
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder_tags
import com.mowtiie.writa.shared.generated.resources.markdown_import_inline_tags
import com.mowtiie.writa.shared.generated.resources.markdown_import_more_tags
import com.mowtiie.writa.shared.generated.resources.markdown_import_notebooks
import com.mowtiie.writa.shared.generated.resources.markdown_import_shortened
import com.mowtiie.writa.shared.generated.resources.markdown_import_skipped_empty
import com.mowtiie.writa.shared.generated.resources.markdown_import_skipped_large
import com.mowtiie.writa.shared.generated.resources.markdown_import_skipped_other
import com.mowtiie.writa.shared.generated.resources.markdown_import_skipped_unreadable
import com.mowtiie.writa.shared.generated.resources.markdown_import_source_title
import com.mowtiie.writa.shared.generated.resources.markdown_import_tags
import com.mowtiie.writa.shared.generated.resources.markdown_import_title
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.settings_import
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Asks what to import: the system's pickers can't offer files and folders in one. */
@Composable
internal fun MarkdownSourceDialog(
    onFiles: () -> Unit,
    onFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.markdown_import_source_title)) },
        text = {
            DialogContent {
                TextButton(onClick = onFiles) { Text(stringResource(Res.string.markdown_import_files)) }
                TextButton(onClick = onFolder) { Text(stringResource(Res.string.markdown_import_folder)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/** What the import will do, with the choices that change it, before anything is added. */
@Composable
internal fun MarkdownImportDialog(
    state: MarkdownImportState,
    actions: SettingsActions,
) {
    AlertDialog(
        onDismissRequest = actions.onMarkdownDismiss,
        title = { Text(stringResource(Res.string.markdown_import_title)) },
        text = { DialogContent { ImportSummary(state, actions) } },
        confirmButton = {
            TextButton(onClick = actions.onMarkdownConfirm, enabled = state.chosen.isNotEmpty()) {
                Text(stringResource(Res.string.settings_import))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onMarkdownDismiss) {
                Text(stringResource(Res.string.notes_confirm_cancel))
            }
        },
    )
}

@Composable
private fun ImportSummary(
    state: MarkdownImportState,
    actions: SettingsActions,
) {
    val result = state.preview.result
    Text(counted(Res.plurals.markdown_import_count, state.chosen.size))
    val tags = state.chosen.flatMap { it.tags }.distinctBy { it.lowercase() }
    if (tags.isNotEmpty()) {
        val shown = tags.take(TAGS_SHOWN).joinToString(", ")
        val hidden = tags.size - TAGS_SHOWN
        val listed =
            if (hidden > 0) {
                pluralStringResource(Res.plurals.markdown_import_more_tags, hidden, shown, hidden)
            } else {
                shown
            }
        Detail(stringResource(Res.string.markdown_import_tags, listed))
    }
    // Which notebooks the notes go in: those their folders name, found by name or made.
    val notebooksUsed =
        state.chosen
            .flatMap { note -> note.notebookPath.indices.map { note.notebookPath.take(it + 1).map(String::lowercase) } }
            .distinct()
            .size
    if (notebooksUsed > 0) Detail(counted(Res.plurals.markdown_import_notebooks, notebooksUsed))
    if (state.hasFolders) {
        Spacer(Modifier.height(Gap))
        Text(stringResource(Res.string.markdown_import_folder_tags), style = MaterialTheme.typography.titleSmall)
        Column(Modifier.selectableGroup()) {
            FolderTags.entries.forEach { choice ->
                ChoiceRow(
                    label = stringResource(folderLabel(choice)),
                    selected = state.options.folderTags == choice,
                    onClick = { actions.onMarkdownOptionsChange(state.options.copy(folderTags = choice)) },
                )
            }
        }
    }
    Spacer(Modifier.height(Gap))
    SwitchRow(stringResource(Res.string.markdown_import_inline_tags), state.options.inlineTags) {
        actions.onMarkdownOptionsChange(state.options.copy(inlineTags = it))
    }
    val duplicates = state.preview.duplicates.size
    if (duplicates > 0) {
        SwitchRow(
            counted(Res.plurals.markdown_import_duplicates, duplicates),
            state.addDuplicates,
            actions.onAddDuplicatesChange,
        )
    }
    if (result.unreadable.isNotEmpty()) {
        Detail(named(Res.plurals.markdown_import_skipped_unreadable, result.unreadable))
    }
    if (state.tooLarge.isNotEmpty()) Detail(named(Res.plurals.markdown_import_skipped_large, state.tooLarge))
    if (result.empty.isNotEmpty()) Detail(counted(Res.plurals.markdown_import_skipped_empty, result.empty.size))
    if (result.otherFiles > 0) Detail(counted(Res.plurals.markdown_import_skipped_other, result.otherFiles))
    if (result.shortenedTags.isNotEmpty()) {
        Detail(counted(Res.plurals.markdown_import_shortened, result.shortenedTags.size))
    }
}

@Composable
private fun counted(
    text: PluralStringResource,
    count: Int,
): String = pluralStringResource(text, count, count)

/** How many files, and the first few by name. */
@Composable
private fun named(
    text: PluralStringResource,
    paths: List<String>,
): String {
    val names = paths.take(FILES_NAMED).joinToString(", ") { it.substringAfterLast('/') }
    return pluralStringResource(text, paths.size, paths.size, if (paths.size > FILES_NAMED) "$names, …" else names)
}

@Composable
private fun Detail(text: String) {
    Spacer(Modifier.height(Gap))
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun folderLabel(choice: FolderTags): StringResource =
    when (choice) {
        FolderTags.Notebooks -> Res.string.markdown_import_folder_notebooks
        FolderTags.FullPath -> Res.string.markdown_import_folder_full
        FolderTags.LastFolder -> Res.string.markdown_import_folder_last
        FolderTags.None -> Res.string.markdown_import_folder_none
    }

private const val TAGS_SHOWN = 8
private const val FILES_NAMED = 3
private val Gap = 12.dp
