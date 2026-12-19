package com.example.danjiki.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.danjiki.data.FastingRepository
import com.example.danjiki.model.SessionMode
import com.example.danjiki.widget.FastingWidgetUpdater

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val repository = FastingRepository(context)
        val session = repository.getCurrentSessionSync()
        if (session.mode == SessionMode.FASTING) {
            FastingNotificationHelper.rescheduleAlarms(
                context = context,
                session = session,
                settings = repository.getCurrentSettingsSync(),
                phases = repository.getCurrentPhasesSync()
            )
        }
        FastingWidgetUpdater.updateAll(context)
    }
}
