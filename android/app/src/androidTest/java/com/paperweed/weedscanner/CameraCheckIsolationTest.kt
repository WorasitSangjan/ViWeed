package com.paperweed.weedscanner

import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCheckIsolationTest {
    @Test
    fun actualCameraCheckUpdatesCallbackNotGlobalCaptureMetadata() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val model = ViewModelProvider(activity)[AppViewModel::class.java]
                val original = model.rowMetadata
                val edited = RowMetadata(block = "Stored video", cameraHeightMeters = "1.2", tiltDegrees = "58",
                    recordingMode = RecordingVideoMode.Normal.label)
                var checked: RowMetadata? = null
                val callback: (RowMetadata) -> Unit = { checked = it }
                val method = MainActivity::class.java.getDeclaredMethod("checkPhoneCameraSpecs",
                    RowMetadata::class.java, Function1::class.java).apply { isAccessible = true }
                method.invoke(activity, edited, callback)
                assertNotNull(checked)
                assertEquals(original, model.rowMetadata)
                assertEquals(edited.block, checked!!.block)
                assertEquals(edited.cameraHeightMeters, checked!!.cameraHeightMeters)
                assertEquals(edited.tiltDegrees, checked!!.tiltDegrees)
                assertTrue(checked!!.phoneModel.isNotBlank())
                assertEquals("Auto checked from this phone", checked!!.fovSource)
                assertTrue(checked!!.hasFieldOfView)
            }
        }
    }
}
