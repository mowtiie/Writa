package com.mowtiie.writa.desktop

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The window behind the screens is white, so nothing may show it while one screen fades into another. */
@OptIn(ExperimentalTestApi::class)
class NavigationFadeTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun theScreensStayOpaqueWhileOnePlaceFadesIntoAnother() =
        runApp(folder.root, width = 1400) {
            for (place in listOf("Archive", "Tags", "Settings", "Notes")) {
                mainClock.autoAdvance = false
                onAllNodesWithText(place).onFirst().performClick()
                repeat(FRAMES) { frame ->
                    mainClock.advanceTimeBy(FRAME_MS)
                    val pixels = onAllNodes(isRoot()).onLast().captureToImage().toPixelMap()
                    // Low down in the list pane and in the middle of the pane beside it: background only.
                    for (x in listOf(400, 1000)) {
                        assertEquals("$place, frame $frame, x $x", 1f, pixels[x, 650].alpha, 0.01f)
                    }
                }
                mainClock.autoAdvance = true
                waitForIdle()
            }
        }

    private companion object {
        const val FRAMES = 6
        const val FRAME_MS = 32L
    }
}
