package com.example.danjiki.data

import android.content.Context
import android.content.SharedPreferences
import com.example.danjiki.model.AccentPalette
import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.DefaultMetabolicPhases
import com.example.danjiki.model.FastingRecord
import com.example.danjiki.model.FastingRingColorMode
import com.example.danjiki.model.FastingRingColorMode.PHASE
import com.example.danjiki.model.FastingRingStyle
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.ThemeMode
import com.example.danjiki.widget.FastingWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class FastingRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dbHelper = FastingDatabaseHelper(appContext)

    private val _activeSession = MutableStateFlow(loadActiveSession())
    val activeSession: StateFlow<ActiveSession> = _activeSession.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _phases = MutableStateFlow(loadPhases())
    val phases: StateFlow<List<MetabolicPhase>> = _phases.asStateFlow()

    private val _history = MutableStateFlow<List<FastingRecord>>(emptyList())
    val history: StateFlow<List<FastingRecord>> = _history.asStateFlow()

    suspend fun loadHistory() {
        val loaded = withContext(Dispatchers.IO) {
            dbHelper.getAllRecords()
        }
        _history.value = loaded
    }

    fun getCurrentSessionSync(): ActiveSession = loadActiveSession()
    fun getCurrentSettingsSync(): AppSettings = loadSettings()
    fun getCurrentPhasesSync(): List<MetabolicPhase> = loadPhases()

    fun saveActiveSession(session: ActiveSession) {
        prefs.edit()
            .putString(KEY_SESSION_MODE, session.mode.name)
            .putLong(KEY_SESSION_START, session.startTimeMillis)
            .putInt(KEY_SESSION_GOAL, session.goalHours)
            .apply()
        _activeSession.value = session
        FastingWidgetUpdater.updateAll(appContext)
    }

    fun saveSettings(newSettings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, newSettings.themeMode.name)
            .putString(KEY_ACCENT_PALETTE, newSettings.accentPalette.name)
            .putString(KEY_RING_COLOR_MODE, newSettings.fastingRingColorMode.name)
            .putLong(KEY_CUSTOM_RING_COLOR, newSettings.customFastingRingColorHex or 0xFF000000L)
            .putString(KEY_RING_STYLE, newSettings.fastingRingStyle.name)
            .putInt(KEY_DEFAULT_GOAL, newSettings.defaultGoalHours)
            .putBoolean(KEY_NOTIFY_GOAL, newSettings.notifyGoalReached)
            .putBoolean(KEY_NOTIFY_PHASES, newSettings.notifyPhaseChanges)
            .apply()
        _settings.value = newSettings
        FastingWidgetUpdater.updateAll(appContext)
    }

    fun savePhases(newPhases: List<MetabolicPhase>) {
        val sorted = newPhases.sortedBy { it.startHour }
        val jsonArray = JSONArray()
        sorted.forEach { phase ->
            val obj = JSONObject().apply {
                put("id", phase.id)
                put("startHour", phase.startHour)
                put("title", phase.title)
                put("subtitle", phase.subtitle)
                put("description", phase.description)
                put("colorHex", phase.colorHex)
            }
            jsonArray.put(obj)
        }
        prefs.edit()
            .putString(KEY_CUSTOM_PHASES, jsonArray.toString())
            .apply()
        _phases.value = sorted
        FastingWidgetUpdater.updateAll(appContext)
    }

    fun resetPhasesToDefaults() {
        prefs.edit().remove(KEY_CUSTOM_PHASES).apply()
        _phases.value = DefaultMetabolicPhases.phases
        FastingWidgetUpdater.updateAll(appContext)
    }

    suspend fun insertRecord(record: FastingRecord) {
        withContext(Dispatchers.IO) {
            dbHelper.insertRecord(record)
            _history.value = dbHelper.getAllRecords()
        }
    }

    suspend fun updateRecord(record: FastingRecord) {
        withContext(Dispatchers.IO) {
            dbHelper.updateRecord(record)
            _history.value = dbHelper.getAllRecords()
        }
    }

    suspend fun deleteRecord(id: Long) {
        withContext(Dispatchers.IO) {
            dbHelper.deleteRecord(id)
            _history.value = dbHelper.getAllRecords()
        }
    }

    suspend fun importRecordsFromJson(jsonContent: String): ImportResult {
        return withContext(Dispatchers.IO) {
            val defaultGoal = _settings.value.defaultGoalHours
            val parsed = FastingJsonSerializer.fromJson(
                jsonContent = jsonContent,
                defaultGoalHours = defaultGoal
            )
            val result = dbHelper.insertRecordsAvoidingDuplicates(parsed)
            if (result.importedCount > 0) {
                _history.value = dbHelper.getAllRecords()
            }
            result
        }
    }

    suspend fun exportRecordsToJson(): Pair<String, Int> {
        return withContext(Dispatchers.IO) {
            val records = dbHelper.getAllRecords()
            FastingJsonSerializer.toJson(records) to records.size
        }
    }

    private fun loadActiveSession(): ActiveSession {
        val modeName = prefs.getString(KEY_SESSION_MODE, SessionMode.EATING.name)
        val mode = runCatching { SessionMode.valueOf(modeName ?: "") }
            .getOrDefault(SessionMode.EATING)
        val hasStart = prefs.contains(KEY_SESSION_START)
        val start = if (hasStart) {
            prefs.getLong(KEY_SESSION_START, System.currentTimeMillis())
        } else {
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_SESSION_START, now).apply()
            now
        }
        val goal = prefs.getInt(KEY_SESSION_GOAL, 16).coerceIn(1, 168)
        return ActiveSession(mode = mode, startTimeMillis = start, goalHours = goal)
    }

    private fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val theme = runCatching { ThemeMode.valueOf(themeName ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
        val accentName = prefs.getString(KEY_ACCENT_PALETTE, AccentPalette.EMERALD.name)
        val accent = runCatching { AccentPalette.valueOf(accentName ?: "") }
            .getOrDefault(AccentPalette.EMERALD)
        val ringColorModeName = prefs.getString(KEY_RING_COLOR_MODE, PHASE.name)
        val ringColorMode = runCatching { FastingRingColorMode.valueOf(ringColorModeName ?: "") }
            .getOrDefault(PHASE)
        val customRingColor = prefs.getLong(
            KEY_CUSTOM_RING_COLOR,
            AppSettings.DEFAULT_CUSTOM_RING_COLOR_HEX
        ) or 0xFF000000L
        val ringStyleName = prefs.getString(KEY_RING_STYLE, FastingRingStyle.ZEN_FADE.name)
        val ringStyle = runCatching { FastingRingStyle.valueOf(ringStyleName ?: "") }
            .getOrDefault(FastingRingStyle.ZEN_FADE)
        val defaultGoal = prefs.getInt(KEY_DEFAULT_GOAL, 16).coerceIn(1, 168)
        val notifyGoal = prefs.getBoolean(KEY_NOTIFY_GOAL, true)
        val notifyPhases = prefs.getBoolean(KEY_NOTIFY_PHASES, true)
        return AppSettings(
            themeMode = theme,
            accentPalette = accent,
            fastingRingColorMode = ringColorMode,
            customFastingRingColorHex = customRingColor,
            fastingRingStyle = ringStyle,
            defaultGoalHours = defaultGoal,
            notifyGoalReached = notifyGoal,
            notifyPhaseChanges = notifyPhases
        )
    }

    private fun loadPhases(): List<MetabolicPhase> {
        val raw = prefs.getString(KEY_CUSTOM_PHASES, null) ?: return DefaultMetabolicPhases.phases
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableListOf<MetabolicPhase>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    MetabolicPhase(
                        id = obj.getString("id"),
                        startHour = obj.getInt("startHour"),
                        title = obj.getString("title"),
                        subtitle = obj.optString("subtitle", ""),
                        description = obj.optString("description", ""),
                        colorHex = obj.optLong("colorHex", 0xFF26A69A)
                    )
                )
            }
            if (result.isEmpty()) DefaultMetabolicPhases.phases else result.sortedBy { it.startHour }
        }.getOrDefault(DefaultMetabolicPhases.phases)
    }

    companion object {
        private const val PREFS_NAME = "danjiki_prefs"
        private const val KEY_SESSION_MODE = "session_mode"
        private const val KEY_SESSION_START = "session_start"
        private const val KEY_SESSION_GOAL = "session_goal"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private const val KEY_RING_COLOR_MODE = "fasting_ring_color_mode"
        private const val KEY_CUSTOM_RING_COLOR = "custom_fasting_ring_color_hex"
        private const val KEY_RING_STYLE = "fasting_ring_style"
        private const val KEY_DEFAULT_GOAL = "default_goal"
        private const val KEY_NOTIFY_GOAL = "notify_goal"
        private const val KEY_NOTIFY_PHASES = "notify_phases"
        private const val KEY_CUSTOM_PHASES = "custom_phases_json"
    }
}
