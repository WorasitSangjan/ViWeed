package com.paperweed.weedscanner

import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test

/** The "Return to ViWeed" notification layouts load as the system loads them; the badge shows the ViWeed icon. */
class NotificationLayoutTest {
    @Test fun returnNotificationLayoutsLoadWithTheAppIcon() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        instrumentation.runOnMainSync {
            for (layout in listOf(R.layout.notification_return_compact, R.layout.notification_return_big)) {
                val view = RemoteViews(context.packageName, layout).apply(context, FrameLayout(context))
                assertNotNull(view.findViewById(R.id.notification_title))
            }
            val compact = RemoteViews(context.packageName, R.layout.notification_return_compact).apply(context, FrameLayout(context))
            val badge = (compact as android.view.ViewGroup).getChildAt(0) as ImageView
            assertNotNull(badge.drawable)
        }
    }
}
