package com.example.danjiki.model

import java.time.LocalDate
import java.time.YearMonth

enum class SessionMode {
    FASTING,
    EATING
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AccentPalette(val displayName: String, val previewColorHex: Long) {
    EMERALD("Esmeralda", 0xFF00897B),
    AMBER("Ámbar", 0xFFE65100),
    INDIGO("Índigo", 0xFF3949AB),
    CORAL("Coral", 0xFFD81B60),
    OCEAN("Océano", 0xFF0277BD),
    DYNAMIC("Material You", 0xFF6750A4)
}

enum class FastingRingColorMode {
    PHASE,
    THEME,
    CUSTOM
}

enum class FastingRingStyle(
    val displayName: String,
    val description: String
) {
    ASCII_DOTS("Trama ASCII", "Puntos con degradado por densidad"),
    STIPPLE_HALO("Halo punteado", "Trazo limpio con sombra punteada"),
    ZEN_FADE("Trazado Zen", "Degradado tonal con relieve sutil"),
    DUAL_FILAMENT("Filamento doble", "Trazo fino con aro capilar interior")
}

enum class WeeklyGoalStatus {
    MET,
    MISSED,
    IN_PROGRESS,
    NONE
}

data class DailyWeekProgress(
    val date: LocalDate,
    val dayLabel: String,
    val fastingHours: Double,
    val eatingHours: Double,
    val goalStatus: WeeklyGoalStatus,
    val isToday: Boolean,
    val hasData: Boolean
)

data class HistoryMonthGroup(
    val yearMonth: YearMonth,
    val monthLabel: String,
    val records: List<FastingRecord>,
    val completedGoals: Int,
    val totalFastingHours: Double
)

data class HistoryYearGroup(
    val year: Int,
    val months: List<HistoryMonthGroup>,
    val totalFasts: Int,
    val completedGoals: Int,
    val averageFastingHours: Double
)

data class ActiveSession(
    val mode: SessionMode = SessionMode.EATING,
    val startTimeMillis: Long = System.currentTimeMillis(),
    val goalHours: Int = 16
)

data class FastingRecord(
    val id: Long = 0L,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val goalHours: Int,
    val note: String = ""
) {
    val durationMillis: Long
        get() = (endTimeMillis - startTimeMillis).coerceAtLeast(0L)

    val durationHours: Double
        get() = durationMillis / 3_600_000.0

    val goalReached: Boolean
        get() = durationMillis >= goalHours * 3_600_000L
}

data class MetabolicPhase(
    val id: String,
    val startHour: Int,
    val title: String,
    val subtitle: String,
    val description: String,
    val colorHex: Long
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val fastingRingColorMode: FastingRingColorMode = FastingRingColorMode.PHASE,
    val customFastingRingColorHex: Long = DEFAULT_CUSTOM_RING_COLOR_HEX,
    val fastingRingStyle: FastingRingStyle = FastingRingStyle.ZEN_FADE,
    val defaultGoalHours: Int = 16,
    val notifyGoalReached: Boolean = true,
    val notifyPhaseChanges: Boolean = true
) {
    companion object {
        const val DEFAULT_CUSTOM_RING_COLOR_HEX: Long = 0xFF00897BL
    }
}

data class FastingStats(
    val totalFasts: Int = 0,
    val completedGoals: Int = 0,
    val totalFastingHours: Double = 0.0,
    val averageFastingHours: Double = 0.0,
    val longestFastingHours: Double = 0.0,
    val currentStreak: Int = 0
)

object DefaultMetabolicPhases {
    val phases: List<MetabolicPhase> = listOf(
        MetabolicPhase(
            id = "digestion",
            startHour = 0,
            title = "Digestión y absorción",
            subtitle = "Azúcar en sangre en aumento",
            description = "Tu cuerpo digiere y absorbe los nutrientes de la última comida. La insulina sube para transportar la glucosa a las células y almacenar glucógeno.",
            colorHex = 0xFF42A5F5
        ),
        MetabolicPhase(
            id = "insulin_drop",
            startHour = 4,
            title = "Descenso de insulina",
            subtitle = "Uso de glucógeno hepático",
            description = "El azúcar en sangre vuelve a niveles basales y la insulina baja. El organismo comienza a movilizar las reservas de glucógeno almacenadas en el hígado.",
            colorHex = 0xFF26A69A
        ),
        MetabolicPhase(
            id = "fat_burning",
            startHour = 12,
            title = "Quema de grasas",
            subtitle = "Transición metabólica",
            description = "Las reservas de glucógeno disminuyen notablemente y el cuerpo incrementa la lipólisis, liberando ácidos grasos para usarlos como fuente principal de energía.",
            colorHex = 0xFFFFA726
        ),
        MetabolicPhase(
            id = "ketosis",
            startHour = 16,
            title = "Cetosis metabólica",
            subtitle = "Producción activa de cetonas",
            description = "El hígado convierte ácidos grasos en cuerpos cetónicos que alimentan el cerebro y los músculos de forma estable, favoreciendo la claridad mental.",
            colorHex = 0xFFEF5350
        ),
        MetabolicPhase(
            id = "autophagy",
            startHour = 24,
            title = "Autofagia celular",
            subtitle = "Reciclaje y limpieza celular",
            description = "Se activa intensamente el proceso de autofagia: las células reciclan proteínas envejecidas y orgánulos dañados mientras aumenta la hormona del crecimiento.",
            colorHex = 0xFFAB47BC
        ),
        MetabolicPhase(
            id = "renewal",
            startHour = 48,
            title = "Renovación profunda",
            subtitle = "Regeneración inmunitaria",
            description = "Aumenta la sensibilidad a la insulina y la regeneración de células inmunitarias. Recuerda hidratarte bien con agua y electrolitos en ayunos prolongados.",
            colorHex = 0xFF5C6BC0
        )
    )
}
