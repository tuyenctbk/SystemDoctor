package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import java.util.Locale

class OptimizationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val repository = SystemRepository(context)

        repository.optimizePerformance()
        context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE).edit {
            putLong("last_optimize_time", System.currentTimeMillis())
        }

        val storageInfo = repository.getStorageInfo()
        val freePercentage = storageInfo.freePercentage * 100.0

        val memoryInfo = repository.getMemoryInfo()
        val memPercentage = memoryInfo.usedPercentage * 100.0

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return Result.success()

        if (!canNotify || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return Result.success()
        }

        val channelId = "system_doctor_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (storageInfo.totalBytes > 0L && freePercentage < 15.0) {
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification_health)
                .setContentTitle(context.getString(R.string.notif_low_storage_title))
                .setContentText(
                    context.getString(
                        R.string.notif_low_storage_desc,
                        String.format(Locale.US, "%.1f", freePercentage)
                    )
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            notificationManager.notify(101, notification)
        }

        if (memoryInfo.totalBytes > 0L && memPercentage > 85.0) {
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification_health)
                .setContentTitle(context.getString(R.string.notif_high_load_title))
                .setContentText(
                    context.getString(
                        R.string.notif_high_load_desc,
                        String.format(Locale.US, "%.1f", memPercentage)
                    )
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            notificationManager.notify(102, notification)
        }

        return Result.success()
    }
}
