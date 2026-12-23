package com.mowtiie.writa.core.ui.theme

import androidx.compose.material3.MotionScheme
import kotlin.test.Test
import kotlin.test.assertSame

class MotionTest {
    @Test
    fun thePlatformChoosesTheSprings() {
        assertSame(MotionScheme.expressive(), motionSchemeFor(animations = true, expressive = true))
        assertSame(MotionScheme.standard(), motionSchemeFor(animations = true, expressive = false))
    }

    @Test
    fun animationsTurnedOffMeanNone() {
        assertSame(NoMotion, motionSchemeFor(animations = false, expressive = true))
        assertSame(NoMotion, motionSchemeFor(animations = false, expressive = false))
    }
}
