package com.mowtiie.writa.core.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.MotionScheme

/**
 * The springs the app moves with: Material's [expressive] ones, which overshoot a little, or its standard ones; none
 * while [animations] are turned off.
 */
internal fun motionSchemeFor(
    animations: Boolean,
    expressive: Boolean,
): MotionScheme =
    when {
        !animations -> NoMotion
        expressive -> MotionScheme.expressive()
        else -> MotionScheme.standard()
    }

/** Everything changes at once. */
internal object NoMotion : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}
