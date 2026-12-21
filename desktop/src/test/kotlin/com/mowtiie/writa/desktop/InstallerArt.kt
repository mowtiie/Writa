package com.mowtiie.writa.desktop

import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO

/**
 * The installers' artwork, drawn from `desktop/icons/writa.svg` (`./gradlew :desktop:generateInstallerArt`): the MSI's
 * banner and welcome picture (BMP, at the sizes Windows Installer's dialogs expect) and Setup.exe's logo. Commit what
 * it writes.
 *
 * Arguments: the folder of the SVGs and the folder to write to.
 */
fun main(args: Array<String>) {
    val (svgs, out) = args.map(::File)
    val tile = File(svgs, "writa.svg").readBytes()
    out.mkdirs()

    fun icon(size: Int): BufferedImage = ImageIO.read(ByteArrayInputStream(render(tile, size)))

    bitmap(File(out, "banner.bmp"), BANNER_WIDTH, BANNER_HEIGHT) { g ->
        g.drawImage(icon(BANNER_ICON), BANNER_WIDTH - BANNER_ICON - 8, (BANNER_HEIGHT - BANNER_ICON) / 2, null)
    }
    // The dialogs put their text to the right of the panel.
    bitmap(File(out, "dialog.bmp"), BANNER_WIDTH, DIALOG_HEIGHT) { g ->
        g.color = PANEL
        g.fillRect(0, 0, PANEL_WIDTH, DIALOG_HEIGHT)
        g.drawImage(icon(PANEL_ICON), (PANEL_WIDTH - PANEL_ICON) / 2, 40, null)
    }
    File(out, "logo.png").writeBytes(render(tile, LOGO_SIZE))
    println("Wrote banner.bmp, dialog.bmp and logo.png to ${out.path}")
}

private fun bitmap(
    file: File,
    width: Int,
    height: Int,
    draw: (java.awt.Graphics2D) -> Unit,
) {
    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val g = image.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.color = Color.WHITE
    g.fillRect(0, 0, width, height)
    draw(g)
    g.dispose()
    check(ImageIO.write(image, "bmp", file)) { "No BMP writer" }
}

private val PANEL = Color(0xF0F8FF)
private const val BANNER_WIDTH = 493
private const val BANNER_HEIGHT = 58
private const val DIALOG_HEIGHT = 312
private const val PANEL_WIDTH = 164
private const val BANNER_ICON = 44
private const val PANEL_ICON = 104
private const val LOGO_SIZE = 64
