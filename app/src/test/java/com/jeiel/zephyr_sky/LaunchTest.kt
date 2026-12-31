package com.jeiel.zephyr_sky

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LaunchTest {
    @Test fun `앱이 열리고 닫힌다`() {
        ActivityScenario.launch(MainActivity::class.java).use { s -> s.onActivity { assertEquals(Lifecycle.State.RESUMED, it.lifecycle.currentState) }; s.moveToState(Lifecycle.State.CREATED); s.moveToState(Lifecycle.State.RESUMED) }
    }
}
