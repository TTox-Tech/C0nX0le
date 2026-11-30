/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Robolectric Hardware Profiler, 48-Feature Eligibility & Play Metadata Compliance Test
 */
package tech.ttox.c0nx0le

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tech.ttox.c0nx0le.engine.HardwareProfiler
import tech.ttox.c0nx0le.model.FeatureEligibility

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HardwareEligibilityRobolectricTest {

    @Test
    fun playStoreTitleAndPublisherMetadataAreCompliant() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val publisher = context.getString(R.string.publisher_name)
        val website = context.getString(R.string.publisher_website)
        val email = context.getString(R.string.publisher_email)

        assertEquals("C0nX0le", appName)
        assertTrue("Play title must be <= 30 chars", appName.length <= 30)
        assertFalse("Play title must not be ALL CAPS", appName == appName.uppercase())
        assertEquals("TTox.Tech", publisher)
        assertEquals("https://www.ttox.tech", website)
        assertEquals("contact@ttox.tech", email)
    }

    @Test
    fun hardwareProfilerRunsSafelyOnMinimalHardwareAndBuildsAll48Features() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profiler = HardwareProfiler(context)
        val report = profiler.inspectDevice()
        val features = profiler.buildFeatureMatrix(report)

        assertEquals(18, report.sensorInventory.size)
        assertEquals(48, features.size)

        // When optional hardware (like foldable hinge or barometer) is absent in minimal env,
        // features must cleanly resolve to HardwareUnsupported with an informative message
        val hingeFeature = features.first { it.key == "foldable_hinge" }
        assertTrue(hingeFeature.eligibility is FeatureEligibility.HardwareUnsupported)
        val unsupported = hingeFeature.eligibility as FeatureEligibility.HardwareUnsupported
        assertTrue(unsupported.userMessage.contains("Not compatible", ignoreCase = true))
    }
}
