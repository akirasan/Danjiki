package com.example.danjiki

import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.DefaultMetabolicPhases
import com.example.danjiki.model.FastingRecord
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.WeeklyGoalStatus
import com.example.danjiki.util.TimeFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class TimeFormattersTest {

    @Test
    fun formatDurationHMS_formatsZeroAndMultiHourDurations() {
        assertEquals("00:00:00", TimeFormatters.formatDurationHMS(0L))
        assertEquals("00:00:00", TimeFormatters.formatDurationHMS(-5_000L))
        val millis = (16 * 3600 + 5 * 60 + 9) * 1000L
        assertEquals("16:05:09", TimeFormatters.formatDurationHMS(millis))
        val longFast = (52 * 3600 + 30 * 60 + 45) * 1000L
        assertEquals("52:30:45", TimeFormatters.formatDurationHMS(longFast))
    }

    @Test
    fun formatDurationHoursMinutes_formatsMinutesAndHours() {
        assertEquals("0m", TimeFormatters.formatDurationHoursMinutes(0L))
        assertEquals("45m", TimeFormatters.formatDurationHoursMinutes(45 * 60_000L))
        assertEquals("16h", TimeFormatters.formatDurationHoursMinutes(16 * 60 * 60_000L))
        assertEquals("16h05m", TimeFormatters.formatDurationHoursMinutes((16 * 60 + 5) * 60_000L))
        assertEquals("16h20m", TimeFormatters.formatDurationHoursMinutes((16 * 60 + 20) * 60_000L))
    }

    @Test
    fun formatHoursMinutes_convertsDecimalHoursToHoursAndMinutes() {
        assertEquals("0m", TimeFormatters.formatHoursMinutes(0.0))
        assertEquals("23h30m", TimeFormatters.formatHoursMinutes(23.5))
        assertEquals("16h", TimeFormatters.formatHoursMinutes(16.0))
        assertEquals("14h15m", TimeFormatters.formatHoursMinutes(14.25))
        assertEquals("30m", TimeFormatters.formatHoursMinutes(0.5))
    }

    @Test
    fun findCurrentAndNextPhase_tracksMetabolicCyclesAccurately() {
        val phases = DefaultMetabolicPhases.phases

        val at2h = TimeFormatters.findCurrentPhase(2 * 3_600_000L, phases)
        val nextAt2h = TimeFormatters.findNextPhase(2 * 3_600_000L, phases)
        assertEquals("digestion", at2h?.id)
        assertEquals("insulin_drop", nextAt2h?.id)

        val at16h = TimeFormatters.findCurrentPhase(16 * 3_600_000L, phases)
        val nextAt16h = TimeFormatters.findNextPhase(16 * 3_600_000L, phases)
        assertEquals("ketosis", at16h?.id)
        assertEquals("autophagy", nextAt16h?.id)

        val at50h = TimeFormatters.findCurrentPhase(50 * 3_600_000L, phases)
        val nextAt50h = TimeFormatters.findNextPhase(50 * 3_600_000L, phases)
        assertEquals("renewal", at50h?.id)
        assertNull(nextAt50h)
    }

    @Test
    fun computeStats_calculatesTotalsAveragesLongestAndStreak() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.now(zone)

        val endToday = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val endYesterday = today.minusDays(1).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val endThreeDaysAgo = today.minusDays(3).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val records = listOf(
            FastingRecord(1, endToday - 18 * 3_600_000L, endToday, goalHours = 16),
            FastingRecord(2, endYesterday - 14 * 3_600_000L, endYesterday, goalHours = 16),
            FastingRecord(3, endThreeDaysAgo - 22 * 3_600_000L, endThreeDaysAgo, goalHours = 16)
        )

        val stats = TimeFormatters.computeStats(records, zone)
        assertEquals(3, stats.totalFasts)
        assertEquals(2, stats.completedGoals)
        assertEquals(54.0, stats.totalFastingHours, 0.01)
        assertEquals(18.0, stats.averageFastingHours, 0.01)
        assertEquals(22.0, stats.longestFastingHours, 0.01)
        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun computeCurrentWeekProgress_splitsFastingEatingAndGoalStatusMondayToSunday() {
        val zone = ZoneId.of("UTC")
        // Wednesday 2026-12-09 18:00 UTC (Monday is 2026-12-07)
        val wednesday = LocalDate.of(2026, 12, 9)
        val nowMillis = wednesday.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val sundayNight = LocalDate.of(2026, 12, 6).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        val mondayNoon = LocalDate.of(2026, 12, 7).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val mondayNight = LocalDate.of(2026, 12, 7).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        val tuesdayTen = LocalDate.of(2026, 12, 8).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val tuesdayNight = LocalDate.of(2026, 12, 8).atTime(22, 0).atZone(zone).toInstant().toEpochMilli()

        val records = listOf(
            // Ends Monday: 16h (met) -> 12h on Mon
            FastingRecord(1, sundayNight, mondayNoon, goalHours = 16),
            // Starts Mon 20:00 (4h on Mon), ends Tue 10:00 (10h on Tue): 14h (missed)
            FastingRecord(2, mondayNight, tuesdayTen, goalHours = 16)
        )
        // Active fast since Tue 22:00 (2h on Tue) -> Wed 18:00 (18h on Wed, total 20h >= 16h met!)
        val activeSession = ActiveSession(
            mode = SessionMode.FASTING,
            startTimeMillis = tuesdayNight,
            goalHours = 16
        )

        val week = TimeFormatters.computeCurrentWeekProgress(
            records = records,
            activeSession = activeSession,
            defaultGoalHours = 16,
            nowMillis = nowMillis,
            zoneId = zone
        )

        assertEquals(7, week.size)
        assertEquals(listOf("L", "M", "X", "J", "V", "S", "D"), week.map { it.dayLabel })

        // Monday: 12h + 4h = 16h fasting, 8h eating, goal MET
        assertEquals(16.0, week[0].fastingHours, 0.01)
        assertEquals(8.0, week[0].eatingHours, 0.01)
        assertEquals(WeeklyGoalStatus.MET, week[0].goalStatus)
        assertTrue(week[0].hasData)

        // Tuesday: 10h + 2h = 12h fasting, 12h eating, goal MISSED
        assertEquals(12.0, week[1].fastingHours, 0.01)
        assertEquals(12.0, week[1].eatingHours, 0.01)
        assertEquals(WeeklyGoalStatus.MISSED, week[1].goalStatus)

        // Wednesday (today, 18h elapsed): 18h fasting, 0h eating, goal MET via active fast
        assertTrue(week[2].isToday)
        assertEquals(18.0, week[2].fastingHours, 0.01)
        assertEquals(0.0, week[2].eatingHours, 0.01)
        assertEquals(WeeklyGoalStatus.MET, week[2].goalStatus)

        // Thursday..Sunday (future): no data
        for (i in 3..6) {
            assertFalse(week[i].hasData)
            assertEquals(WeeklyGoalStatus.NONE, week[i].goalStatus)
            assertEquals(0.0, week[i].fastingHours, 0.01)
            assertEquals(0.0, week[i].eatingHours, 0.01)
        }
    }

    @Test
    fun groupRecordsByYearAndMonth_groupsDescendingWithAccurateSummaries() {
        val zone = ZoneId.of("UTC")
        fun epoch(year: Int, month: Int, day: Int, hour: Int): Long =
            LocalDate.of(year, month, day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

        val r1 = FastingRecord(1, epoch(2025, 11, 5, 20), epoch(2025, 11, 6, 12), goalHours = 16) // 16h met
        val r2 = FastingRecord(2, epoch(2026, 11, 10, 20), epoch(2026, 11, 11, 10), goalHours = 16) // 14h missed
        val r3 = FastingRecord(3, epoch(2026, 12, 1, 20), epoch(2026, 12, 2, 14), goalHours = 16) // 18h met
        val r4 = FastingRecord(4, epoch(2026, 12, 5, 20), epoch(2026, 12, 6, 12), goalHours = 16) // 16h met

        val groups = TimeFormatters.groupRecordsByYearAndMonth(listOf(r1, r2, r3, r4), zone)

        assertEquals(2, groups.size)
        assertEquals(2026, groups[0].year)
        assertEquals(3, groups[0].totalFasts)
        assertEquals(2, groups[0].completedGoals)
        assertEquals(16.0, groups[0].averageFastingHours, 0.01)

        assertEquals(2, groups[0].months.size)
        assertEquals(YearMonth.of(2026, 12), groups[0].months[0].yearMonth)
        assertEquals(listOf(4L, 3L), groups[0].months[0].records.map { it.id })
        assertEquals(2, groups[0].months[0].completedGoals)
        assertEquals(34.0, groups[0].months[0].totalFastingHours, 0.01)

        assertEquals(YearMonth.of(2026, 11), groups[0].months[1].yearMonth)
        assertEquals(listOf(2L), groups[0].months[1].records.map { it.id })
        assertEquals(0, groups[0].months[1].completedGoals)

        assertEquals(2025, groups[1].year)
        assertEquals(1, groups[1].totalFasts)
        assertEquals(1, groups[1].completedGoals)
    }
}
