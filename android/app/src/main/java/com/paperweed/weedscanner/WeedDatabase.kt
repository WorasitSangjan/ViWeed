package com.paperweed.weedscanner

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * The app's local SQLite database (Android's built-in SQLite; no extra library). Offline, app-private storage.
 *
 * drives  one analysed drive along one row: block, row, date, video, counts, area, volume, cover, and the full
 *         record text (same fields as the old shared-preferences record, so nothing is lost).
 * weeds   one counted weed in one drive: type, first/last video time (its place along the row), area and height,
 *         where each came from (Measured / Filled from similar weeds), volume, and measured plant height (top_cm).
 * meta    small key/value notes, e.g. when old records were copied in.
 *
 * Drives of the same row are linked by the same block_name + row_name text; the weeds table lets the app show where along
 * the row the weeds were and compare drives over time.
 */
internal class WeedDatabase private constructor(context: Context, name: String) :
    SQLiteOpenHelper(context.applicationContext, name, null, Version) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE drives (
                id INTEGER PRIMARY KEY,
                video_id INTEGER NOT NULL,
                video_path TEXT NOT NULL,
                block_name TEXT NOT NULL,
                row_name TEXT NOT NULL,
                analysed_at_ms INTEGER NOT NULL,
                video_s INTEGER,
                row_length_m REAL,
                weeds INTEGER NOT NULL,
                monocots INTEGER NOT NULL,
                dicots INTEGER NOT NULL,
                area_m2 REAL,
                area_lower_m2 REAL,
                volume_cm3 INTEGER,
                volume_lower_cm3 INTEGER,
                cover_percent REAL,
                surveyed_m2 REAL,
                scan_quality TEXT,
                record_text TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX drives_by_row ON drives (block_name, row_name, analysed_at_ms)")
        db.execSQL(
            """
            CREATE TABLE weeds (
                drive_id INTEGER NOT NULL,
                track_id INTEGER NOT NULL,
                class_index INTEGER,
                first_seen_s REAL,
                last_seen_s REAL,
                area_m2 REAL,
                height_cm REAL,
                height_source TEXT,
                volume_cm3 REAL,
                top_cm REAL,
                area_source TEXT,
                PRIMARY KEY (drive_id, track_id)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Add steps for each version; never drop tables holding grower data.
        if (oldVersion < 2) db.execSQL("ALTER TABLE weeds ADD COLUMN top_cm REAL") // measured plant height (2026-11-13)
        if (oldVersion < 3) {
            // Whether a weed's area was measured or filled in (2026-11-14); earlier rows only held measured areas.
            db.execSQL("ALTER TABLE weeds ADD COLUMN area_source TEXT")
            db.execSQL("UPDATE weeds SET area_source = 'Measured' WHERE area_m2 IS NOT NULL")
        }
    }

    companion object {
        const val DefaultName = "weedscanner.db"
        private const val Version = 3
        private val open = mutableMapOf<String, WeedDatabase>()

        fun open(context: Context, name: String = DefaultName): WeedDatabase = synchronized(open) {
            open.getOrPut(name) { WeedDatabase(context, name) }
        }
    }
}
