package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.local.ScheduleReminderEntity
import com.example.i18n.AppLanguage

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(reminder: ScheduleReminderEntity, language: AppLanguage) {
        if (!reminder.isEnabled || reminder.isDone) {
            cancel(reminder.id)
            return
        }
        val now = System.currentTimeMillis()
        if (reminder.triggerAtMillis <= now) return

        val pendingIntent = buildPendingIntent(
            reminderId = reminder.id,
            title = reminder.title(language),
            body = reminder.description(language)
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.triggerAtMillis,
            pendingIntent
        )
    }

    fun cancel(reminderId: String) {
        val pendingIntent = buildPendingIntent(reminderId, "", "")
        alarmManager.cancel(pendingIntent)
    }

    private fun buildPendingIntent(reminderId: String, title: String, body: String): PendingIntent {
        val reqCode = reminderId.hashCode()
        val intent = Intent(context, ManasikAlarmReceiver::class.java).apply {
            putExtra(ManasikAlarmReceiver.EXTRA_ID, reqCode)
            putExtra(ManasikAlarmReceiver.EXTRA_TITLE, title)
            putExtra(ManasikAlarmReceiver.EXTRA_BODY, body)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
