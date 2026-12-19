package com.example.danjiki

import com.example.danjiki.model.AccentPalette
import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.DefaultMetabolicPhases
import com.example.danjiki.model.FastingRingColorMode
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.ThemeMode
import com.example.danjiki.widget.FastingWidgetStateCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class FastingWidgetStateCalculatorTest {

    private val zoneUtc = ZoneId.of("UTC")

    @Test
    fun `fasting in progress computes phase, progress, and next boundary`() {
        val start = ZonedDateTime.of(2026, 12, 19, 20, 0, 0, 0, zoneUtc).toInstant().toEpochMilli()
        val now = start + 13L * 3_600_000L // 13h elapsed (Quema de grasas: 12h..16h)
        val session = ActiveSession(mode = SessionMode.FASTING, startTimeMillis = start, goalHours = 16)

        val snapshot = FastingWidgetStateCalculator.compute(
            session = session,
            settings = AppSettings(themeMode = ThemeMode.DARK),
            phases = DefaultMetabolicPhases.phases,
            nowMillis = now,
            isSystemDark = false,
            zoneId = zoneUtc
        )

        assertTrue(snapshot.isFasting)
        assertFalse(snapshot.goalReached)
        assertEquals("AYUNANDO", snapshot.statusLabel)
        assertEquals("Meta 16h · 81%", snapshot.goalBadge)
        assertEquals("Fase · Quema de grasas", snapshot.phaseLabel)
        assertEquals("Quema de grasas", snapshot.compactPhaseLabel)
        assertEquals("Sig. 16h", snapshot.nextPhaseLabel)
        assertEquals("Fin 12:00", snapshot.secondaryMeta)
        assertEquals(813, snapshot.progressThousandths)
        assertEquals(start + 16L * 3_600_000L, snapshot.nextBoundaryTriggerMillis)
        assertTrue(snapshot.palette.isDark)
        assertEquals(0xFFFFA726.toInt(), snapshot.palette.accentColorArgb)
    }

    @Test
    fun `fasting past goal marks goal reached and formats overtime`() {
        val start = ZonedDateTime.of(2026, 12, 19, 8, 0, 0, 0, zoneUtc).toInstant().toEpochMilli()
        val now = start + 17L * 3_600_000L + 30L * 60_000L // 17h30m elapsed for 16h goal
        val session = ActiveSession(mode = SessionMode.FASTING, startTimeMillis = start, goalHours = 16)

        val snapshot = FastingWidgetStateCalculator.compute(
            session = session,
            settings = AppSettings(
                themeMode = ThemeMode.LIGHT,
                fastingRingColorMode = FastingRingColorMode.CUSTOM,
                customFastingRingColorHex = 0xFF123456L
            ),
            phases = DefaultMetabolicPhases.phases,
            nowMillis = now,
            isSystemDark = true,
            zoneId = zoneUtc
        )

        assertTrue(snapshot.isFasting)
        assertTrue(snapshot.goalReached)
        assertEquals("META CUMPLIDA", snapshot.statusLabel)
        assertEquals("Meta 16h · ✓", snapshot.goalBadge)
        assertEquals("+1h30m", snapshot.secondaryMeta)
        assertEquals("Fase · Cetosis metabólica", snapshot.phaseLabel)
        assertEquals("Sig. 24h", snapshot.nextPhaseLabel)
        assertEquals(1000, snapshot.progressThousandths)
        assertEquals(start + 24L * 3_600_000L, snapshot.nextBoundaryTriggerMillis)
        assertFalse(snapshot.palette.isDark)
        assertEquals(0xFF123456.toInt(), snapshot.palette.accentColorArgb)
    }

    @Test
    fun `eating mode shows eating window state and no boundary alarm`() {
        val start = ZonedDateTime.of(2026, 12, 19, 13, 15, 0, 0, zoneUtc).toInstant().toEpochMilli()
        val now = start + 2L * 3_600_000L
        val session = ActiveSession(mode = SessionMode.EATING, startTimeMillis = start, goalHours = 16)

        val snapshot = FastingWidgetStateCalculator.compute(
            session = session,
            settings = AppSettings(
                themeMode = ThemeMode.SYSTEM,
                accentPalette = AccentPalette.AMBER
            ),
            phases = DefaultMetabolicPhases.phases,
            nowMillis = now,
            isSystemDark = true,
            zoneId = zoneUtc
        )

        assertFalse(snapshot.isFasting)
        assertFalse(snapshot.goalReached)
        assertEquals("VENTANA DE COMIDA", snapshot.statusLabel)
        assertEquals("COMIENDO", snapshot.compactStatusLabel)
        assertEquals("Sin ayuno activo", snapshot.phaseLabel)
        assertEquals("Desde 13:15", snapshot.secondaryMeta)
        assertEquals("", snapshot.nextPhaseLabel)
        assertNull(snapshot.nextBoundaryTriggerMillis)
        assertTrue(snapshot.palette.isDark)
    }
}
