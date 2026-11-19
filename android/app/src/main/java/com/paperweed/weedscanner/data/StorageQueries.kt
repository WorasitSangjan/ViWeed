package com.paperweed.weedscanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface VideoQueries {
    @Query("SELECT * FROM videos ORDER BY id DESC")
    suspend fun all(): List<VideoEntity>

    @Upsert
    suspend fun save(video: VideoEntity)

    @Upsert
    suspend fun saveAll(videos: List<VideoEntity>)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface DriveQueries {
    @Query("SELECT * FROM drives ORDER BY id DESC")
    suspend fun all(): List<DriveEntity>

    @Upsert
    suspend fun save(drive: DriveEntity)

    @Query("DELETE FROM drives WHERE id = :id")
    suspend fun deleteDriveRow(id: Long)

    @Query("DELETE FROM weeds WHERE drive_id = :driveId")
    suspend fun deleteWeeds(driveId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeds(weeds: List<WeedEntity>)

    @Query("SELECT * FROM weeds WHERE drive_id = :driveId ORDER BY track_id")
    suspend fun weeds(driveId: Long): List<WeedEntity>

    @Query("SELECT COUNT(*) FROM weeds")
    suspend fun weedCount(): Int

    @Query("UPDATE drives SET grower_answers_json = :json WHERE id = :id")
    suspend fun saveGrowerAnswers(id: Long, json: String?)

    @Query("UPDATE drives SET cover_target_pct = :percent WHERE id = :id")
    suspend fun saveCoverTarget(id: Long, percent: Double?)

    /** Saves the drive; its weeds are replaced only when [weeds] is not empty (loaded drives carry no weeds). */
    @Transaction
    suspend fun saveWithWeeds(drive: DriveEntity, weeds: List<WeedEntity>) {
        save(drive)
        if (weeds.isNotEmpty()) {
            deleteWeeds(drive.id)
            insertWeeds(weeds)
        }
    }

    @Transaction
    suspend fun delete(id: Long) {
        deleteWeeds(id)
        deleteDriveRow(id)
    }
}

@Dao
interface InfoQueries {
    @Query("SELECT value FROM info WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun put(info: InfoEntity)
}
