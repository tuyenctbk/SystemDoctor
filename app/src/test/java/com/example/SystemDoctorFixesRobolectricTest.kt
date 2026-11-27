package com.example

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DonationBillingManager
import com.example.data.DonationEngagementManager
import com.example.data.DonationPromptTrigger
import com.example.data.SystemRepository
import com.example.model.ConnectionInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemDoctorFixesRobolectricTest {

    @Test
    fun `cache and ghost files are never double-counted and clearAppOwnedCaches clears both`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SystemRepository(context)

        // Start clean
        repo.clearAppOwnedCaches()

        val cacheTmp = File(context.cacheDir, "inside_cache.tmp").apply {
            writeBytes(ByteArray(2048))
        }
        val filesTmp = File(context.filesDir, "outside_cache.tmp").apply {
            writeBytes(ByteArray(4096))
        }

        try {
            val info = repo.getStorageInfo()
            assertTrue("cacheBytes should include inside_cache.tmp", info.cacheBytes >= 2048L)
            assertEquals("ghostBytes should count only outside_cache.tmp (no double counting)", 4096L, info.ghostBytes)
            assertEquals(info.cacheBytes + info.ghostBytes, info.reclaimableCacheBytes)

            val freed = repo.clearAppOwnedCaches()
            assertTrue("clearAppOwnedCaches should free both cache and ghost temp files", freed >= 6144L)
            assertFalse("inside_cache.tmp should be deleted", cacheTmp.exists())
            assertFalse("outside_cache.tmp should be deleted", filesTmp.exists())
        } finally {
            cacheTmp.delete()
            filesTmp.delete()
        }
    }

    @Test
    fun `path prefix collision cannot delete files or dirs outside allowed roots`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SystemRepository(context)

        val siblingDir = File(context.cacheDir.parentFile, "${context.cacheDir.name}_protected")
        siblingDir.mkdirs()
        val protectedFile = File(siblingDir, "important.dat").apply {
            writeBytes(ByteArray(1024))
        }

        try {
            val cleared = repo.clearSpecificCacheDirectory(siblingDir.absolutePath)
            assertEquals(0L, cleared)
            assertTrue("Protected sibling file must not be deleted", protectedFile.exists())

            val deleted = repo.deleteAppOwnedFileIfPossible(protectedFile.absolutePath)
            assertFalse("Protected sibling file must not be deletable", deleted)
            assertTrue("Protected sibling file must still exist", protectedFile.exists())
        } finally {
            protectedFile.delete()
            siblingDir.delete()
        }
    }

    @Test
    fun `ConnectionInfo qualityScore returns zero on 100 percent packet loss or offline`() {
        val totalLoss = ConnectionInfo(
            downloadSpeedMbps = 100.0,
            pingMs = 0,
            jitterMs = 0,
            packetLossPercentage = 100.0,
            isConnected = true
        )
        assertEquals(0f, totalLoss.qualityScore, 0.001f)

        val offline = ConnectionInfo(
            downloadSpeedMbps = 0.0,
            pingMs = 0,
            jitterMs = 0,
            packetLossPercentage = 0.0,
            isConnected = false
        )
        assertEquals(0f, offline.qualityScore, 0.001f)

        val measuredGood = ConnectionInfo(
            downloadSpeedMbps = 50.0,
            pingMs = 20,
            jitterMs = 3,
            packetLossPercentage = 0.0,
            isConnected = true
        )
        assertEquals(80f, measuredGood.qualityScore, 0.001f)
    }

    @Test
    fun `DonationEngagementManager enforces 2-day safeguard and 30-day cooldown on milestones`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val engagement = DonationEngagementManager(context)

        // Day 0: even 10 operations must NOT trigger any modal prompt
        repeat(10) { engagement.recordSuccessfulOperation() }
        assertEquals(DonationPromptTrigger.None, engagement.state.value.activePromptTrigger)

        // Backdate install by 3 days: next operation reaches SmartAutoPrompt / Milestone
        prefs.edit().clear().commit()
        val agedEngagement = DonationEngagementManager(context)
        prefs.edit()
            .putLong("first_install_timestamp", System.currentTimeMillis() - (3L * 24 * 60 * 60 * 1000L))
            .commit()

        repeat(7) { agedEngagement.recordSuccessfulOperation() }
        assertEquals(DonationPromptTrigger.SmartAutoPrompt, agedEngagement.state.value.activePromptTrigger)
        agedEngagement.dismissActivePrompt()

        // Reaching op #10 right after dismissing op #7 must respect 30-day cooldown
        repeat(3) { agedEngagement.recordSuccessfulOperation() }
        assertEquals(DonationPromptTrigger.None, agedEngagement.state.value.activePromptTrigger)
    }

    @Test
    fun `DonationBillingManager binds and unbinds Activity safely across lifecycle`() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val manager = DonationBillingManager(appContext)
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()

        manager.bindHostContext(activity)
        manager.unbindHostActivity(activity)
        manager.release()

        assertEquals(4, manager.uiState.value.tiers.size)
    }
}
