package com.mowtiie.writa.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** How many lines of a note's text its card shows. */
enum class PreviewLines(
    val lines: Int,
) {
    None(0),
    One(1),
    Two(2),
    Three(3),
}

/** How much air a note's card has. */
enum class CardDensity { Comfortable, Compact }

/** The place the app opens on. */
enum class StartScreen { Notes, Notebooks, Tags }

/** Which view a note with text opens in. */
enum class EditorOpenMode { Preview, Write, LastUsed }

/** The size of a note's own text. */
enum class TextSize(
    val scale: Float,
) {
    Small(0.9f),
    Medium(1f),
    Large(1.15f),
}

/** The type a note's own text is set in. */
enum class NoteFont { Sans, Serif, Mono }

/** The space between the lines of a note's text. */
enum class LineSpacing(
    val scale: Float,
) {
    Compact(0.88f),
    Normal(1f),
    Relaxed(1.25f),
}

/** The widest the editor's column grows, in dp, in a window with room. */
enum class WritingColumn(
    val dp: Int,
) {
    Narrow(600),
    Medium(720),
    Wide(880),
}

/** The type of titles and headings. */
enum class HeadingsFont { Serif, Sans }

/** The colour the app's colours are made around, while the system's dynamic colour is off. */
enum class Accent { Blue, Green, Purple, Red, Amber }

/** How round corners are, as a part of how round they come. */
enum class Corners(
    val scale: Float,
) {
    Rounded(1f),
    Slight(0.5f),
    Square(0f),
}

/** How a note's card sets itself apart from the page. */
enum class CardStyle { Filled, Outlined, Flat }

/** A size for the whole interface's text, on top of the system's. */
enum class InterfaceSize(
    val scale: Float,
) {
    Small(0.9f),
    Default(1f),
    Large(1.15f),
}

/**
 * How this device shows lists, the editor and the app's looks, as chosen in Settings. The defaults are how Writa looked before there was a choice. Kept
 * per device, like the theme: a phone and a desktop can differ.
 */
data class DisplayPrefs(
    /** The number of notes beside a notebook or a tag. */
    val counts: Boolean = true,
    val previewLines: PreviewLines = PreviewLines.Two,
    /** The date under a card's text. Whether it is still waiting to sync is said either way. */
    val cardDate: Boolean = true,
    /** The notebook and tags above a card's title. */
    val cardMeta: Boolean = true,
    /** The "Pinned" and "Unpinned" headings; without them pinned notes still come first, each with its pin. */
    val sectionHeadings: Boolean = true,
    val density: CardDensity = CardDensity.Comfortable,
    /** The row of tags above a list, to filter it by. */
    val tagFilter: Boolean = true,
    val startScreen: StartScreen = StartScreen.Notes,
    val openMode: EditorOpenMode = EditorOpenMode.Preview,
    /** Whether a note was last left in Write, for [EditorOpenMode.LastUsed]. Not a choice made in Settings. */
    val lastModeWrite: Boolean = false,
    /** The word and character counts under the desktop's editor. */
    val wordCount: Boolean = true,
    val textSize: TextSize = TextSize.Medium,
    val noteFont: NoteFont = NoteFont.Sans,
    val lineSpacing: LineSpacing = LineSpacing.Normal,
    val writingColumn: WritingColumn = WritingColumn.Medium,
    /** The notebook a new note goes in when it is not started in one; null for none. */
    val defaultNotebook: String? = null,
    val headingsFont: HeadingsFont = HeadingsFont.Serif,
    val accent: Accent = Accent.Blue,
    /** In the dark theme, a true black behind everything. */
    val pureBlack: Boolean = false,
    val corners: Corners = Corners.Rounded,
    val cardStyle: CardStyle = CardStyle.Filled,
    val interfaceSize: InterfaceSize = InterfaceSize.Default,
)

val LocalDisplayPrefs = staticCompositionLocalOf { DisplayPrefs() }
