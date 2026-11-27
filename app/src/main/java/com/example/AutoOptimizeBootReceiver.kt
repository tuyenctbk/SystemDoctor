package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.OptimizationWorker

class AutoOptimizeBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val prefs = context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("auto_optimize_on_boot", true)
        if (!isEnabled) return

        val now = System.currentTimeMillis()
        val lastRun = prefs.getLong("last_optimize_time", 0L)
        val sixHoursMs = 6 * 60 * 60 * 1000L

        if (now - lastRun >= sixHoursMs) {
            Log.d("SystemDoctor", "Scheduling boot-time OptimizationWorker...")
            try {
                val bootWork = OneTimeWorkRequestBuilder<OptimizationWorker>().build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    "system_doctor_boot_opt",
                    ExistingWorkPolicy.KEEP,
                    bootWork
                )
                prefs.edit {
                    putLong("last_optimize_time", now)
                    putBoolean("boot_optimization_completed", true)
                }
            } catch (e: Exception) {
                Log.w("SystemDoctor", "Failed to schedule boot optimization", e)
            }
        }
    }
}
