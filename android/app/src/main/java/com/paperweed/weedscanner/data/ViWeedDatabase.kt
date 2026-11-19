package com.paperweed.weedscanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app database, viweed.db (Room, from 2026-11-16). Tables: StorageTables.kt. Queries: StorageQueries.kt.
 * When a table changes: raise [version], add a Migration (never drop grower data) and keep the exported schema.
 */
@Database(
    entities = [VideoEntity::class, DriveEntity::class, WeedEntity::class, InfoEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ViWeedDatabase : RoomDatabase() {
    abstract fun videos(): VideoQueries
    abstract fun drives(): DriveQueries
    abstract fun info(): InfoQueries

    companion object {
        const val FileName = "viweed.db"

        fun open(context: Context, fileName: String = FileName): ViWeedDatabase =
            Room.databaseBuilder(context.applicationContext, ViWeedDatabase::class.java, fileName).build()

        /** A database that lives only in memory, for tests. */
        fun inMemory(context: Context): ViWeedDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, ViWeedDatabase::class.java).build()
    }
}
