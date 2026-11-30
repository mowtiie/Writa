package com.mowtiie.writa.desktop

import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.io.File
import java.util.Properties

/**
 * Where the window was and how big, in dp (Windows' scaled pixels), and whether it was maximized. When it was, the
 * size and place are those it goes back to when restored.
 */
internal data class WindowBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val maximized: Boolean,
) {
    /**
     * These bounds, if enough of the title bar is on one of [screens] to grab and move the window (a monitor may have
     * gone since); null if not. A size below the smallest the app is laid out for grows to it, and one larger than
     * the screen shrinks to it.
     */
    fun fittedTo(screens: List<Rectangle>): WindowBounds? {
        val screen =
            screens.firstOrNull { it.intersects(Rectangle(x, y, width, TITLE_BAR)) && titleBarShows(it) }
                ?: return null
        return copy(
            width = width.coerceIn(MIN_WIDTH, maxOf(MIN_WIDTH, screen.width)),
            height = height.coerceIn(MIN_HEIGHT, maxOf(MIN_HEIGHT, screen.height)),
        )
    }

    private fun titleBarShows(screen: Rectangle): Boolean {
        val shown = screen.intersection(Rectangle(x, y, width, TITLE_BAR))
        return shown.width >= MIN_VISIBLE && shown.height > 0
    }

    companion object {
        const val MIN_WIDTH = 640
        const val MIN_HEIGHT = 480

        /** The title bar's height, enough of which must be on a screen. */
        private const val TITLE_BAR = 32

        /** How much of the title bar must show to grab it. */
        private const val MIN_VISIBLE = 120
    }
}

/** The window's bounds, kept in [file] between launches. A missing or damaged file reads as none. */
internal class WindowBoundsStore(
    private val file: File,
) {
    fun load(): WindowBounds? =
        runCatching {
            if (!file.isFile) return null
            val properties = Properties().apply { file.inputStream().use(::load) }
            WindowBounds(
                x = properties.getProperty(X)!!.toInt(),
                y = properties.getProperty(Y)!!.toInt(),
                width = properties.getProperty(WIDTH)!!.toInt(),
                height = properties.getProperty(HEIGHT)!!.toInt(),
                maximized = properties.getProperty(MAXIMIZED).toBoolean(),
            )
        }.getOrNull()

    /** Saves [bounds]; a failure is not worth stopping the app's close for, so it is ignored. */
    fun save(bounds: WindowBounds) {
        runCatching {
            file.parentFile?.mkdirs()
            val properties =
                Properties().apply {
                    setProperty(X, bounds.x.toString())
                    setProperty(Y, bounds.y.toString())
                    setProperty(WIDTH, bounds.width.toString())
                    setProperty(HEIGHT, bounds.height.toString())
                    setProperty(MAXIMIZED, bounds.maximized.toString())
                }
            file.outputStream().use { properties.store(it, null) }
        }
    }

    private companion object {
        const val X = "x"
        const val Y = "y"
        const val WIDTH = "width"
        const val HEIGHT = "height"
        const val MAXIMIZED = "maximized"
    }
}

/** The screens' usable areas, in the same scaled units as the window's dp. */
internal fun screenBounds(): List<Rectangle> =
    runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.map { it.defaultConfiguration.bounds }
    }.getOrDefault(emptyList())
