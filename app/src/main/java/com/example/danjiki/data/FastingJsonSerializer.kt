package com.example.danjiki.data

import com.example.danjiki.model.FastingRecord
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ImportResult(
    val importedCount: Int,
    val skippedDuplicates: Int
)

object FastingJsonSerializer {
    private val isoLocalSecondsFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    fun parsePlanGoalHours(plan: String?, defaultGoalHours: Int): Int {
        val cleaned = plan?.trim().orEmpty()
        if (cleaned.isEmpty()) return defaultGoalHours.coerceIn(1, 168)

        val candidate = if (cleaned.contains(':')) {
            cleaned.substringBefore(':').trim()
        } else {
            cleaned
        }

        val leadingDigits = candidate.takeWhile { it.isDigit() }
        val parsed = leadingDigits.toIntOrNull()
        return if (parsed != null && parsed > 0) {
            parsed.coerceIn(1, 168)
        } else {
            defaultGoalHours.coerceIn(1, 168)
        }
    }

    fun formatPlan(goalHours: Int): String {
        val clamped = goalHours.coerceIn(1, 168)
        return if (clamped < 24) {
            "$clamped:${24 - clamped}"
        } else {
            "${clamped}h"
        }
    }

    fun toJson(
        records: List<FastingRecord>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val jsonArray = JSONArray()
        records.forEach { record ->
            val startIso = Instant.ofEpochMilli(record.startTimeMillis)
                .atZone(zoneId)
                .toLocalDateTime()
                .format(isoLocalSecondsFormatter)
            val endIso = Instant.ofEpochMilli(record.endTimeMillis)
                .atZone(zoneId)
                .toLocalDateTime()
                .format(isoLocalSecondsFormatter)

            val obj = JSONObject().apply {
                put("plan", formatPlan(record.goalHours))
                put("startIso", startIso)
                put("endIso", endIso)
                put("startTimeMillis", record.startTimeMillis)
                put("endTimeMillis", record.endTimeMillis)
                if (record.note.isNotBlank()) {
                    put("note", record.note)
                }
            }
            jsonArray.put(obj)
        }
        return jsonArray.toString(2)
    }

    fun fromJson(
        jsonContent: String,
        defaultGoalHours: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<FastingRecord> {
        val array = JSONArray(jsonContent)
        val records = mutableListOf<FastingRecord>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue

            val startMillis = readTimestampMillis(obj, "startTimeMillis", "startIso", zoneId)
            val endMillis = readTimestampMillis(obj, "endTimeMillis", "endIso", zoneId)
            if (startMillis == null || endMillis == null || endMillis <= startMillis) {
                continue
            }

            val plan = if (obj.isNull("plan")) null else obj.optString("plan", "")
            val goalHours = parsePlanGoalHours(plan, defaultGoalHours)
            val note = if (obj.isNull("note")) "" else obj.optString("note", "").trim()

            records.add(
                FastingRecord(
                    startTimeMillis = startMillis,
                    endTimeMillis = endMillis,
                    goalHours = goalHours,
                    note = note
                )
            )
        }

        return records
    }

    private fun readTimestampMillis(
        obj: JSONObject,
        millisKey: String,
        isoKey: String,
        zoneId: ZoneId
    ): Long? {
        if (obj.has(millisKey) && !obj.isNull(millisKey)) {
            val raw = obj.optLong(millisKey, -1L)
            if (raw > 0L) return raw
        }
        if (obj.has(isoKey) && !obj.isNull(isoKey)) {
            val iso = obj.optString(isoKey, "").trim()
            if (iso.isNotEmpty()) {
                return runCatching {
                    LocalDateTime.parse(iso).atZone(zoneId).toInstant().toEpochMilli()
                }.getOrNull()
            }
        }
        return null
    }
}
