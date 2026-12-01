package com.mowtiie.writa.core.ui

import android.view.KeyEvent

/** A shortcut's keys as Android names them: a key code and the modifiers' meta state. */
data class AndroidKeys(
    val keyCode: Int,
    val modifiers: Int,
)

/** [Shortcut.keys] ("Ctrl+Shift+7") read into Android's terms, for its keyboard shortcuts screen. */
object AndroidShortcutKeys {
    /** The keys of [shortcut]; null for a key this list doesn't know (none of the formatting ones). */
    fun of(shortcut: Shortcut): AndroidKeys? {
        val parts = shortcut.keys.split('+')
        var modifiers = 0
        for (modifier in parts.dropLast(1)) {
            modifiers =
                modifiers or
                when (modifier) {
                    "Ctrl" -> KeyEvent.META_CTRL_ON
                    "Shift" -> KeyEvent.META_SHIFT_ON
                    "Alt" -> KeyEvent.META_ALT_ON
                    else -> return null
                }
        }
        val key = parts.last()
        val code =
            when {
                key.length == 1 && key[0] in 'A'..'Z' -> KeyEvent.KEYCODE_A + (key[0] - 'A')
                key.length == 1 && key[0] in '0'..'9' -> KeyEvent.KEYCODE_0 + (key[0] - '0')
                key == "[" -> KeyEvent.KEYCODE_LEFT_BRACKET
                key == "]" -> KeyEvent.KEYCODE_RIGHT_BRACKET
                key == "," -> KeyEvent.KEYCODE_COMMA
                key == "/" -> KeyEvent.KEYCODE_SLASH
                else -> return null
            }
        return AndroidKeys(code, modifiers)
    }
}
