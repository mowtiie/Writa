package com.mowtiie.writa.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/*
 * Motion used in more than one place. Every spec is the theme's motion scheme's, so it follows the platform and the
 * system's "no animations": spatial specs for what moves or changes size, effects specs for what only fades.
 */

/**
 * [content] for [target], fading from the old to the new when [key] changes. The one fading out keeps the target it
 * had, so it doesn't empty or change while it goes.
 */
@Composable
fun <S> FadeBetween(
    target: S,
    key: (S) -> Any?,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = target,
        contentKey = key,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())) using
                SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
        },
        modifier = modifier,
        content = content,
    )
}

/** A lazy list's item that slides to its new place when the list changes, and fades in and out of it. */
@Composable
fun LazyItemScope.movingItem(): Modifier {
    val motion = MaterialTheme.motionScheme
    return Modifier.animateItem(
        fadeInSpec = motion.defaultEffectsSpec(),
        placementSpec = motion.defaultSpatialSpec(),
        fadeOutSpec = motion.fastEffectsSpec(),
    )
}
