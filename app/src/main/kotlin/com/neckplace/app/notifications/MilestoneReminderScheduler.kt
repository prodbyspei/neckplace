package com.neckplace.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.neckplace.core.network.IncomingNotificationPayload
import com.neckplace.core.network.MilestoneCountdown
import com.neckplace.core.network.MilestonesCalculator
import com.neckplace.core.network.NotificationCategory

/**
 * Schedules the next upcoming special-day reminder using `AlarmManager.setAndAllowWhileIdle`
 * so no special `SCHEDULE_EXACT_ALARM` permission or Play Store declaration is needed.
 */
class MilestoneReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleNext(
        milestones: List<MilestoneCountdown>,
        enabled: Boolean,
        daysBefore: Int,
    ) {
        if (!enabled) {
            cancel()
            return
        }
        val nextScheduled = milestones.firstNotNullOfOrNull { milestone ->
            MilestonesCalculator.computeReminderTriggerEpochMillis(
                milestone = milestone,
                daysBefore = daysBefore,
            )?.let { triggerMillis -> milestone to triggerMillis }
        }
        val manager = alarmManager
        if (nextScheduled == null || manager == null) {
            cancel()
            return
        }
        val (milestone, triggerMillis) = nextScheduled
        val body = when (daysBefore) {
            0 -> "Bugün ${milestone.title}! Birlikte kutlamayı unutmayın."
            1 -> "Yarın ${milestone.title} (${milestone.dateLabelTr}). Küçük bir sürpriz hazırla!"
            else -> "$daysBefore gün sonra ${milestone.title} (${milestone.dateLabelTr})."
        }
        val pendingIntent = buildPendingIntent(
            title = "Yaklaşan Özel Gün: ${milestone.title}",
            body = body,
        )
        runCatching {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent,
            )
        }
    }

    fun cancel() {
        val manager = alarmManager ?: return
        runCatching {
            manager.cancel(buildPendingIntent(title = "", body = ""))
        }
    }

    private fun buildPendingIntent(title: String, body: String): PendingIntent {
        val intent = Intent(appContext, MilestoneReminderReceiver::class.java).apply {
            action = ACTION_MILESTONE_REMINDER
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        return PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_MILESTONE_REMINDER = "com.neckplace.app.ACTION_MILESTONE_REMINDER"
        const val EXTRA_TITLE = "reminder_title"
        const val EXTRA_BODY = "reminder_body"
        private const val REQUEST_CODE = 4201
    }
}

class MilestoneReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != MilestoneReminderScheduler.ACTION_MILESTONE_REMINDER) return
        val title = intent.getStringExtra(MilestoneReminderScheduler.EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Neckplace Özel Gün Hatırlatması"
        val body = intent.getStringExtra(MilestoneReminderScheduler.EXTRA_BODY)
            ?.takeIf { it.isNotBlank() } ?: "Yaklaşan özel gününü görmek için dokun."
        NeckplaceNotificationManager(context).showNotification(
            IncomingNotificationPayload(
                category = NotificationCategory.REMINDERS,
                title = title,
                body = body,
                targetRoute = NotificationCategory.REMINDERS.defaultRoute,
            ),
        )
    }
}
