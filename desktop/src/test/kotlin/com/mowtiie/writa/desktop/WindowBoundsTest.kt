package com.mowtiie.writa.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.awt.Rectangle

/** The window's size and place between launches. */
class WindowBoundsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val screen = Rectangle(0, 0, 1920, 1080)

    @Test
    fun boundsAreSavedAndReadBack() {
        val store = WindowBoundsStore(folder.root.resolve("window.properties"))
        val bounds = WindowBounds(x = 120, y = 80, width = 1300, height = 850, maximized = true)

        store.save(bounds)

        assertEquals(bounds, store.load())
    }

    @Test
    fun noFileOrADamagedOneReadsAsNone() {
        val file = folder.root.resolve("window.properties")
        assertNull(WindowBoundsStore(file).load())

        file.writeText("x=12\nwidth=oops\n")
        assertNull(WindowBoundsStore(file).load())
    }

    @Test
    fun boundsOnAScreenStayAsTheyAre() {
        val bounds = WindowBounds(x = 100, y = 50, width = 1200, height = 800, maximized = false)

        assertEquals(bounds, bounds.fittedTo(listOf(screen)))
    }

    @Test
    fun boundsOnAScreenThatIsGoneAreDropped() {
        // Last on a second monitor to the right, unplugged since.
        val bounds = WindowBounds(x = 2100, y = 100, width = 1200, height = 800, maximized = false)

        assertNull(bounds.fittedTo(listOf(screen)))
    }

    @Test
    fun aTitleBarBarelyOnScreenCountsAsGone() {
        // Only 40 of its 1200 wide title bar shows at the right edge: too little to grab.
        val bounds = WindowBounds(x = 1880, y = 100, width = 1200, height = 800, maximized = false)

        assertNull(bounds.fittedTo(listOf(screen)))
    }

    @Test
    fun theSecondScreenCountsToo() {
        val bounds = WindowBounds(x = 2100, y = 100, width = 1200, height = 800, maximized = false)

        assertEquals(bounds, bounds.fittedTo(listOf(screen, Rectangle(1920, 0, 2560, 1440))))
    }

    @Test
    fun tooSmallGrowsAndTooLargeShrinksToTheScreen() {
        val small = WindowBounds(x = 0, y = 0, width = 300, height = 200, maximized = false)
        val large = WindowBounds(x = 0, y = 0, width = 4000, height = 3000, maximized = false)

        assertEquals(
            small.copy(width = WindowBounds.MIN_WIDTH, height = WindowBounds.MIN_HEIGHT),
            small.fittedTo(listOf(screen)),
        )
        assertEquals(large.copy(width = 1920, height = 1080), large.fittedTo(listOf(screen)))
    }
}
