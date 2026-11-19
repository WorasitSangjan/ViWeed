package com.paperweed.weedscanner

import android.content.ContentValues
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.data.LegacyImport
import com.paperweed.weedscanner.data.ViWeedDatabase
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.data.decodeLegacyVideos
import com.paperweed.weedscanner.data.decodeRecord
import com.paperweed.weedscanner.data.decodeVideosJson
import com.paperweed.weedscanner.data.encodeLegacyRecordText
import com.paperweed.weedscanner.data.encodeLegacyVideos
import com.paperweed.weedscanner.data.encodeRecordJson
import com.paperweed.weedscanner.data.encodeVideosJson
import com.paperweed.weedscanner.data.isNamedRecordText
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Old save formats still read back exactly, and the database stores every value of a drive and its weeds. */
@RunWith(AndroidJUnit4::class)
class SavedRecordFormatTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val metadata = RowMetadata(
        block = "Block A", row = "4", cameraHeightMeters = "0.82", tiltDegrees = "72",
        tiltSource = "sensor|72.0|70.0|74.0|500|gravity|70", referenceCalibration = "paper|v1|0.81",
        rowLengthMeters = "65", phoneModel = "SM-S928U", cameraPosition = "Rear camera", zoomProfile = "1x",
        lensProfile = "Rear wide 1x", recordingMode = "Super Steady", horizontalFovDegrees = "60",
        verticalFovDegrees = "47", fovSource = "Auto check", gpsLocation = "46.29, -119.28",
        gpsUpdatedAtMillis = 1_794_000_000_000L, gpsAccuracyMeters = 4.5f, locationLabel = "North | block",
        underVineZone = "0.10,0.66",
    )

    private val full = SavedAnalysisRecord(
        id = 1_794_600_000_000L,
        sourceVideoId = 1_794_500_000_000L,
        sourceVideoPath = "/data/row_videos/import_1.mp4",
        sourceVideoDurationSeconds = 99L,
        metadata = metadata,
        growerContext = GrowerContext(
            vineAge = VineAge.entries.last(), vineStage = VineGrowthStage.entries.first(),
            harvest = HarvestExpectation.entries.first(), answeredAtMillis = 1_794_600_100_000L,
            vineyardCountry = "US", vineyardRegion = "WA", weedHeight = WeedHeight.Over6,
        ),
        personalCoverTargetPercent = 12.5,
        result = AnalysisResult(
            weedCount = 82, monocotCount = 57, dicotCount = 25, areaM2 = 0.84, areaMethod = "ground projection",
            volumeCm3 = 61_870L, volumeMethod = "motion height", framesScanned = 495, videoDurationSeconds = 99L,
            avgDetectionsPerFrame = 3.7f, countingMethod = "tracks", scanQuality = "Standard",
            samplingRate = "5 frames per sec, max 1500", annotatedVideoPath = "/data/annotated.mp4",
            confidenceThreshold = 0.25f, modelInput = "960x960", modelOutput = "boxes",
            treatment = TreatmentRecommendation(
                weedProfile = "Mixed",
                weedCanopyAreaM2 = 0.84, surveyedGroundAreaM2 = 42.7, percentGroundCover = 2.0,
                coverageTier = "Low", coverageBasis = "area", category = "Mixed stand",
                outputWording = "Label references", activeIngredients = listOf("glufosinate", "carfentrazone-ethyl"),
                requiredInputsBeforeProductOrRate = listOf("vine age"), safetyGate = "label only",
                typeBreakdown = listOf(
                    TypeRecommendation(
                        typeLabel = "Grass", weedCanopyAreaM2 = 0.5, percentGroundCover = 1.2, category = "Grass",
                        outputWording = "Grass references", activeIngredients = listOf("clethodim"), safetyGate = "label only",
                    ),
                ),
            ),
            areaUnavailableCauses = setOf(AreaUnavailableCause.IncompleteView, AreaUnavailableCause.CameraTilt),
            areaLowerBoundM2 = 0.84, unmeasuredWeedCount = 157, volumeLowerBoundCm3 = 61_870L, weedsWithVolume = 46,
            weedsWithEstimatedHeight = 14, underVineZone = "0.10,0.66", underVineZoneFollowed = true,
            underVineZoneMatch = 0.81, areaFilledWeeds = 3, areaErrorPercent = 18.0,
        ),
    )

    @Test
    fun namedFieldsReadBackTheSameDrive() {
        val text = encodeRecordJson(full)
        assertTrue(text.isNamedRecordText())
        assertEquals(full, decodeRecord(text))
        // Each value is stored under its name.
        assertEquals(82, JSONObject(text).getJSONObject("result").getInt("weedCount"))
        assertEquals("Block A", JSONObject(text).getJSONObject("metadata").getString("block"))
    }

    @Test
    fun oldNumberedSlotsStillLoadAndConvertWithoutChange() {
        val old = encodeLegacyRecordText(full)
        val fromOld = decodeRecord(old)!!
        assertEquals(full, fromOld)
        assertEquals(fromOld, decodeRecord(encodeRecordJson(fromOld)))
    }

    @Test
    fun emptyOptionalValuesStayEmpty() {
        val bare = full.copy(
            growerContext = null, personalCoverTargetPercent = null,
            metadata = RowMetadata(),
            result = full.result.copy(
                areaM2 = null, volumeCm3 = null, annotatedVideoPath = null, treatment = null,
                areaUnavailableCauses = emptySet(), areaLowerBoundM2 = null, volumeLowerBoundCm3 = null,
                underVineZone = "", underVineZoneMatch = null, areaErrorPercent = null,
            ),
        )
        assertEquals(bare, decodeRecord(encodeRecordJson(bare)))
        // Values that cannot be numbers are left out, not saved as broken text.
        val odd = full.copy(result = full.result.copy(areaM2 = Double.NaN))
        assertNull(decodeRecord(encodeRecordJson(odd))!!.result.areaM2)
    }

    @Test
    fun newerOrMissingNamesDoNotBreakLoading() {
        val json = JSONObject(encodeRecordJson(full))
        json.getJSONObject("result").put("someFutureValue", 5).remove("areaErrorPercent")
        val loaded = decodeRecord(json.toString())!!
        assertEquals(full.result.copy(areaErrorPercent = null), loaded.result)
    }

    @Test
    fun videosReadBackInBothFormats() {
        val videos = listOf(
            SavedRowVideo(2L, "/data/b.mp4", metadata, 99L),
            SavedRowVideo(1L, "/data/a.mp4", RowMetadata(block = "B", fovSource = "Manual input"), 12L),
        )
        assertEquals(videos, decodeVideosJson(encodeVideosJson(videos)))
        assertEquals(videos, decodeLegacyVideos(encodeLegacyVideos(videos)))
    }

    @Test
    fun databaseKeepsEveryValueOfADriveAndItsWeeds() {
        val storage = testStorage()
        val weeds = listOf(
            WeedRecord(1, 0, 1.0, 2.5, 0.01, 8.0, HeightSource.Measured, 9.5, AreaSource.Measured),
            WeedRecord(2, 1, 3.0, null, null, null, null),
        )
        storage.saveDrive(full.copy(result = full.result.copy(weeds = weeds)))
        assertEquals(listOf(full), storage.blocking { loadDrives() })
        assertEquals(weeds, storage.blocking { loadWeeds(full.id) })
        // Re-saving a loaded drive (no weeds attached) keeps its weeds; deleting the drive removes them.
        storage.saveDrive(full.copy(personalCoverTargetPercent = 5.0))
        assertEquals(weeds, storage.blocking { loadWeeds(full.id) })
        storage.deleteDrive(full.id)
        assertEquals(emptyList<WeedRecord>(), storage.blocking { loadWeeds(full.id) })
        assertEquals(emptyList<SavedAnalysisRecord>(), storage.blocking { loadDrives() })
    }

    @Test
    fun oldDatabaseIsImportedExactlyAndLeftUnchanged() {
        val target = context
        val tag = "import_test_${System.nanoTime()}"
        val isolated = object : ContextWrapper(target) {
            override fun getSharedPreferences(name: String, mode: Int) = target.getSharedPreferences("${tag}_$name", mode)
            override fun getDatabasePath(name: String): File = target.getDatabasePath("${tag}_$name")
        }
        val oldFile = isolated.getDatabasePath(LegacyImport.OldDatabase)
        try {
            // The old weedscanner.db: one drive in numbered slots, one in named JSON, one unreadable, plus weeds.
            SQLiteDatabase.openOrCreateDatabase(oldFile, null).use { db ->
                db.execSQL("CREATE TABLE drives (id INTEGER PRIMARY KEY, record_text TEXT NOT NULL)")
                db.execSQL("CREATE TABLE weeds (drive_id INTEGER, track_id INTEGER, class_index INTEGER, first_seen_s REAL, " +
                    "last_seen_s REAL, area_m2 REAL, height_cm REAL, height_source TEXT, volume_cm3 REAL, top_cm REAL, area_source TEXT)")
                db.insert("drives", null, ContentValues().apply { put("id", full.id); put("record_text", encodeLegacyRecordText(full)) })
                val second = full.copy(id = full.id + 1, growerContext = null)
                db.insert("drives", null, ContentValues().apply { put("id", second.id); put("record_text", encodeRecordJson(second)) })
                db.insert("drives", null, ContentValues().apply { put("id", 5L); put("record_text", "damaged") })
                db.insert("weeds", null, ContentValues().apply {
                    put("drive_id", full.id); put("track_id", 7); put("class_index", 1); put("first_seen_s", 4.0)
                    put("area_m2", 0.02); put("height_cm", 6.0); put("height_source", "Filled"); put("area_source", "Measured")
                })
            }
            val video = SavedRowVideo(9L, "/data/v.mp4", metadata, 99L)
            isolated.getSharedPreferences("weedscanner_history", 0).edit()
                .putString("saved_videos", encodeLegacyVideos(listOf(video))).commit()
            val before = oldFile.readBytes()

            val db = ViWeedDatabase.inMemory(target)
            val storage = ViWeedStorage(db) { LegacyImport(isolated).runOnce(it) }
            assertEquals(listOf(video), storage.blocking { loadVideos() })
            assertEquals(listOf(full.copy(id = full.id + 1, growerContext = null), full), storage.blocking { loadDrives() })
            assertEquals(
                listOf(WeedRecord(7, 1, 4.0, null, 0.02, 6.0, HeightSource.Filled, null, AreaSource.Measured)),
                storage.blocking { loadWeeds(full.id) },
            )
            val note = storage.blocking { db.info().get(LegacyImport.DoneKey) }!!
            assertTrue(note, note.contains("videos 1 (differences 0)") && note.contains("drives 2 (differences 0, unreadable 1)"))
            assertTrue(before.contentEquals(oldFile.readBytes())) // the old file is only read

            // A second start does not import again.
            storage.saveVideo(video.copy(durationSeconds = 1L))
            assertEquals(1L, ViWeedStorage(db) { LegacyImport(isolated).runOnce(it) }.blocking { loadVideos() }.single().durationSeconds)
        } finally {
            target.deleteDatabase(oldFile.name)
            target.deleteSharedPreferences("${tag}_weedscanner_history")
        }
    }
}
