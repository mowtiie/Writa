package com.mowtiie.writa.desktop

import java.awt.Image
import javax.imageio.ImageIO

/**
 * Writa's icon on the desktop, drawn at each size Windows asks for (from the SVGs in `desktop/icons`, by
 * `./gradlew :desktop:generateIcons`): the nib alone up to [NIB_UP_TO] pixels, where the square would leave it too
 * small to read, and the nib on its rounded square above, as on the phone.
 */
internal object AppIcon {
    /** The title bar's and the tray's sizes at 100-150 %, then the taskbar's, Alt+Tab's and larger. */
    val SIZES = listOf(16, 20, 24, 32, 40, 48, 64, 128, 256)
    const val NIB_UP_TO = 24
    const val FOLDER = "icons"

    fun fileName(size: Int) = "writa-$size.png"

    /** The tray's: the nib alone, large enough for Windows to scale down to the tray at any display scaling. */
    const val TRAY_FILE = "writa-tray.png"
    const val TRAY_SIZE = 64

    val trayImage: Image? by lazy {
        AppIcon::class.java.getResourceAsStream("/$FOLDER/$TRAY_FILE")?.use(ImageIO::read)
    }

    /** Every size, for the window: Windows picks the one closest to each place it shows the icon. */
    val images: List<Image> by lazy { SIZES.mapNotNull(::image) }

    /** The icon at [size] pixels, or null if it is not bundled (a build that skipped the resources). */
    fun image(size: Int): Image? =
        AppIcon::class.java
            .getResourceAsStream("/$FOLDER/${fileName(size)}")
            ?.use(ImageIO::read)
}
