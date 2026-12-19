package com.example.danjiki.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.danjiki.MainActivity
import com.example.danjiki.R
import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.SessionMode

object FastingNotificationHelper {
    const val CHANNEL_GOAL = "danjiki_goal_channel"
    const val CHANNEL_PHASE = "danjiki_phase_channel"

    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"

    private const val REQUEST_CODE_GOAL = 1000
    private const val REQUEST_CODE_PHASE_BASE = 2000
    private const val MAX_TRACKED_PHASES = 30

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val goalChannel = NotificationChannel(
            CHANNEL_GOAL,
            "Objetivo de ayuno",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos cuando completas las horas objetivo de tu ayuno"
        }

        val phaseChannel = NotificationChannel(
            CHANNEL_PHASE,
            "Fases metabólicas",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos cuando tu cuerpo entra en un nuevo ciclo metabólico"
        }

        manager.createNotificationChannel(goalChannel)
        manager.createNotificationChannel(phaseChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        cancelAlarm(context, alarmManager, REQUEST_CODE_GOAL)
        for (index in 0 until MAX_TRACKED_PHASES) {
            cancelAlarm(context, alarmManager, REQUEST_CODE_PHASE_BASE + index)
        }
    }

    fun rescheduleAlarms(
        context: Context,
        session: ActiveSession,
        settings: AppSettings,
        phases: List<MetabolicPhase>
    ) {
        ensureChannels(context)
        cancelAllAlarms(context)

        if (session.mode != SessionMode.FASTING) return

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()

        if (settings.notifyGoalReached) {
            val goalTrigger = session.startTimeMillis + session.goalHours * 3_600_000L
            if (goalTrigger > now) {
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQUEST_CODE_GOAL,
                    triggerAtMillis = goalTrigger,
                    channelId = CHANNEL_GOAL,
                    title = "¡Objetivo de ${session.goalHours}h completado!",
                    message = "Has alcanzado tu meta de ayuno. Puedes finalizarlo o continuar sumando horas."
                )
            }
        }

        if (settings.notifyPhaseChanges) {
            phases
                .sortedBy { it.startHour }
                .filter { it.startHour > 0 }
                .take(MAX_TRACKED_PHASES)
                .forEachIndexed { index, phase ->
                    val phaseTrigger = session.startTimeMillis + phase.startHour * 3_600_000L
                    if (phaseTrigger > now) {
                        val subtitlePart = if (phase.subtitle.isNotBlank()) " · ${phase.subtitle}" else ""
                        scheduleAlarm(
                            context = context,
                            alarmManager = alarmManager,
                            requestCode = REQUEST_CODE_PHASE_BASE + index,
                            triggerAtMillis = phaseTrigger,
                            channelId = CHANNEL_PHASE,
                            title = "Fase ${phase.startHour}h: ${phase.title}",
                            message = "Tu cuerpo ha entrado en ${phase.title}$subtitlePart."
                        )
                    }
                }
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String
    ) {
        ensureChannels(context)
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(
                if (channelId == CHANNEL_GOAL) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        channelId: String,
        title: String,
        message: String
    ) {
        val intent = Intent(context, FastingNotificationReceiver::class.java).apply {
            putExtra(EXTRA_CHANNEL_ID, channelId)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, FastingNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
