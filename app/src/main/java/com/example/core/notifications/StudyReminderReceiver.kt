package com.example.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "StudySphere Reminder"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "Time for your scheduled study goal!"
        val channel = intent.getStringExtra(NotificationHelper.EXTRA_CHANNEL) ?: NotificationHelper.CHANNEL_REMINDERS
        val id = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, 2001)
        NotificationHelper.showNotification(context, channel, id, title, body)
    }
}
