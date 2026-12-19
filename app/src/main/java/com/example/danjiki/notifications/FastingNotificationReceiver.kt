package com.example.danjiki.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.danjiki.data.FastingRepository
import com.example.danjiki.model.SessionMode
import com.example.danjiki.widget.FastingWidgetUpdater

class FastingNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repository = FastingRepository(context)
        val session = repository.getCurrentSessionSync()
        FastingWidgetUpdater.updateAll(context)
        if (session.mode != SessionMode.FASTING) return

        val channelId = intent.getStringExtra(FastingNotificationHelper.EXTRA_CHANNEL_ID)
            ?: FastingNotificationHelper.CHANNEL_PHASE
        val notificationId = intent.getIntExtra(FastingNotificationHelper.EXTRA_NOTIFICATION_ID, 1001)
        val title = intent.getStringExtra(FastingNotificationHelper.EXTRA_TITLE) ?: return
        val message = intent.getStringExtra(FastingNotificationHelper.EXTRA_MESSAGE) ?: ""

        FastingNotificationHelper.showNotification(
            context = context,
            channelId = channelId,
            notificationId = notificationId,
            title = title,
            message = message
        )
    }
}
