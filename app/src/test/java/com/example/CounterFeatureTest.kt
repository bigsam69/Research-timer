package com.example

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CounterFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        TimerStateManager.initialize(context)
        TimerStateManager.counterValue.value = 0
        TimerStateManager.counterLockscreenActive.value = false
        TimerStateManager.selectedTab.value = "laboratory"
    }

    @Test
    fun counterTab_incrementAndDecrement_updatesDisplayAndState() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ResearchTimerScreenContent()
            }
        }

        composeTestRule.onNodeWithTag("tab_counter").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("counter_value_text").assertTextEquals("0")
        composeTestRule.onNodeWithTag("counter_increment").performClick()
        composeTestRule.onNodeWithTag("counter_increment").performClick()
        composeTestRule.onNodeWithTag("counter_value_text").assertTextEquals("2")
        assertEquals(2, TimerStateManager.counterValue.value)

        composeTestRule.onNodeWithTag("counter_decrement").performClick()
        composeTestRule.onNodeWithTag("counter_value_text").assertTextEquals("1")
        assertEquals(1, TimerStateManager.counterValue.value)
    }

    @Test
    fun counterService_postsPublicLockscreenNotification_andHandlesActions() {
        val controller = Robolectric.buildService(
            CounterLockscreenService::class.java,
            Intent(context, CounterLockscreenService::class.java).apply {
                action = CounterLockscreenService.ACTION_START
            }
        ).create().startCommand(0, 0)

        val service = controller.get()
        val shadowService = shadowOf(service)
        val notification = shadowService.lastForegroundNotification
        assertNotNull(notification)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = notificationManager.getNotificationChannel(CounterLockscreenService.CHANNEL_ID_COUNTER)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)

        service.onStartCommand(
            Intent(context, CounterLockscreenService::class.java).apply {
                action = CounterLockscreenService.ACTION_INCREMENT
            },
            0,
            1
        )
        assertEquals(1, TimerStateManager.counterValue.value)
        assertTrue(TimerStateManager.counterLockscreenActive.value)

        service.onStartCommand(
            Intent(context, CounterLockscreenService::class.java).apply {
                action = CounterLockscreenService.ACTION_DECREMENT
            },
            0,
            2
        )
        assertEquals(0, TimerStateManager.counterValue.value)

        service.onStartCommand(
            Intent(context, CounterLockscreenService::class.java).apply {
                action = CounterLockscreenService.ACTION_STOP
            },
            0,
            3
        )
        assertFalse(TimerStateManager.counterLockscreenActive.value)
    }
}
