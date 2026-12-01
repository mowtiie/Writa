package com.mowtiie.writa.feature.editor

import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_format_bar
import com.mowtiie.writa.shared.generated.resources.editor_style_heading
import com.mowtiie.writa.shared.generated.resources.editor_style_normal
import com.mowtiie.writa.shared.generated.resources.editor_text_style
import org.jetbrains.compose.resources.getString

/** A titled group of shortcuts, each with the name it has on the toolbar, for a platform's list of them. */
data class ShortcutGroup(
    val title: String,
    val shortcuts: List<Pair<String, Shortcut>>,
)

/**
 * The note's formatting keys as the phone answers them ([formatKeys]): "Formatting" (named as the toolbar's
 * buttons) and "Text style". For Android's keyboard shortcuts screen (Meta+/).
 */
suspend fun formattingShortcutGroups(): List<ShortcutGroup> {
    val formatting =
        FormatKeys.map { (shortcut, action) ->
            getString(FormatButton.entries.first { it.action == action }.label) to shortcut
        }
    val styles =
        Shortcut.TextStyles.mapIndexed { level, shortcut ->
            val name =
                if (level ==
                    0
                ) {
                    getString(Res.string.editor_style_normal)
                } else {
                    getString(Res.string.editor_style_heading, level)
                }
            name to shortcut
        }
    return listOf(
        ShortcutGroup(getString(Res.string.editor_format_bar), formatting),
        ShortcutGroup(getString(Res.string.editor_text_style), styles),
    )
}
