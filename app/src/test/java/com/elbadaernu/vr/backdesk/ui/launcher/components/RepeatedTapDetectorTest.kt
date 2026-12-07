package com.elbadaernu.vr.backdesk.ui.launcher.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RepeatedTapDetectorTest {

    private fun createDetector(requiredTaps: Int = 5, maxGapMillis: Long = 1_000L) =
        RepeatedTapDetector(requiredTaps = requiredTaps, maxGapMillis = maxGapMillis)

    @Test
    fun `triggers only on the final tap of a full sequence`() {
        val detector = createDetector()

        repeat(4) { index ->
            assertFalse(detector.onTap(nowMillis = index * 200L))
        }
        assertTrue(detector.onTap(nowMillis = 800L))
    }

    @Test
    fun `restarts counting when the gap exceeds the allowed interval`() {
        val detector = createDetector()
        assertFalse(detector.onTap(nowMillis = 0L))
        assertFalse(detector.onTap(nowMillis = 200L))
        assertFalse(detector.onTap(nowMillis = 400L))
        assertFalse(detector.onTap(nowMillis = 600L))
        // 间隔超过 1000ms：之前 4 次作废，本次重新作为第 1 次
        assertFalse(detector.onTap(nowMillis = 1_601L))
        repeat(3) { index ->
            assertFalse(detector.onTap(nowMillis = 1_700L + index * 100L))
        }
        assertTrue(detector.onTap(nowMillis = 2_000L))
    }

    @Test
    fun `resets after a successful trigger`() {
        val detector = createDetector()

        repeat(5) { index -> detector.onTap(nowMillis = index * 100L) }
        repeat(4) { index ->
            assertFalse(detector.onTap(nowMillis = 1_000L + index * 100L))
        }
        assertTrue(detector.onTap(nowMillis = 1_400L))
    }

    @Test
    fun `reset clears pending taps`() {
        val detector = createDetector()
        repeat(4) { index -> detector.onTap(nowMillis = index * 100L) }

        detector.reset()

        repeat(4) { index ->
            assertFalse(detector.onTap(nowMillis = 1_000L + index * 100L))
        }
        assertTrue(detector.onTap(nowMillis = 1_400L))
    }

    @Test
    fun `rejects invalid configuration`() {
        try {
            createDetector(requiredTaps = 0)
            fail("expected IllegalArgumentException for requiredTaps = 0")
        } catch (expected: IllegalArgumentException) {
            // 预期异常
        }
        try {
            createDetector(maxGapMillis = 0L)
            fail("expected IllegalArgumentException for maxGapMillis = 0")
        } catch (expected: IllegalArgumentException) {
            // 预期异常
        }
    }
}
