package com.neckplace.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.neckplace.app.MainActivity
import com.neckplace.app.R
import com.neckplace.core.model.PulseType
import com.neckplace.core.network.IncomingNotificationPayload
import com.neckplace.core.network.NotificationCategory
import com.neckplace.core.network.NotificationContract
import com.neckplace.core.network.PulseDocumentMapper

/**
 * Manages Neckplace Android notification channels, runtime permission checks,
 * and deep-linked notification delivery for Pulse, Secret Notes, Pairing, and Reminders.
 */
class NeckplaceNotificationManager(context: Context) {
    private val appContext = context.applicationContext

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }
    }

    fun ensureChannels() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channels = NotificationCategory.entries.map { category ->
            val importance = when (category) {
                NotificationCategory.PULSE, NotificationCategory.PAIRING ->
                    NotificationManager.IMPORTANCE_HIGH
                NotificationCategory.NOTES, NotificationCategory.REMINDERS ->
                    NotificationManager.IMPORTANCE_DEFAULT
            }
            NotificationChannel(category.channelId, category.titleTr, importance).apply {
                description = category.descriptionTr
                enableVibration(true)
                if (category == NotificationCategory.PULSE) {
                    vibrationPattern = PulseDocumentMapper.patternFor(PulseType.HEARTBEAT).timings
                }
            }
        }
        manager.createNotificationChannels(channels)
    }

    fun showNotification(payload: IncomingNotificationPayload) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationContract.EXTRA_ROUTE, payload.targetRoute)
            payload.pulseType?.let {
                putExtra(NotificationContract.EXTRA_PULSE_TYPE, it.name)
            }
            payload.deepLinkUri?.let { raw ->
                data = Uri.parse(raw)
                putExtra(NotificationContract.EXTRA_DEEP_LINK, raw)
            }
        }
        val requestCode = (payload.category.ordinal + 1) * 1000 +
            ((System.currentTimeMillis() and 0x0FFF).toInt())
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(appContext, payload.category.channelId)
            .setSmallIcon(R.drawable.ic_stat_neckplace)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(
                if (payload.category == NotificationCategory.PULSE ||
                    payload.category == NotificationCategory.PAIRING
                ) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )

        payload.pulseType?.let { pulseType ->
            builder.setVibrate(PulseDocumentMapper.patternFor(pulseType).timings)
        }

        runCatching {
            NotificationManagerCompat.from(appContext).notify(requestCode, builder.build())
        }
    }
}
