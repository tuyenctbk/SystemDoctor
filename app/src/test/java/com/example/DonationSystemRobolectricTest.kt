package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import com.example.data.DonationEngagementManager
import com.example.data.DonationManager
import com.example.data.DonationPromptTrigger
import com.example.data.findActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DonationSystemRobolectricTest {

    @Test
    fun `findActivity unwraps nested ContextWrappers to return live Activity`() {
        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        val activity = controller.get()
        val wrappedOnce = ContextWrapper(activity)
        val wrappedTwice = ContextWrapper(wrappedOnce)

        assertSame(activity, activity.findActivity())
        assertSame(activity, wrappedTwice.findActivity())

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        assertNull(appContext.findActivity())
    }

    @Test
    fun `DonationManager initializes with either Context or Activity cleanly`() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val managerFromContext = DonationManager(appContext)
        assertEquals(4, managerFromContext.uiState.value.tiers.size)
        managerFromContext.release()

        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val managerFromActivity = DonationManager(activity)
        assertEquals(4, managerFromActivity.uiState.value.tiers.size)
        managerFromActivity.release()
    }

    @Test
    fun `engagement engine never prompts on launch and permanently disables for supporters`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val engagement = DonationEngagementManager(context)
        engagement.recordAppLaunch()
        assertFalse(engagement.state.value.showHomeBanner)
        assertFalse(engagement.state.value.showPostOperationCard)
        assertEquals(DonationPromptTrigger.None, engagement.state.value.activePromptTrigger)

        // Backdate install by 3 days to simulate real sustained usage
        context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
            .edit()
            .putLong("first_install_timestamp", System.currentTimeMillis() - (3L * 24 * 60 * 60 * 1000L))
            .apply()

        engagement.recordAppLaunch()
        engagement.recordAppLaunch()
        repeat(3) { engagement.recordSuccessfulOperation() }

        assertTrue(engagement.state.value.showHomeBanner)
        assertTrue(engagement.state.value.showPostOperationCard)

        // Unlocking supporter disables all banners and prompts permanently
        engagement.markSupporterUnlocked()
        assertFalse(engagement.state.value.showHomeBanner)
        assertFalse(engagement.state.value.showPostOperationCard)
        assertEquals(DonationPromptTrigger.None, engagement.state.value.activePromptTrigger)
        assertNotNull(engagement.state.value)
    }
}
