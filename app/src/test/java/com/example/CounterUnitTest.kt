package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterUnitTest {
    @Test
    fun counterState_updatesCorrectly() {
        TimerStateManager.counterValue.value = 0
        TimerStateManager.counterLockscreenActive.value = false

        TimerStateManager.counterValue.value += 1
        TimerStateManager.counterValue.value += 1
        assertEquals(2, TimerStateManager.counterValue.value)

        TimerStateManager.counterValue.value -= 1
        assertEquals(1, TimerStateManager.counterValue.value)

        TimerStateManager.counterLockscreenActive.value = true
        assertTrue(TimerStateManager.counterLockscreenActive.value)

        TimerStateManager.counterLockscreenActive.value = false
        assertFalse(TimerStateManager.counterLockscreenActive.value)
    }
}
