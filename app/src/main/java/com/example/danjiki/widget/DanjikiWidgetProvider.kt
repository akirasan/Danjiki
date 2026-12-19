package com.example.danjiki.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.danjiki.MainActivity
import com.example.danjiki.R
import com.example.danjiki.data.FastingRepository

class DanjikiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        FastingWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        FastingWidgetUpdater.updateAll(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        FastingWidgetUpdater.cancelBoundaryAlarm(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_BOUNDARY_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                FastingWidgetUpdater.updateAll(context)
            }
        }
    }

    companion object {
        const val ACTION_BOUNDARY_REFRESH = "com.example.danjiki.widget.ACTION_BOUNDARY_REFRESH"
    }
}

object FastingWidgetUpdater {
    private const val LAUNCH_APP_REQUEST_CODE = 4100
    private const val BOUNDARY_ALARM_REQUEST_CODE = 4101

    private enum class LayoutVariant {
        COMPACT,
        STANDARD,
        EXPANDED
    }

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext) ?: return
        val component = ComponentName(appContext, DanjikiWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
        if (appWidgetIds.isEmpty()) {
            cancelBoundaryAlarm(appContext)
            return
        }
        updateWidgets(appContext, appWidgetManager, appWidgetIds)
    }

    fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return

        val appContext = context.applicationContext
        val repository = FastingRepository(appContext)
        val nowMillis = System.currentTimeMillis()
        val elapsedRealtimeMillis = SystemClock.elapsedRealtime()
        val isSystemDark =
            (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

        val snapshot = FastingWidgetStateCalculator.compute(
            session = repository.getCurrentSessionSync(),
            settings = repository.getCurrentSettingsSync(),
            phases = repository.getCurrentPhasesSync(),
            nowMillis = nowMillis,
            isSystemDark = isSystemDark
        )

        val chronometerBase = elapsedRealtimeMillis - snapshot.elapsedMillis
        val openAppPendingIntent = createOpenAppPendingIntent(appContext)

        val compactViews = buildLayoutViews(
            context = appContext,
            layoutResId = R.layout.widget_fasting_compact,
            variant = LayoutVariant.COMPACT,
            snapshot = snapshot,
            chronometerBase = chronometerBase,
            openAppPendingIntent = openAppPendingIntent
        )
        val standardViews = buildLayoutViews(
            context = appContext,
            layoutResId = R.layout.widget_fasting,
            variant = LayoutVariant.STANDARD,
            snapshot = snapshot,
            chronometerBase = chronometerBase,
            openAppPendingIntent = openAppPendingIntent
        )
        val expandedViews = buildLayoutViews(
            context = appContext,
            layoutResId = R.layout.widget_fasting_expanded,
            variant = LayoutVariant.EXPANDED,
            snapshot = snapshot,
            chronometerBase = chronometerBase,
            openAppPendingIntent = openAppPendingIntent
        )

        val responsiveViews = RemoteViews(
            mapOf(
                SizeF(110f, 64f) to compactViews,
                SizeF(220f, 64f) to standardViews,
                SizeF(220f, 130f) to expandedViews
            )
        )

        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(appWidgetId, responsiveViews)
        }

        scheduleBoundaryAlarm(appContext, snapshot.nextBoundaryTriggerMillis)
    }

    fun cancelBoundaryAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(createBoundaryPendingIntent(context.applicationContext))
    }

    private fun buildLayoutViews(
        context: Context,
        layoutResId: Int,
        variant: LayoutVariant,
        snapshot: FastingWidgetSnapshot,
        chronometerBase: Long,
        openAppPendingIntent: PendingIntent
    ): RemoteViews {
        val palette = snapshot.palette
        val accentTint = ColorStateList.valueOf(palette.accentColorArgb)
        val trackTint = ColorStateList.valueOf(palette.progressTrackArgb)

        return RemoteViews(context.packageName, layoutResId).apply {
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

            val backgroundRes = if (palette.isDark) {
                R.drawable.widget_bg_dark
            } else {
                R.drawable.widget_bg_light
            }
            setInt(R.id.widget_root, "setBackgroundResource", backgroundRes)

            setColorStateList(R.id.widget_status_dot, "setImageTintList", accentTint)

            val statusText = if (variant == LayoutVariant.COMPACT) {
                snapshot.compactStatusLabel
            } else {
                snapshot.statusLabel
            }
            setTextViewText(R.id.widget_status_label, statusText)
            setTextColor(R.id.widget_status_label, palette.secondaryTextArgb)

            val goalText = if (variant == LayoutVariant.COMPACT) {
                snapshot.compactGoalBadge
            } else {
                snapshot.goalBadge
            }
            setTextViewText(R.id.widget_goal_badge, goalText)
            setTextColor(
                R.id.widget_goal_badge,
                if (snapshot.goalReached) palette.accentColorArgb else palette.secondaryTextArgb
            )

            setChronometer(R.id.widget_chronometer, chronometerBase, null, true)
            setTextColor(R.id.widget_chronometer, palette.primaryTextArgb)

            setProgressBar(R.id.widget_progress, 1000, snapshot.progressThousandths, false)
            setColorStateList(R.id.widget_progress, "setProgressTintList", accentTint)
            setColorStateList(R.id.widget_progress, "setProgressBackgroundTintList", trackTint)

            val phaseText = if (variant == LayoutVariant.COMPACT) {
                snapshot.compactPhaseLabel
            } else {
                snapshot.phaseLabel
            }
            setTextViewText(R.id.widget_phase_title, phaseText)
            setTextColor(
                R.id.widget_phase_title,
                if (snapshot.isFasting) palette.primaryTextArgb else palette.secondaryTextArgb
            )

            if (variant != LayoutVariant.COMPACT) {
                setTextViewText(R.id.widget_secondary_meta, snapshot.secondaryMeta)
                setTextColor(
                    R.id.widget_secondary_meta,
                    if (snapshot.goalReached) palette.accentColorArgb else palette.secondaryTextArgb
                )

                if (snapshot.nextPhaseLabel.isNotBlank()) {
                    setViewVisibility(R.id.widget_next_phase, View.VISIBLE)
                    setTextViewText(R.id.widget_next_phase, snapshot.nextPhaseLabel)
                    setTextColor(R.id.widget_next_phase, palette.secondaryTextArgb)
                } else {
                    setViewVisibility(R.id.widget_next_phase, View.GONE)
                }
            }

            if (variant == LayoutVariant.EXPANDED) {
                setTextViewText(R.id.widget_phase_subtitle, snapshot.phaseSubtitle)
                setTextColor(R.id.widget_phase_subtitle, palette.secondaryTextArgb)
            }
        }
    }

    private fun scheduleBoundaryAlarm(context: Context, triggerAtMillis: Long?) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = createBoundaryPendingIntent(context)
        alarmManager.cancel(pendingIntent)

        if (triggerAtMillis != null && triggerAtMillis > System.currentTimeMillis()) {
            // Slight 2-second buffer ensures we are past the threshold when the receiver computes the phase
            alarmManager.set(AlarmManager.RTC, triggerAtMillis + 2_000L, pendingIntent)
        }
    }

    private fun createOpenAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            LAUNCH_APP_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createBoundaryPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DanjikiWidgetProvider::class.java).apply {
            action = DanjikiWidgetProvider.ACTION_BOUNDARY_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            BOUNDARY_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
