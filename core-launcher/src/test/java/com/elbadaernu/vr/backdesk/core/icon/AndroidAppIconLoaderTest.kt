package com.elbadaernu.vr.backdesk.core.icon

import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAppIconLoaderTest {

    @Test
    fun `calculateInSampleSize returns power-of-two downsampling factor`() {
        assertEquals(1, AndroidAppIconLoader.calculateInSampleSize(128, 128, 192))
        assertEquals(1, AndroidAppIconLoader.calculateInSampleSize(192, 192, 192))
        assertEquals(1, AndroidAppIconLoader.calculateInSampleSize(300, 300, 192))
        assertEquals(2, AndroidAppIconLoader.calculateInSampleSize(500, 500, 192))
        assertEquals(4, AndroidAppIconLoader.calculateInSampleSize(800, 800, 192))
        assertEquals(8, AndroidAppIconLoader.calculateInSampleSize(1600, 1600, 192))
        assertEquals(16, AndroidAppIconLoader.calculateInSampleSize(4096, 4096, 192))
    }

    @Test
    fun `calculateInSampleSize handles non-positive dimensions safely`() {
        assertEquals(1, AndroidAppIconLoader.calculateInSampleSize(0, 1024, 192))
        assertEquals(1, AndroidAppIconLoader.calculateInSampleSize(1024, -1, 192))
        assertEquals(1, AndroidAppIconLoader.calculateInSampleSize(1024, 1024, 0))
    }
}
