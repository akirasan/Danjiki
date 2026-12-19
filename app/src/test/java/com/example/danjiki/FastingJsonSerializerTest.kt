package com.example.danjiki

import com.example.danjiki.data.FastingJsonSerializer
import org.junit.Assert.assertEquals
import org.junit.Test

class FastingJsonSerializerTest {

    @Test
    fun parsePlanGoalHours_extractsHoursFromPlanStringsAndFallsBackToDefault() {
        assertEquals(20, FastingJsonSerializer.parsePlanGoalHours("20:4", defaultGoalHours = 16))
        assertEquals(16, FastingJsonSerializer.parsePlanGoalHours("16:8", defaultGoalHours = 18))
        assertEquals(24, FastingJsonSerializer.parsePlanGoalHours("24h", defaultGoalHours = 16))
        assertEquals(36, FastingJsonSerializer.parsePlanGoalHours("36", defaultGoalHours = 16))
        assertEquals(16, FastingJsonSerializer.parsePlanGoalHours("", defaultGoalHours = 16))
        assertEquals(16, FastingJsonSerializer.parsePlanGoalHours("   ", defaultGoalHours = 16))
        assertEquals(16, FastingJsonSerializer.parsePlanGoalHours(null, defaultGoalHours = 16))
        assertEquals(16, FastingJsonSerializer.parsePlanGoalHours("custom", defaultGoalHours = 16))
    }

    @Test
    fun formatPlan_formatsStandardAndExtendedFasts() {
        assertEquals("20:4", FastingJsonSerializer.formatPlan(20))
        assertEquals("16:8", FastingJsonSerializer.formatPlan(16))
        assertEquals("24h", FastingJsonSerializer.formatPlan(24))
        assertEquals("48h", FastingJsonSerializer.formatPlan(48))
    }
}
