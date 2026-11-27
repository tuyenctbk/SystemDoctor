package com.example.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class DonationPromptTrigger {
    data object None : DonationPromptTrigger()
    data class Milestone(val completedCount: Int) : DonationPromptTrigger()
    data object SmartAutoPrompt : DonationPromptTrigger()
}

data class DonationEngagementState(
    val isSupporter: Boolean = false,
    val successfulOperations: Int = 0,
    val appLaunches: Int = 0,
    val showHomeBanner: Boolean = false,
    val showPostOperationCard: Boolean = false,
    val activePromptTrigger: DonationPromptTrigger = DonationPromptTrigger.None
)

/**
 * Non-intrusive Satisfaction Safeguard engagement engine.
 * - Never prompts on app start.
 * - Never prompts new or casual visitors (< 3 operations or < 2 days since install).
 * - Respects strict 14-day banner dismiss cooldown and 30-day smart dialog cooldown.
 * - Permanently disables all prompts when user becomes an Active Supporter.
 */
class DonationEngagementManager(context: Context) {

    private val prefs = context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_FIRST_INSTALL_TS)) {
            prefs.edit { putLong(KEY_FIRST_INSTALL_TS, System.currentTimeMillis()) }
        }
    }

    private val _state = MutableStateFlow(computeState(DonationPromptTrigger.None))
    val state: StateFlow<DonationEngagementState> = _state.asStateFlow()

    fun recordAppLaunch() {
        val next = prefs.getInt(KEY_APP_LAUNCHES, 0) + 1
        prefs.edit { putInt(KEY_APP_LAUNCHES, next) }
        // Never show popup dialog on app start; only refresh passive eligibility flags.
        _state.value = computeState(DonationPromptTrigger.None)
    }

    /**
     * Called strictly at Value Realization Moments (after a successful scan, cache clear,
     * RAM optimization, or hardware diagnostic check completes).
     */
    fun recordSuccessfulOperation() {
        val nextOps = prefs.getInt(KEY_SUCCESSFUL_OPS, 0) + 1
        prefs.edit { putInt(KEY_SUCCESSFUL_OPS, nextOps) }

        if (isSupporter()) {
            _state.value = computeState(DonationPromptTrigger.None)
            return
        }

        val now = System.currentTimeMillis()
        val daysSinceInstall = daysSince(prefs.getLong(KEY_FIRST_INSTALL_TS, now), now)
        val lastAutoPromptTs = prefs.getLong(KEY_AUTO_PROMPT_SHOWN_TS, 0L)
        val autoPromptCooldownElapsed = (now - lastAutoPromptTs) >= THIRTY_DAYS_MS
        val lastMilestoneShown = prefs.getInt(KEY_LAST_MILESTONE_SHOWN, 0)
        val eligibleMilestone = MILESTONES.firstOrNull { nextOps >= it && it > lastMilestoneShown }

        val trigger = when {
            // Gamified milestones (10, 25, 50 tasks) — respect install age & 30-day dialog cooldown
            eligibleMilestone != null && daysSinceInstall >= 2 && autoPromptCooldownElapsed -> {
                prefs.edit {
                    putInt(KEY_LAST_MILESTONE_SHOWN, eligibleMilestone)
                    putLong(KEY_AUTO_PROMPT_SHOWN_TS, now)
                }
                DonationPromptTrigger.Milestone(eligibleMilestone)
            }
            // Smart Auto-Prompt: 7+ successful operations, 2+ days since install, 30-day cooldown
            nextOps >= 7 && daysSinceInstall >= 2 && autoPromptCooldownElapsed -> {
                prefs.edit { putLong(KEY_AUTO_PROMPT_SHOWN_TS, now) }
                DonationPromptTrigger.SmartAutoPrompt
            }
            else -> DonationPromptTrigger.None
        }

        _state.value = computeState(trigger)
    }

    fun dismissHomeBanner() {
        prefs.edit { putLong(KEY_BANNER_DISMISSED_TS, System.currentTimeMillis()) }
        _state.value = computeState(_state.value.activePromptTrigger)
    }

    fun dismissActivePrompt() {
        prefs.edit { putLong(KEY_AUTO_PROMPT_SHOWN_TS, System.currentTimeMillis()) }
        _state.value = computeState(DonationPromptTrigger.None)
    }

    fun markSupporterUnlocked() {
        prefs.edit { putBoolean(KEY_IS_SUPPORTER, true) }
        _state.value = computeState(DonationPromptTrigger.None)
    }

    private fun isSupporter(): Boolean = prefs.getBoolean(KEY_IS_SUPPORTER, false)

    private fun computeState(trigger: DonationPromptTrigger): DonationEngagementState {
        val supporter = isSupporter()
        val ops = prefs.getInt(KEY_SUCCESSFUL_OPS, 0)
        val launches = prefs.getInt(KEY_APP_LAUNCHES, 0)
        val now = System.currentTimeMillis()
        val firstInstall = prefs.getLong(KEY_FIRST_INSTALL_TS, now)
        val daysSinceInstall = daysSince(firstInstall, now)
        val bannerDismissedTs = prefs.getLong(KEY_BANNER_DISMISSED_TS, 0L)
        val bannerCooldownElapsed = (now - bannerDismissedTs) >= FOURTEEN_DAYS_MS

        val homeBannerEligible = !supporter &&
            ops >= 3 &&
            launches >= 3 &&
            daysSinceInstall >= 2 &&
            bannerCooldownElapsed

        val postOpCardEligible = !supporter &&
            ops >= 3 &&
            bannerCooldownElapsed

        return DonationEngagementState(
            isSupporter = supporter,
            successfulOperations = ops,
            appLaunches = launches,
            showHomeBanner = homeBannerEligible,
            showPostOperationCard = postOpCardEligible,
            activePromptTrigger = if (supporter) DonationPromptTrigger.None else trigger
        )
    }

    private fun daysSince(startMs: Long, nowMs: Long): Long {
        return ((nowMs - startMs).coerceAtLeast(0L)) / ONE_DAY_MS
    }

    companion object {
        private const val KEY_FIRST_INSTALL_TS = "first_install_timestamp"
        private const val KEY_APP_LAUNCHES = "app_launch_count"
        private const val KEY_SUCCESSFUL_OPS = "successful_operations_count"
        private const val KEY_BANNER_DISMISSED_TS = "home_banner_dismissed_ts"
        private const val KEY_AUTO_PROMPT_SHOWN_TS = "auto_prompt_shown_ts"
        private const val KEY_LAST_MILESTONE_SHOWN = "last_milestone_shown"
        private const val KEY_IS_SUPPORTER = "is_active_supporter"

        private const val ONE_DAY_MS = 24L * 60 * 60 * 1000L
        private const val FOURTEEN_DAYS_MS = 14L * ONE_DAY_MS
        private const val THIRTY_DAYS_MS = 30L * ONE_DAY_MS
        private val MILESTONES = setOf(10, 25, 50)
    }
}
