package com.paperweed.weedscanner

import androidx.compose.runtime.State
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
                val field = MainActivity::class.java.getDeclaredField("rowMetadata").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val capture = field.get(activity) as State<RowMetadata>
                val original = capture.value
                val edited = RowMetadata(block = "Stored video", cameraHeightMeters = "1.2", tiltDegrees = "58",
                    recordingMode = RecordingVideoMode.Normal.label)
                var checked: RowMetadata? = null
                val callback: (RowMetadata) -> Unit = { checked = it }
                val method = MainActivity::class.java.getDeclaredMethod("checkPhoneCameraSpecs",
                    RowMetadata::class.java, Function1::class.java).apply { isAccessible = true }
                method.invoke(activity, edited, callback)
                assertNotNull(checked)
                assertEquals(original, capture.value)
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
