package com.crowdin.platform

import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class CrowdinNotInitializedTest {
    @Before
    fun resetConfig() {
        // Other tests in the same JVM may have called Crowdin.init(), so clear the lateinit config.
        Crowdin::class.java.getDeclaredField("config").apply {
            isAccessible = true
            set(null, null)
        }
    }

    @Test
    fun featureFlags_beforeInit_returnFalse() {
        assertFalse(Crowdin.isRealTimeComposeEnabled())
        assertFalse(Crowdin.isRealTimeUpdatesEnabled())
        assertFalse(Crowdin.isCaptureScreenshotEnabled())
    }
}
