package com.paperweed.weedscanner.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.paperweed.weedscanner.AreaSource
import com.paperweed.weedscanner.HeightSource
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.WeedRecord

/**
 * Copies the saves made before viweed.db into it, once:
 *  - saved videos from shared preferences weedscanner_history / saved_videos (numbered slots or named JSON);
 *  - drives and weeds from the old weedscanner.db (2026-11-13 to 2026-11-16), or, when that file does not exist,
 *    drives from shared preferences weedscanner_analysis_history (before 2026-11-13).
 * The old files are only read, never changed or deleted, so they stay as a backup. After copying, everything is
 * read back and compared with the source; the outcome is written to info key [DoneKey].
 */
internal class LegacyImport(private val context: Context) {

    suspend fun runOnce(db: ViWeedDatabase) {
        if (db.info().get(DoneKey) != null) return
        val videos = readVideos()
        val (drives, weedsByDrive) = readDrives()

        db.withTransaction {
            db.videos().saveAll(videos.map { it.toEntity() })
            drives.forEach { drive ->
                db.drives().saveWithWeeds(drive.toEntity(), weedsByDrive[drive.id].orEmpty().map { it.toEntity(drive.id) })
            }
        }

        val videosBack = db.videos().all().map { it.toVideo() }.associateBy { it.id }
        val drivesBack = db.drives().all().map { it.toRecord() }.associateBy { it.id }
        val videoDiffs = videos.count { videosBack[it.id] != it }
        val driveDiffs = drives.count { drivesBack[it.id] != it.copy(result = it.result.copy(weeds = emptyList())) }
        val weedDiffs = weedsByDrive.count { (id, weeds) -> db.drives().weeds(id).map { it.toWeed() } != weeds }
        db.info().put(
            InfoEntity(
                DoneKey,
                "at ${System.currentTimeMillis()}: videos ${videos.size} (differences $videoDiffs), " +
                    "drives ${drives.size} (differences $driveDiffs, unreadable $unreadableDrives), " +
                    "weeds ${weedsByDrive.values.sumOf { it.size }} (drives with differences $weedDiffs); " +
                    "old files kept unchanged",
            ),
        )
    }

    private var unreadableDrives = 0

    private fun readVideos(): List<SavedRowVideo> {
        val raw = context.getSharedPreferences("weedscanner_history", Context.MODE_PRIVATE)
            .getString("saved_videos", null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return if (raw.isNamedRecordText()) decodeVideosJson(raw).orEmpty() else decodeLegacyVideos(raw)
    }

    private fun readDrives(): Pair<List<SavedAnalysisRecord>, Map<Long, List<WeedRecord>>> {
        val file = context.getDatabasePath(OldDatabase)
        if (!file.exists()) {
            val raw = context.getSharedPreferences("weedscanner_analysis_history", Context.MODE_PRIVATE)
                .getString("saved_analysis_records", null).orEmpty()
            return decodeLegacyRecords(raw) to emptyMap()
        }
        val old = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        return old.use { db ->
            val drives = db.rawQuery("SELECT record_text FROM drives ORDER BY id DESC", null).use { c ->
                buildList {
                    while (c.moveToNext()) decodeRecord(c.getString(0))?.let(::add) ?: unreadableDrives++
                }
            }
            val weeds = db.rawQuery(
                "SELECT drive_id, track_id, class_index, first_seen_s, last_seen_s, area_m2, height_cm, height_source, " +
                    "top_cm, area_source FROM weeds ORDER BY drive_id, track_id",
                null,
            ).use { c ->
                buildList {
                    while (c.moveToNext()) add(
                        c.getLong(0) to WeedRecord(
                            trackId = c.getInt(1),
                            classIndex = c.intOrNull(2),
                            firstSeenSeconds = c.doubleOrNull(3),
                            lastSeenSeconds = c.doubleOrNull(4),
                            areaM2 = c.doubleOrNull(5),
                            heightCm = c.doubleOrNull(6),
                            heightSource = c.getString(7)?.let { n -> HeightSource.entries.firstOrNull { it.name == n } },
                            topCm = c.doubleOrNull(8),
                            areaSource = c.getString(9)?.let { n -> AreaSource.entries.firstOrNull { it.name == n } },
                        ),
                    )
                }
            }
            val driveIds = drives.map { it.id }.toSet()
            drives to weeds.filter { it.first in driveIds }.groupBy({ it.first }, { it.second })
        }
    }

    companion object {
        const val DoneKey = "imported_old_saves"
        const val OldDatabase = "weedscanner.db"
    }
}

private fun Cursor.doubleOrNull(i: Int): Double? = if (isNull(i)) null else getDouble(i)
private fun Cursor.intOrNull(i: Int): Int? = if (isNull(i)) null else getInt(i)
