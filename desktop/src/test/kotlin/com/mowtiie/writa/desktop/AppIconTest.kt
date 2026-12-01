package com.mowtiie.writa.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The icons drawn by `generateIcons`: every size bundled for the window, and the installer's `.ico`. */
class AppIconTest {
    @Test
    fun everySizeIsBundledAtItsSize() {
        assertEquals(AppIcon.SIZES.size, AppIcon.images.size)
        for (size in AppIcon.SIZES) {
            val image = AppIcon.image(size) as BufferedImage
            assertEquals("writa-$size.png", size, image.width)
            assertEquals("writa-$size.png", size, image.height)
        }
    }

    @Test
    fun theSmallSizesAreTheNibAloneOnClearAndTheLargeOnesTheSquare() {
        // The corner: clear around the nib, the square's pale fill once it is drawn.
        val nib = AppIcon.image(16) as BufferedImage
        val tile = AppIcon.image(256) as BufferedImage
        assertEquals(0, nib.getRGB(0, 15) ushr 24)
        assertEquals(0xFF, tile.getRGB(128, 20) ushr 24)
    }

    @Test
    fun theTrayHasTheNibAlone() {
        val tray = AppIcon.trayImage as BufferedImage
        assertEquals(AppIcon.TRAY_SIZE, tray.width)
        assertEquals(0, tray.getRGB(0, tray.height - 1) ushr 24) // clear at the corner: no square
    }

    @Test
    fun theInstallersIconHoldsEverySize() {
        val bytes = File("icons/writa.ico").readBytes()
        val ico = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0, ico.short.toInt()) // reserved
        assertEquals(1, ico.short.toInt()) // an icon
        val count = ico.short.toInt()
        assertEquals(AppIcon.SIZES.size, count)
        val sizes =
            (0 until count).map {
                val width = ico.get().toInt() and 0xFF
                ico.position(ico.position() + 7)
                val length = ico.int
                val offset = ico.int
                assertTrue("entry $it is inside the file", offset + length <= bytes.size)
                if (width == 0) 256 else width
            }
        assertEquals(AppIcon.SIZES, sizes)
    }
}
