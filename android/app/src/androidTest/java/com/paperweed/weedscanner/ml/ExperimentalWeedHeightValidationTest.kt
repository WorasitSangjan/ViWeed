package com.paperweed.weedscanner.ml

import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/** Reads annotated points/boxes only. Does not run detection or write analysis history. */
class ExperimentalWeedHeightValidationTest {
    @Test fun evaluateProvidedObservations() {
        val args = InstrumentationRegistry.getArguments()
        val inputPath = args.getString("heightInputPath")
        assumeTrue("Supply a height-validation manifest; no field observations are bundled", inputPath != null)
        val reportName = requireNotNull(args.getString("heightReportName"))
        require(reportName.matches(Regex("height_validation_[a-z0-9]+\\.json")))
        val report = evaluate(JSONObject(File(requireNotNull(inputPath)).readText()))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.cacheDir, reportName).writeText(report.toString(2))
    }

    @Test fun syntheticGeometryReportIsNotLabelledAsFieldValidation() {
        val report = evaluate(JSONObject("""
            {"schemaVersion":1,"dataKind":"synthetic","videoId":"synthetic-only",
             "frameWidth":1000,"frameHeight":1000,
             "metadata":{"cameraHeightMeters":"1","tiltDegrees":"45",
               "horizontalFovDegrees":"90","verticalFovDegrees":"90","fovSource":"Manual input"},
             "observations":[
               {"trackId":1,"timestampMillis":0,"top":[500,400],"base":[500,500],"box":[400,400,600,500]},
               {"trackId":1,"timestampMillis":200,"top":[500,400],"base":[500,500]},
               {"trackId":2,"timestampMillis":400,"box":[0,200,100,500]}],
             "measurements":[{"trackId":1,"heightMeters":0.3333333333333333},
               {"trackId":2,"heightMeters":0.2}]}
        """.trimIndent()))
        assertEquals("synthetic", report.getString("dataKind"))
        assertEquals(false, report.getBoolean("validatedForProduction"))
        val marked = report.getJSONArray("modes").getJSONObject(0)
        assertEquals(2, marked.getInt("measuredWeeds"))
        assertEquals(1, marked.getInt("weedsWithUsableHeight"))
        assertEquals(0.0, marked.getDouble("meanAbsoluteErrorMeters"), 1e-9)
        assertEquals(1.0 / 3.0, marked.getJSONArray("tracks").getJSONObject(0).getDouble("heightMeters"), 1e-9)
    }

    private fun evaluate(input: JSONObject): JSONObject {
        require(input.getInt("schemaVersion") == 1)
        val kind = input.getString("dataKind").also { require(it in setOf("synthetic", "field")) }
        val videoId = input.getString("videoId").also { require(it.isNotBlank()) }
        val width = input.getInt("frameWidth").also { require(it > 0) }
        val height = input.getInt("frameHeight").also { require(it > 0) }
        val meta = input.getJSONObject("metadata")
        val estimator = ExperimentalWeedHeightEstimator(RowMetadata(
            cameraHeightMeters = meta.getString("cameraHeightMeters"),
            tiltDegrees = meta.getString("tiltDegrees"),
            horizontalFovDegrees = meta.getString("horizontalFovDegrees"),
            verticalFovDegrees = meta.getString("verticalFovDegrees"),
            fovSource = meta.optString("fovSource", ""),
            cameraPosition = meta.optString("cameraPosition", "Rear camera"),
            zoomProfile = meta.optString("zoomProfile", "1x"),
        ))
        val observations = input.getJSONArray("observations").also { require(it.length() > 0) }
        val trackIds = linkedSetOf<Int>()
        val lastTimes = mutableMapOf<Int, Long>()
        for (i in 0 until observations.length()) {
            val item = observations.getJSONObject(i)
            val id = item.getInt("trackId").also { require(it > 0) }
            val time = item.getLong("timestampMillis").also { require(it >= 0) }
            require(time > (lastTimes[id] ?: -1L)) { "Duplicate or out-of-order timestamp for track $id" }
            require(item.has("box") || (item.has("top") && item.has("base")))
            trackIds += id
            lastTimes[id] = time
        }
        val measurements = mutableMapOf<Int, Double>()
        val references = input.getJSONArray("measurements")
        for (i in 0 until references.length()) {
            val item = references.getJSONObject(i)
            val id = item.getInt("trackId")
            val value = item.getDouble("heightMeters")
            require(id in trackIds && id !in measurements && value.isFinite() && value > 0.0)
            measurements[id] = value
        }
        require(measurements.isNotEmpty()) { "At least one ruler measurement is required for error evaluation" }

        val modes = JSONArray()
        WeedHeightSource.entries.forEach { source ->
            val tracks = ExperimentalTrackHeights(source)
            val samples = JSONArray()
            for (i in 0 until observations.length()) {
                val item = observations.getJSONObject(i)
                val id = item.getInt("trackId")
                val time = item.getLong("timestampMillis")
                val estimate = when (source) {
                    WeedHeightSource.MarkedTopAndBase -> {
                        if (!item.has("top") || !item.has("base")) continue
                        fun point(key: String): WeedImagePoint {
                            val xy = item.getJSONArray(key).also { require(it.length() == 2) }
                            return WeedImagePoint(xy.getDouble(0), xy.getDouble(1))
                        }
                        estimator.estimateFromMarkedPoints(point("top"), point("base"), width, height)
                    }
                    WeedHeightSource.AssumedBoxEdges -> {
                        if (!item.has("box")) continue
                        val box = item.getJSONArray("box").also { require(it.length() == 4) }
                        estimator.estimateFromBox(ModelDetection.fromCorners(0, 1f, box.getDouble(0).toFloat(),
                            box.getDouble(1).toFloat(), box.getDouble(2).toFloat(), box.getDouble(3).toFloat()), width, height)
                    }
                }
                val accepted = tracks.add(id, time, estimate)
                samples.put(JSONObject().put("trackId", id).put("timestampMillis", time)
                    .put("accepted", accepted).put("heightMeters", estimate.heightMeters ?: JSONObject.NULL)
                    .put("failure", estimate.failure?.name ?: JSONObject.NULL)
                    .put("reprojectionErrorPixels", estimate.reprojectionErrorPixels ?: JSONObject.NULL))
            }
            val errors = mutableListOf<Double>()
            val results = JSONArray()
            trackIds.forEach { id ->
                val estimate = tracks.representativeHeight(id)
                val reference = measurements[id]
                val error = estimate.heightMeters?.let { prediction -> reference?.let { prediction - it } }
                if (error != null) errors += error
                results.put(JSONObject().put("trackId", id).put("heightMeters", estimate.heightMeters ?: JSONObject.NULL)
                    .put("rulerHeightMeters", reference ?: JSONObject.NULL).put("signedErrorMeters", error ?: JSONObject.NULL)
                    .put("failure", estimate.failure?.name ?: JSONObject.NULL))
            }
            modes.put(JSONObject().put("source", source.name).put("measuredWeeds", measurements.size)
                .put("weedsWithUsableHeight", errors.size).put("weedsWithoutUsableHeight", measurements.size - errors.size)
                .put("meanAbsoluteErrorMeters", if (errors.isEmpty()) JSONObject.NULL else errors.map(::abs).average())
                .put("meanSignedErrorMeters", if (errors.isEmpty()) JSONObject.NULL else errors.average())
                .put("observations", samples).put("tracks", results))
        }
        return JSONObject().put("schemaVersion", 1).put("dataKind", kind).put("videoId", videoId)
            .put("validatedForProduction", false)
            .put("assumptions", "Level ground; upright image; zero camera roll; top vertically above base; confirmed effective video FOV. " +
                "Box edges do not verify top/base. Pixel-fit rejection is not a confidence score. Track identities are supplied, not validated here.")
            .put("modes", modes)
    }
}
