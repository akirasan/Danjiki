package com.example.danjiki.util

import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.DailyWeekProgress
import com.example.danjiki.model.FastingRecord
import com.example.danjiki.model.FastingStats
import com.example.danjiki.model.HistoryMonthGroup
import com.example.danjiki.model.HistoryYearGroup
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.WeeklyGoalStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToLong

object TimeFormatters {
    private val localeEs = Locale.forLanguageTag("es-ES")
    private val dateTimeShortFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", localeEs)
    private val timeOnlyFormatter = DateTimeFormatter.ofPattern("HH:mm", localeEs)
    private val dateHeaderFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", localeEs)
    private val dayMonthShortFormatter = DateTimeFormatter.ofPattern("d MMM", localeEs)
    private val dayOfWeekShortDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", localeEs)
    private val monthNameFormatter = DateTimeFormatter.ofPattern("MMMM", localeEs)

    fun formatDurationHMS(durationMillis: Long): String {
        val totalSeconds = (durationMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDurationHoursMinutes(durationMillis: Long): String {
        val totalMinutes = (durationMillis / 60_000L).coerceAtLeast(0L)
        return formatTotalMinutes(totalMinutes)
    }

    fun formatHoursMinutes(hours: Double): String {
        val totalMinutes = (hours.coerceAtLeast(0.0) * 60.0).roundToLong()
        return formatTotalMinutes(totalMinutes)
    }

    private fun formatTotalMinutes(totalMinutes: Long): String {
        val safeMinutes = totalMinutes.coerceAtLeast(0L)
        val hours = safeMinutes / 60L
        val minutes = safeMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h${String.format(Locale.US, "%02d", minutes)}m"
            hours > 0L -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatDateTimeShort(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        val today = LocalDate.now(zoneId)
        return when (zdt.toLocalDate()) {
            today -> "Hoy, ${zdt.format(timeOnlyFormatter)}"
            today.minusDays(1) -> "Ayer, ${zdt.format(timeOnlyFormatter)}"
            today.plusDays(1) -> "Mañana, ${zdt.format(timeOnlyFormatter)}"
            else -> zdt.format(dateTimeShortFormatter)
        }
    }

    fun formatDateHeader(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .format(dateHeaderFormatter)
            .replaceFirstChar { it.titlecase(localeEs) }
    }

    fun formatDayMonthShort(date: LocalDate): String {
        return date.format(dayMonthShortFormatter)
    }

    fun formatDayOfWeekAndDate(date: LocalDate): String {
        return date.format(dayOfWeekShortDateFormatter)
            .replaceFirstChar { it.titlecase(localeEs) }
    }

    fun formatMonthName(yearMonth: YearMonth): String {
        return yearMonth.atDay(1)
            .format(monthNameFormatter)
            .replaceFirstChar { it.titlecase(localeEs) }
    }

    fun formatTimeOnly(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(timeOnlyFormatter)
    }

    fun findCurrentPhase(elapsedMillis: Long, phases: List<MetabolicPhase>): MetabolicPhase? {
        if (phases.isEmpty()) return null
        val sorted = phases.sortedBy { it.startHour }
        val elapsedHours = elapsedMillis / 3_600_000.0
        return sorted.lastOrNull { elapsedHours >= it.startHour } ?: sorted.first()
    }

    fun findNextPhase(elapsedMillis: Long, phases: List<MetabolicPhase>): MetabolicPhase? {
        if (phases.isEmpty()) return null
        val sorted = phases.sortedBy { it.startHour }
        val elapsedHours = elapsedMillis / 3_600_000.0
        return sorted.firstOrNull { it.startHour > elapsedHours }
    }

    fun computeStats(records: List<FastingRecord>, zoneId: ZoneId = ZoneId.systemDefault()): FastingStats {
        if (records.isEmpty()) return FastingStats()
        val totalFasts = records.size
        val completedGoals = records.count { it.goalReached }
        val totalHours = records.sumOf { it.durationHours }
        val averageHours = totalHours / totalFasts
        val longestHours = records.maxOf { it.durationHours }

        // Streak: consecutive calendar days (including today or yesterday) with at least one recorded fast
        val fastDates = records
            .map { Instant.ofEpochMilli(it.endTimeMillis).atZone(zoneId).toLocalDate() }
            .distinct()
            .sortedDescending()

        var streak = 0
        if (fastDates.isNotEmpty()) {
            val today = LocalDate.now(zoneId)
            val mostRecent = fastDates.first()
            if (mostRecent == today || mostRecent == today.minusDays(1)) {
                var expectedDate = mostRecent
                for (date in fastDates) {
                    if (date == expectedDate) {
                        streak++
                        expectedDate = expectedDate.minusDays(1)
                    } else {
                        break
                    }
                }
            }
        }

        return FastingStats(
            totalFasts = totalFasts,
            completedGoals = completedGoals,
            totalFastingHours = totalHours,
            averageFastingHours = averageHours,
            longestFastingHours = longestHours,
            currentStreak = streak
        )
    }

    fun computeCurrentWeekProgress(
        records: List<FastingRecord>,
        activeSession: ActiveSession? = null,
        defaultGoalHours: Int = 16,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DailyWeekProgress> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        val rawIntervals = mutableListOf<Pair<Long, Long>>()
        records.forEach { record ->
            if (record.endTimeMillis > record.startTimeMillis) {
                rawIntervals.add(record.startTimeMillis to record.endTimeMillis)
            }
        }
        if (activeSession != null &&
            activeSession.mode == SessionMode.FASTING &&
            nowMillis > activeSession.startTimeMillis
        ) {
            rawIntervals.add(activeSession.startTimeMillis to nowMillis)
        }
        val mergedFastingIntervals = mergeIntervals(rawIntervals)

        val earliestRecordStart = records.minOfOrNull { it.startTimeMillis }
        val earliestActivityMillis = when {
            earliestRecordStart != null && activeSession != null ->
                minOf(earliestRecordStart, activeSession.startTimeMillis)
            earliestRecordStart != null -> earliestRecordStart
            activeSession != null -> activeSession.startTimeMillis
            else -> null
        }

        val recordsByEndDate = records.groupBy { record ->
            Instant.ofEpochMilli(record.endTimeMillis).atZone(zoneId).toLocalDate()
        }

        val activeFastGoalReached = activeSession != null &&
            activeSession.mode == SessionMode.FASTING &&
            (nowMillis - activeSession.startTimeMillis) >= activeSession.goalHours * 3_600_000L

        val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")

        return (0L..6L).map { offset ->
            val date = monday.plusDays(offset)
            val isToday = date == today
            val isFuture = date.isAfter(today)
            val dayStartMillis = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dayEndMillis = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

            if (isFuture) {
                DailyWeekProgress(
                    date = date,
                    dayLabel = dayLabels[offset.toInt()],
                    fastingHours = 0.0,
                    eatingHours = 0.0,
                    goalStatus = WeeklyGoalStatus.NONE,
                    isToday = false,
                    hasData = false
                )
            } else {
                val effectiveEndMillis = minOf(dayEndMillis, nowMillis)
                val fastingMillis = overlapDurationMillis(
                    intervals = mergedFastingIntervals,
                    windowStart = dayStartMillis,
                    windowEnd = effectiveEndMillis
                )
                val effectiveStartMillis = if (earliestActivityMillis != null) {
                    maxOf(dayStartMillis, earliestActivityMillis)
                } else {
                    effectiveEndMillis
                }
                val trackedMillis = (effectiveEndMillis - effectiveStartMillis).coerceAtLeast(0L)
                val hasActivity = fastingMillis > 0L || trackedMillis >= 60_000L
                val eatingMillis = if (hasActivity) {
                    (trackedMillis - fastingMillis).coerceAtLeast(0L)
                } else {
                    0L
                }

                val fastingHours = fastingMillis / 3_600_000.0
                val eatingHours = eatingMillis / 3_600_000.0
                val dayRecords = recordsByEndDate[date].orEmpty()

                val goalStatus = when {
                    dayRecords.any { it.goalReached } ||
                        (isToday && activeFastGoalReached) ||
                        fastingHours >= defaultGoalHours.toDouble() -> WeeklyGoalStatus.MET
                    dayRecords.isNotEmpty() -> WeeklyGoalStatus.MISSED
                    isToday && (hasActivity || activeSession?.mode == SessionMode.FASTING) ->
                        WeeklyGoalStatus.IN_PROGRESS
                    hasActivity -> WeeklyGoalStatus.MISSED
                    else -> WeeklyGoalStatus.NONE
                }

                DailyWeekProgress(
                    date = date,
                    dayLabel = dayLabels[offset.toInt()],
                    fastingHours = fastingHours,
                    eatingHours = eatingHours,
                    goalStatus = goalStatus,
                    isToday = isToday,
                    hasData = hasActivity
                )
            }
        }
    }

    fun groupRecordsByYearAndMonth(
        records: List<FastingRecord>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<HistoryYearGroup> {
        if (records.isEmpty()) return emptyList()

        val sortedRecords = records.sortedByDescending { it.startTimeMillis }
        return sortedRecords
            .groupBy { record ->
                Instant.ofEpochMilli(record.startTimeMillis).atZone(zoneId).year
            }
            .entries
            .sortedByDescending { it.key }
            .map { (year, yearRecords) ->
                val months = yearRecords
                    .groupBy { record ->
                        YearMonth.from(Instant.ofEpochMilli(record.startTimeMillis).atZone(zoneId))
                    }
                    .entries
                    .sortedByDescending { it.key }
                    .map { (yearMonth, monthRecords) ->
                        HistoryMonthGroup(
                            yearMonth = yearMonth,
                            monthLabel = formatMonthName(yearMonth),
                            records = monthRecords,
                            completedGoals = monthRecords.count { it.goalReached },
                            totalFastingHours = monthRecords.sumOf { it.durationHours }
                        )
                    }
                val totalHours = yearRecords.sumOf { it.durationHours }
                HistoryYearGroup(
                    year = year,
                    months = months,
                    totalFasts = yearRecords.size,
                    completedGoals = yearRecords.count { it.goalReached },
                    averageFastingHours = if (yearRecords.isNotEmpty()) totalHours / yearRecords.size else 0.0
                )
            }
    }

    private fun mergeIntervals(intervals: List<Pair<Long, Long>>): List<Pair<Long, Long>> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedBy { it.first }
        val merged = mutableListOf(sorted.first())
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            val last = merged.last()
            if (current.first <= last.second) {
                merged[merged.lastIndex] = last.first to maxOf(last.second, current.second)
            } else {
                merged.add(current)
            }
        }
        return merged
    }

    private fun overlapDurationMillis(
        intervals: List<Pair<Long, Long>>,
        windowStart: Long,
        windowEnd: Long
    ): Long {
        if (windowEnd <= windowStart) return 0L
        var total = 0L
        for ((start, end) in intervals) {
            val overlapStart = maxOf(start, windowStart)
            val overlapEnd = minOf(end, windowEnd)
            if (overlapEnd > overlapStart) {
                total += overlapEnd - overlapStart
            }
        }
        return total
    }
}
