package com.mianyupro.client.core.ui.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassQualityTest {

    private fun snapshot(
        sdkInt: Int = 34,
        manufacturer: String = "Xiaomi",
        model: String = "2210132C",
        socModel: String = "SM8550",
        memGib: Double = 12.0,
        cores: Int = 8,
        lowRam: Boolean = false,
    ) = DeviceSnapshot(
        sdkInt = sdkInt,
        manufacturer = manufacturer,
        model = model,
        socModel = socModel,
        totalMemBytes = (memGib * 1024 * 1024 * 1024).toLong(),
        cores = cores,
        lowRamDevice = lowRam,
    )

    @Test
    fun `flagship device gets full glass`() {
        assertEquals(GlassQuality.FULL, DevicePerformance.detect(snapshot()))
    }

    @Test
    fun `old system version falls back to lite`() {
        assertEquals(GlassQuality.LITE, DevicePerformance.detect(snapshot(sdkInt = 30)))
    }

    @Test
    fun `low ram flag falls back to lite`() {
        assertEquals(GlassQuality.LITE, DevicePerformance.detect(snapshot(lowRam = true)))
    }

    @Test
    fun `small memory falls back to lite`() {
        assertEquals(GlassQuality.LITE, DevicePerformance.detect(snapshot(memGib = 3.0)))
    }

    @Test
    fun `few cores fall back to lite`() {
        assertEquals(GlassQuality.LITE, DevicePerformance.detect(snapshot(cores = 4)))
    }

    @Test
    fun `mid range device gets standard glass`() {
        assertEquals(
            GlassQuality.STANDARD,
            DevicePerformance.detect(
                snapshot(socModel = "SM6375", model = "Redmi Note 12", memGib = 8.0),
            ),
        )
    }

    @Test
    fun `large memory alone is enough for full glass`() {
        assertEquals(
            GlassQuality.FULL,
            DevicePerformance.detect(
                snapshot(socModel = "", manufacturer = "Generic", model = "Unknown", memGib = 16.0),
            ),
        )
    }

    @Test
    fun `flagship model keyword is recognized`() {
        assertTrue(DevicePerformance.isFlagshipModel("Samsung", "SM-S9280 Galaxy S24 Ultra"))
        assertTrue(DevicePerformance.isFlagshipSoc("sm8650-abc"))
        assertFalse(DevicePerformance.isFlagshipModel("Xiaomi", "Redmi Note 12"))
        assertFalse(DevicePerformance.isFlagshipSoc(""))
    }

    @Test
    fun `auto mode follows detected quality`() {
        assertEquals(GlassQuality.FULL, resolveGlassQuality(GlassMode.AUTO, GlassQuality.FULL, 0))
    }

    @Test
    fun `auto mode downgrades one tier per step`() {
        assertEquals(GlassQuality.STANDARD, resolveGlassQuality(GlassMode.AUTO, GlassQuality.FULL, 1))
        assertEquals(GlassQuality.LITE, resolveGlassQuality(GlassMode.AUTO, GlassQuality.FULL, 2))
        assertEquals(GlassQuality.LITE, resolveGlassQuality(GlassMode.AUTO, GlassQuality.FULL, 9))
    }

    @Test
    fun `manual mode ignores detected quality and downgrade`() {
        assertEquals(GlassQuality.FULL, resolveGlassQuality(GlassMode.FULL, GlassQuality.LITE, 2))
        assertEquals(GlassQuality.STANDARD, resolveGlassQuality(GlassMode.STANDARD, GlassQuality.FULL, 0))
        assertEquals(GlassQuality.LITE, resolveGlassQuality(GlassMode.LITE, GlassQuality.FULL, 0))
    }
}
