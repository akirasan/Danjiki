package com.example.danjiki.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.danjiki.data.FastingRepository
import com.example.danjiki.model.AccentPalette
import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.FastingRecord
import com.example.danjiki.model.FastingRingColorMode
import com.example.danjiki.model.FastingRingStyle
import com.example.danjiki.model.FastingStats
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.ThemeMode
import com.example.danjiki.notifications.FastingNotificationHelper
import com.example.danjiki.util.TimeFormatters
import com.example.danjiki.widget.FastingWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FastingUiState(
    val activeSession: ActiveSession = ActiveSession(),
    val nowMillis: Long = System.currentTimeMillis(),
    val history: List<FastingRecord> = emptyList(),
    val stats: FastingStats = FastingStats(),
    val phases: List<MetabolicPhase> = emptyList(),
    val settings: AppSettings = AppSettings()
) {
    val elapsedMillis: Long
        get() = (nowMillis - activeSession.startTimeMillis).coerceAtLeast(0L)

    val goalMillis: Long
        get() = activeSession.goalHours * 3_600_000L

    val progressFraction: Float
        get() = if (goalMillis > 0L) {
            (elapsedMillis.toDouble() / goalMillis.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

    val goalReached: Boolean
        get() = activeSession.mode == SessionMode.FASTING && elapsedMillis >= goalMillis

    val estimatedEndTimeMillis: Long
        get() = activeSession.startTimeMillis + goalMillis

    val currentPhase: MetabolicPhase?
        get() = if (activeSession.mode == SessionMode.FASTING) {
            TimeFormatters.findCurrentPhase(elapsedMillis, phases)
        } else {
            null
        }

    val nextPhase: MetabolicPhase?
        get() = if (activeSession.mode == SessionMode.FASTING) {
            TimeFormatters.findNextPhase(elapsedMillis, phases)
        } else {
            null
        }
}

class FastingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FastingRepository(application)
    private val nowMillisFlow = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<FastingUiState> = combine(
        repository.activeSession,
        nowMillisFlow,
        repository.history,
        repository.phases,
        repository.settings
    ) { session, now, history, phases, settings ->
        FastingUiState(
            activeSession = session,
            nowMillis = now,
            history = history,
            stats = TimeFormatters.computeStats(history),
            phases = phases,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FastingUiState(
            activeSession = repository.activeSession.value,
            nowMillis = nowMillisFlow.value,
            history = repository.history.value,
            stats = TimeFormatters.computeStats(repository.history.value),
            phases = repository.phases.value,
            settings = repository.settings.value
        )
    )

    init {
        FastingNotificationHelper.ensureChannels(getApplication())
        viewModelScope.launch {
            repository.loadHistory()
        }
        viewModelScope.launch {
            while (isActive) {
                nowMillisFlow.value = System.currentTimeMillis()
                delay(1_000L)
            }
        }
        syncAlarms()
        FastingWidgetUpdater.updateAll(getApplication())
    }

    fun startFast(startTimeMillis: Long = System.currentTimeMillis(), goalHours: Int? = null) {
        val now = System.currentTimeMillis()
        val safeStart = startTimeMillis.coerceAtMost(now)
        val targetGoal = (goalHours ?: repository.settings.value.defaultGoalHours).coerceIn(1, 168)
        val newSession = ActiveSession(
            mode = SessionMode.FASTING,
            startTimeMillis = safeStart,
            goalHours = targetGoal
        )
        repository.saveActiveSession(newSession)
        nowMillisFlow.value = now
        syncAlarms()
    }

    fun finishFast(
        startTimeMillis: Long = repository.activeSession.value.startTimeMillis,
        endTimeMillis: Long = System.currentTimeMillis(),
        note: String = "",
        saveToHistory: Boolean = true
    ) {
        val current = repository.activeSession.value
        val now = System.currentTimeMillis()
        val safeStart = startTimeMillis.coerceAtMost(now)
        val safeEnd = endTimeMillis.coerceAtMost(now).coerceAtLeast(safeStart)

        if (saveToHistory && current.mode == SessionMode.FASTING && safeEnd > safeStart) {
            val record = FastingRecord(
                startTimeMillis = safeStart,
                endTimeMillis = safeEnd,
                goalHours = current.goalHours,
                note = note.trim()
            )
            viewModelScope.launch {
                repository.insertRecord(record)
            }
        }

        val eatingSession = ActiveSession(
            mode = SessionMode.EATING,
            startTimeMillis = safeEnd,
            goalHours = current.goalHours
        )
        repository.saveActiveSession(eatingSession)
        nowMillisFlow.value = now
        syncAlarms()
    }

    fun updateActiveStartTime(newStartTimeMillis: Long) {
        val now = System.currentTimeMillis()
        val safeStart = newStartTimeMillis.coerceAtMost(now)
        val updated = repository.activeSession.value.copy(startTimeMillis = safeStart)
        repository.saveActiveSession(updated)
        nowMillisFlow.value = now
        syncAlarms()
    }

    fun updateGoalHours(goalHours: Int) {
        val clamped = goalHours.coerceIn(1, 168)
        val updatedSession = repository.activeSession.value.copy(goalHours = clamped)
        val updatedSettings = repository.settings.value.copy(defaultGoalHours = clamped)
        repository.saveActiveSession(updatedSession)
        repository.saveSettings(updatedSettings)
        syncAlarms()
    }

    fun addManualRecord(
        startTimeMillis: Long,
        endTimeMillis: Long,
        goalHours: Int,
        note: String
    ) {
        if (endTimeMillis <= startTimeMillis) return
        viewModelScope.launch {
            repository.insertRecord(
                FastingRecord(
                    startTimeMillis = startTimeMillis,
                    endTimeMillis = endTimeMillis,
                    goalHours = goalHours.coerceIn(1, 168),
                    note = note.trim()
                )
            )
        }
    }

    fun updateRecord(record: FastingRecord) {
        if (record.endTimeMillis <= record.startTimeMillis) return
        viewModelScope.launch {
            repository.updateRecord(record.copy(note = record.note.trim()))
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteRecord(id)
        }
    }

    fun importHistoryFromUri(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val message = runCatching {
                val jsonContent = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("No se pudo abrir el archivo")
                }
                val result = repository.importRecordsFromJson(jsonContent)
                when {
                    result.importedCount > 0 && result.skippedDuplicates > 0 -> {
                        val importedLabel = if (result.importedCount == 1) "1 ayuno" else "${result.importedCount} ayunos"
                        val dupLabel = if (result.skippedDuplicates == 1) "1 duplicado omitido" else "${result.skippedDuplicates} duplicados omitidos"
                        "Se importaron $importedLabel ($dupLabel)"
                    }
                    result.importedCount == 1 -> "Se importó 1 ayuno"
                    result.importedCount > 1 -> "Se importaron ${result.importedCount} ayunos"
                    result.skippedDuplicates > 0 -> {
                        val dupLabel = if (result.skippedDuplicates == 1) "1 duplicado omitido" else "${result.skippedDuplicates} duplicados omitidos"
                        "No hay ayunos nuevos ($dupLabel)"
                    }
                    else -> "No se encontraron ayunos válidos en el archivo JSON"
                }
            }.getOrElse {
                "Error al importar JSON: comprueba el formato del archivo"
            }
            onResult(message)
        }
    }

    fun exportHistoryToUri(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val message = runCatching {
                val (json, count) = repository.exportRecordsToJson()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver
                        .openOutputStream(uri)
                        ?.bufferedWriter(Charsets.UTF_8)
                        ?.use { it.write(json) }
                        ?: throw IllegalStateException("No se pudo escribir el archivo")
                }
                when (count) {
                    0 -> "Exportado archivo JSON vacío (sin ayunos registrados)"
                    1 -> "Se exportó 1 ayuno a JSON"
                    else -> "Se exportaron $count ayunos a JSON"
                }
            }.getOrElse {
                "Error al exportar JSON"
            }
            onResult(message)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        repository.saveSettings(repository.settings.value.copy(themeMode = mode))
    }

    fun updateAccentPalette(palette: AccentPalette) {
        repository.saveSettings(repository.settings.value.copy(accentPalette = palette))
    }

    fun updateFastingRingColorMode(mode: FastingRingColorMode) {
        repository.saveSettings(repository.settings.value.copy(fastingRingColorMode = mode))
    }

    fun updateCustomFastingRingColor(colorHex: Long) {
        repository.saveSettings(
            repository.settings.value.copy(
                fastingRingColorMode = FastingRingColorMode.CUSTOM,
                customFastingRingColorHex = colorHex or 0xFF000000L
            )
        )
    }

    fun updateFastingRingStyle(style: FastingRingStyle) {
        repository.saveSettings(repository.settings.value.copy(fastingRingStyle = style))
    }

    fun updateNotifyGoal(enabled: Boolean) {
        repository.saveSettings(repository.settings.value.copy(notifyGoalReached = enabled))
        syncAlarms()
    }

    fun updateNotifyPhases(enabled: Boolean) {
        repository.saveSettings(repository.settings.value.copy(notifyPhaseChanges = enabled))
        syncAlarms()
    }

    fun savePhase(phase: MetabolicPhase) {
        val current = repository.phases.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.id == phase.id }
        if (existingIndex >= 0) {
            current[existingIndex] = phase
        } else {
            current.add(phase)
        }
        repository.savePhases(current)
        syncAlarms()
    }

    fun deletePhase(phaseId: String) {
        val current = repository.phases.value
        if (current.size <= 1) return
        repository.savePhases(current.filterNot { it.id == phaseId })
        syncAlarms()
    }

    fun resetPhases() {
        repository.resetPhasesToDefaults()
        syncAlarms()
    }

    fun syncAlarms() {
        FastingNotificationHelper.rescheduleAlarms(
            context = getApplication(),
            session = repository.activeSession.value,
            settings = repository.settings.value,
            phases = repository.phases.value
        )
    }
}
