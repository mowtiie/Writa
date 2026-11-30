package com.mowtiie.writa.core.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubmitOnEnterTest {
    @Test
    fun enterGoingDownSubmits() {
        assertTrue(isHardwareSubmit(Key.Enter, KeyEventType.KeyDown))
    }

    @Test
    fun enterComingUpDoesNotSubmitASecondTime() {
        assertFalse(isHardwareSubmit(Key.Enter, KeyEventType.KeyUp))
    }

    @Test
    fun otherKeysDoNotSubmit() {
        assertFalse(isHardwareSubmit(Key.A, KeyEventType.KeyDown))
        assertFalse(isHardwareSubmit(Key.Tab, KeyEventType.KeyDown))
    }
}
