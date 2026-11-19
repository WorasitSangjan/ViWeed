package com.paperweed.weedscanner

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.data.LegacyImport
import com.paperweed.weedscanner.data.ViWeedDatabase
import com.paperweed.weedscanner.data.ViWeedStorage
import java.io.File
import kotlinx.coroutines.runBlocking

/** Storage in memory: tests never read or change the phone's saved videos and drives. */
internal fun testStorage(): ViWeedStorage =
    ViWeedStorage(ViWeedDatabase.inMemory(InstrumentationRegistry.getInstrumentation().targetContext), null)

/** Runs [block] and waits until its saves are written. */
internal fun <T> ViWeedStorage.blocking(block: suspend ViWeedStorage.() -> T): T = runBlocking {
    awaitSaves()
    block().also { awaitSaves() }
}

/**
 * Old-format saves in their own preference files and no old database, imported into an in-memory database the
 * way the app imports a phone's old saves on first start.
 */
internal fun importedOldSaves(videosText: String? = null, drivesText: String? = null): ViWeedStorage {
    val target = InstrumentationRegistry.getInstrumentation().targetContext
    val tag = "old_saves_test_${System.nanoTime()}"
    val isolated = object : ContextWrapper(target) {
        override fun getSharedPreferences(name: String, mode: Int) = target.getSharedPreferences("${tag}_$name", mode)
        override fun getDatabasePath(name: String): File = target.getDatabasePath("${tag}_$name") // never exists
    }
    videosText?.let { isolated.getSharedPreferences("weedscanner_history", Context.MODE_PRIVATE).edit().putString("saved_videos", it).commit() }
    drivesText?.let { isolated.getSharedPreferences("weedscanner_analysis_history", Context.MODE_PRIVATE).edit().putString("saved_analysis_records", it).commit() }
    val storage = ViWeedStorage(ViWeedDatabase.inMemory(target)) { db -> LegacyImport(isolated).runOnce(db) }
    runBlocking { storage.loadVideos() } // runs the import
    listOf("weedscanner_history", "weedscanner_analysis_history").forEach { target.deleteSharedPreferences("${tag}_$it") }
    return storage
}
