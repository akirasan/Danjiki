package com.example.danjiki.widget

import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.FastingRingColorMode
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.ThemeMode
import com.example.danjiki.util.TimeFormatters
import java.time.ZoneId
import kotlin.math.roundToInt

data class FastingWidgetPalette(
    val isDark: Boolean,
    val accentColorArgb: Int,
    val primaryTextArgb: Int,
    val secondaryTextArgb: Int,
    val progressTrackArgb: Int
)

data class FastingWidgetSnapshot(
    val isFasting: Boolean,
    val goalReached: Boolean,
    val statusLabel: String,
    val compactStatusLabel: String,
    val goalBadge: String,
    val compactGoalBadge: String,
    val secondaryMeta: String,
    val phaseLabel: String,
    val compactPhaseLabel: String,
    val phaseSubtitle: String,
    val nextPhaseLabel: String,
    val progressThousandths: Int,
    val elapsedMillis: Long,
    val nextBoundaryTriggerMillis: Long?,
    val palette: FastingWidgetPalette
)

object FastingWidgetStateCalculator {
    private const val DARK_PRIMARY_TEXT = 0xFFEAF0EE.toInt()
    private const val DARK_SECONDARY_TEXT = 0xFF9AA7A4.toInt()
    private const val DARK_PROGRESS_TRACK = 0x29FFFFFF

    private const val LIGHT_PRIMARY_TEXT = 0xFF171D1C.toInt()
    private const val LIGHT_SECONDARY_TEXT = 0xFF5A6664.toInt()
    private const val LIGHT_PROGRESS_TRACK = 0x1F171D1C

    private const val EATING_ACCENT_DARK = 0xFF8FA8B8.toInt()
    private const val EATING_ACCENT_LIGHT = 0xFF556E7D.toInt()

    fun compute(
        session: ActiveSession,
        settings: AppSettings,
        phases: List<MetabolicPhase>,
        nowMillis: Long,
        isSystemDark: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FastingWidgetSnapshot {
        val isFasting = session.mode == SessionMode.FASTING
        val elapsedMillis = (nowMillis - session.startTimeMillis).coerceAtLeast(0L)
        val goalHours = session.goalHours.coerceIn(1, 168)
        val goalMillis = goalHours * 3_600_000L
        val goalReached = isFasting && elapsedMillis >= goalMillis

        val currentPhase = if (isFasting) {
            TimeFormatters.findCurrentPhase(elapsedMillis, phases)
        } else {
            null
        }
        val nextPhase = if (isFasting) {
            TimeFormatters.findNextPhase(elapsedMillis, phases)
        } else {
            null
        }

        val rawProgress = if (isFasting) {
            elapsedMillis.toDouble() / goalMillis.toDouble()
        } else {
            val eatingGoalHours = (24 - goalHours).coerceAtLeast(1)
            elapsedMillis.toDouble() / (eatingGoalHours * 3_600_000.0)
        }
        val clampedFraction = rawProgress.coerceIn(0.0, 1.0)
        val progressThousandths = (clampedFraction * 1000.0).roundToInt().coerceIn(0, 1000)
        val percentInt = (rawProgress * 100.0).roundToInt().coerceAtLeast(0)

        val statusLabel = when {
            !isFasting -> "VENTANA DE COMIDA"
            goalReached -> "META CUMPLIDA"
            else -> "AYUNANDO"
        }

        val compactStatusLabel = when {
            !isFasting -> "COMIENDO"
            goalReached -> "COMPLETADO"
            else -> "AYUNANDO"
        }

        val goalBadge = when {
            !isFasting -> "Objetivo ${goalHours}h"
            goalReached -> "Meta ${goalHours}h · ✓"
            else -> "Meta ${goalHours}h · ${percentInt}%"
        }

        val compactGoalBadge = when {
            !isFasting -> "${goalHours}h"
            goalReached -> "✓ ${goalHours}h"
            else -> "${goalHours}h"
        }

        val secondaryMeta = when {
            !isFasting -> "Desde ${TimeFormatters.formatTimeOnly(session.startTimeMillis, zoneId)}"
            goalReached -> {
                val overtimeMillis = (elapsedMillis - goalMillis).coerceAtLeast(0L)
                if (overtimeMillis >= 60_000L) {
                    "+${TimeFormatters.formatDurationHoursMinutes(overtimeMillis)}"
                } else {
                    "Objetivo logrado"
                }
            }
            else -> "Fin ${TimeFormatters.formatTimeOnly(session.startTimeMillis + goalMillis, zoneId)}"
        }

        val phaseLabel = when {
            !isFasting -> "Sin ayuno activo"
            currentPhase != null -> "Fase · ${currentPhase.title}"
            else -> "Ayuno en curso"
        }

        val compactPhaseLabel = when {
            !isFasting -> "Ventana de comida"
            currentPhase != null -> currentPhase.title
            else -> "Ayuno en curso"
        }

        val phaseSubtitle = when {
            !isFasting -> "Pulsa para iniciar tu próximo ayuno de ${goalHours}h"
            currentPhase != null && currentPhase.subtitle.isNotBlank() -> currentPhase.subtitle
            else -> "Sigue hidratándote con agua o infusiones sin calorías"
        }

        val nextPhaseLabel = when {
            !isFasting -> ""
            nextPhase != null -> "Sig. ${nextPhase.startHour}h"
            else -> "Fase máxima"
        }

        val nextBoundaryTriggerMillis = if (isFasting) {
            val candidates = buildList {
                val goalTrigger = session.startTimeMillis + goalMillis
                if (goalTrigger > nowMillis) add(goalTrigger)
                phases.forEach { phase ->
                    if (phase.startHour > 0) {
                        val phaseTrigger = session.startTimeMillis + phase.startHour * 3_600_000L
                        if (phaseTrigger > nowMillis) add(phaseTrigger)
                    }
                }
            }
            candidates.minOrNull()
        } else {
            null
        }

        val isDark = when (settings.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemDark
        }

        val accentColorArgb = resolveAccentColorArgb(
            isFasting = isFasting,
            isDark = isDark,
            settings = settings,
            currentPhase = currentPhase
        )

        val palette = FastingWidgetPalette(
            isDark = isDark,
            accentColorArgb = accentColorArgb,
            primaryTextArgb = if (isDark) DARK_PRIMARY_TEXT else LIGHT_PRIMARY_TEXT,
            secondaryTextArgb = if (isDark) DARK_SECONDARY_TEXT else LIGHT_SECONDARY_TEXT,
            progressTrackArgb = if (isDark) DARK_PROGRESS_TRACK else LIGHT_PROGRESS_TRACK
        )

        return FastingWidgetSnapshot(
            isFasting = isFasting,
            goalReached = goalReached,
            statusLabel = statusLabel,
            compactStatusLabel = compactStatusLabel,
            goalBadge = goalBadge,
            compactGoalBadge = compactGoalBadge,
            secondaryMeta = secondaryMeta,
            phaseLabel = phaseLabel,
            compactPhaseLabel = compactPhaseLabel,
            phaseSubtitle = phaseSubtitle,
            nextPhaseLabel = nextPhaseLabel,
            progressThousandths = progressThousandths,
            elapsedMillis = elapsedMillis,
            nextBoundaryTriggerMillis = nextBoundaryTriggerMillis,
            palette = palette
        )
    }

    private fun resolveAccentColorArgb(
        isFasting: Boolean,
        isDark: Boolean,
        settings: AppSettings,
        currentPhase: MetabolicPhase?
    ): Int {
        if (!isFasting) {
            return if (isDark) EATING_ACCENT_DARK else EATING_ACCENT_LIGHT
        }
        val rawHex = when (settings.fastingRingColorMode) {
            FastingRingColorMode.PHASE -> currentPhase?.colorHex ?: settings.accentPalette.previewColorHex
            FastingRingColorMode.THEME -> settings.accentPalette.previewColorHex
            FastingRingColorMode.CUSTOM -> settings.customFastingRingColorHex
        }
        return (rawHex or 0xFF000000L).toInt()
    }
}
