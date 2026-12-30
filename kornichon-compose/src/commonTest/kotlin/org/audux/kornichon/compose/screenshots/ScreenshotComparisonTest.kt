package org.audux.kornichon.compose.screenshots

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreenshotComparisonTest {
    private fun image(width: Int, height: Int, pixel: Int = 0xFF000000.toInt()) =
        ScreenshotImage(width, height, IntArray(width * height) { pixel })

    @Test
    fun identicalImagesMatch() {
        val image = image(2, 2, 0xFF112233.toInt())
        val result =
            ScreenshotComparison.compare(
                expected = image,
                actual = image,
                maxChannelDelta = 0,
                maxDifferentPixelRatio = 0.0,
            )
        assertTrue(result.matches)
        assertTrue(result.dimensionsMatch)
        assertEquals(0, result.differentPixels)
        assertEquals(0, result.maxObservedChannelDelta)
    }

    @Test
    fun dimensionMismatchFails() {
        val result =
            ScreenshotComparison.compare(
                expected = image(2, 2),
                actual = image(3, 2),
                maxChannelDelta = 0,
                maxDifferentPixelRatio = 0.0,
            )
        assertFalse(result.matches)
        assertFalse(result.dimensionsMatch)
        assertEquals(1.0, result.differentPixelRatio)
    }

    @Test
    fun channelDeltaWithinToleranceMatches() {
        val result =
            ScreenshotComparison.compare(
                expected = image(1, 1, 0xFF102030.toInt()),
                actual = image(1, 1, 0xFF122232.toInt()),
                maxChannelDelta = 2,
                maxDifferentPixelRatio = 0.0,
            )
        assertTrue(result.matches)
        assertEquals(2, result.maxObservedChannelDelta)
    }

    @Test
    fun channelDeltaBeyondToleranceFails() {
        val result =
            ScreenshotComparison.compare(
                expected = image(1, 1, 0xFF102030.toInt()),
                actual = image(1, 1, 0xFF132333.toInt()),
                maxChannelDelta = 2,
                maxDifferentPixelRatio = 0.0,
            )
        assertFalse(result.matches)
        assertEquals(1, result.differentPixels)
        assertEquals(3, result.maxObservedChannelDelta)
    }

    @Test
    fun differentPixelRatioAllowsSomeDifferences() {
        val expected = ScreenshotImage(2, 2, intArrayOf(0, 0, 0, 0))
        val actual = ScreenshotImage(2, 2, intArrayOf(0, 0, 0, 0xFFFFFFFF.toInt()))
        val result =
            ScreenshotComparison.compare(
                expected = expected,
                actual = actual,
                maxChannelDelta = 0,
                maxDifferentPixelRatio = 0.25,
            )
        assertTrue(result.matches)
        assertEquals(1, result.differentPixels)
        assertEquals(0.25, result.differentPixelRatio)
    }

    @Test
    fun diffMarksDifferingPixelsRed() {
        val expected = ScreenshotImage(2, 1, intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt()))
        val actual = ScreenshotImage(2, 1, intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt()))
        val diff = ScreenshotComparison.diff(expected, actual, maxChannelDelta = 0)
        assertEquals(0xFF000000.toInt(), diff.pixels[0])
        assertEquals(0xFFFF0000.toInt(), diff.pixels[1])
    }
}
