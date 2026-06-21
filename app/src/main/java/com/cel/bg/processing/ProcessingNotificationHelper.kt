package com.cel.bg.processing

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cel.bg.MainActivity
import com.cel.bg.R
import com.cel.bg.domain.ProcessProgress
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProcessingNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun buildForegroundNotification(progress: ProcessProgress): Notification {
        ensureChannels()
        return NotificationCompat.Builder(context, CHANNEL_PROCESSING)
            .setSmallIcon(R.drawable.ic_stat_cel)
            .setContentTitle(context.getString(R.string.notification_processing_title))
            .setContentText(progress.message)
            .setProgress(100, progress.percent.coerceIn(0, 100), progress.percent < 100)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .build()
    }

    fun showCompleteNotification(displayName: String) {
        ensureChannels()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_RESULT, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_RESULT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_stat_cel)
            .setContentTitle(context.getString(R.string.notification_complete_title))
            .setContentText(context.getString(R.string.notification_complete_body, displayName))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setCategory(Notification.CATEGORY_STATUS)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_COMPLETE, notification)
    }

    fun cancelCompleteNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_COMPLETE)
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PROCESSING,
                context.getString(R.string.notification_channel_processing),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notification_channel_processing_desc)
                setShowBadge(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_COMPLETE,
                context.getString(R.string.notification_channel_complete),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_complete_desc)
            },
        )
    }

    companion object {
        const val NOTIFICATION_FOREGROUND = 7001
        const val NOTIFICATION_COMPLETE = 7002
        private const val REQUEST_OPEN_RESULT = 7100
        private const val CHANNEL_PROCESSING = "cel_processing"
        private const val CHANNEL_COMPLETE = "cel_complete"
    }
}
