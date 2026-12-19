package com.example.danjiki.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.danjiki.model.FastingRecord

class FastingDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_RECORDS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_START_TIME INTEGER NOT NULL,
                $COL_END_TIME INTEGER NOT NULL,
                $COL_GOAL_HOURS INTEGER NOT NULL,
                $COL_NOTE TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_fasting_start_time ON $TABLE_RECORDS($COL_START_TIME DESC)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema migrations go here
    }

    fun getAllRecords(): List<FastingRecord> {
        val records = mutableListOf<FastingRecord>()
        readableDatabase.query(
            TABLE_RECORDS,
            arrayOf(COL_ID, COL_START_TIME, COL_END_TIME, COL_GOAL_HOURS, COL_NOTE),
            null,
            null,
            null,
            null,
            "$COL_START_TIME DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                records.add(
                    FastingRecord(
                        id = cursor.getLong(0),
                        startTimeMillis = cursor.getLong(1),
                        endTimeMillis = cursor.getLong(2),
                        goalHours = cursor.getInt(3),
                        note = cursor.getString(4) ?: ""
                    )
                )
            }
        }
        return records
    }

    fun insertRecord(record: FastingRecord): Long {
        val values = ContentValues().apply {
            put(COL_START_TIME, record.startTimeMillis)
            put(COL_END_TIME, record.endTimeMillis)
            put(COL_GOAL_HOURS, record.goalHours)
            put(COL_NOTE, record.note)
        }
        return writableDatabase.insert(TABLE_RECORDS, null, values)
    }

    fun updateRecord(record: FastingRecord): Int {
        val values = ContentValues().apply {
            put(COL_START_TIME, record.startTimeMillis)
            put(COL_END_TIME, record.endTimeMillis)
            put(COL_GOAL_HOURS, record.goalHours)
            put(COL_NOTE, record.note)
        }
        return writableDatabase.update(
            TABLE_RECORDS,
            values,
            "$COL_ID = ?",
            arrayOf(record.id.toString())
        )
    }

    fun deleteRecord(id: Long): Int {
        return writableDatabase.delete(
            TABLE_RECORDS,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun insertRecordsAvoidingDuplicates(records: List<FastingRecord>): ImportResult {
        if (records.isEmpty()) return ImportResult(importedCount = 0, skippedDuplicates = 0)

        val db = writableDatabase
        var importedCount = 0
        var skippedDuplicates = 0

        db.beginTransaction()
        try {
            val existingStartTimes = HashSet<Long>()
            db.query(
                TABLE_RECORDS,
                arrayOf(COL_START_TIME),
                null,
                null,
                null,
                null,
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    existingStartTimes.add(cursor.getLong(0))
                }
            }

            records.forEach { record ->
                if (existingStartTimes.add(record.startTimeMillis)) {
                    val values = ContentValues().apply {
                        put(COL_START_TIME, record.startTimeMillis)
                        put(COL_END_TIME, record.endTimeMillis)
                        put(COL_GOAL_HOURS, record.goalHours)
                        put(COL_NOTE, record.note)
                    }
                    if (db.insert(TABLE_RECORDS, null, values) != -1L) {
                        importedCount++
                    }
                } else {
                    skippedDuplicates++
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        return ImportResult(
            importedCount = importedCount,
            skippedDuplicates = skippedDuplicates
        )
    }

    companion object {
        private const val DATABASE_NAME = "danjiki.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_RECORDS = "fasting_records"
        private const val COL_ID = "id"
        private const val COL_START_TIME = "start_time"
        private const val COL_END_TIME = "end_time"
        private const val COL_GOAL_HOURS = "goal_hours"
        private const val COL_NOTE = "note"
    }
}
