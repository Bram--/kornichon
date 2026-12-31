package org.audux.kornichon.compose.screenshots

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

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

    @Test
    fun zeroPixelImagesMatch() {
        val empty = ScreenshotImage(0, 0, IntArray(0))
        val result =
            ScreenshotComparison.compare(
                expected = empty,
                actual = empty,
                maxChannelDelta = 0,
                maxDifferentPixelRatio = 0.0,
            )
        assertTrue(result.matches)
        assertEquals(0.0, result.differentPixelRatio)
    }

    @Test
    fun diffWithDimensionMismatchIsAllRed() {
        val expected = image(2, 2)
        val actual = image(3, 2)
        val diff = ScreenshotComparison.diff(expected, actual, maxChannelDelta = 0)
        assertEquals(2, diff.width)
        assertEquals(2, diff.height)
        assertTrue(diff.pixels.all { it == 0xFFFF0000.toInt() })
    }

    @Test
    fun diffDimsMatchingPixelsToGrayscale() {
        val expected = image(1, 1, 0xFF808080.toInt())
        val diff = ScreenshotComparison.diff(expected, expected, maxChannelDelta = 0)
        assertEquals(0xFF262626.toInt(), diff.pixels.single())
    }

    @Test
    fun screenshotConfigRejectsOutOfRangeTolerance() {
        val transport =
            object : ScreenshotTransport {
                override suspend fun read(path: String): ByteArray? = null

                override suspend fun write(path: String, bytes: ByteArray) = Unit
            }
        assertFailsWith<IllegalArgumentException> {
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                transport = transport,
                maxChannelDelta = -1,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                transport = transport,
                maxChannelDelta = 256,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                transport = transport,
                maxDifferentPixelRatio = -0.1,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                transport = transport,
                maxDifferentPixelRatio = 1.1,
            )
        }
    }

    @Test
    fun screenshotImageValidatesDimensionsAndPixels() {
        assertFailsWith<IllegalArgumentException> { ScreenshotImage(-1, 1, IntArray(0)) }
        assertFailsWith<IllegalArgumentException> { ScreenshotImage(2, 2, IntArray(3)) }
    }

    @Test
    fun screenshotImageEqualityAndToString() {
        val first = ScreenshotImage(1, 1, intArrayOf(0xFF112233.toInt()))
        val second = ScreenshotImage(1, 1, intArrayOf(0xFF112233.toInt()))
        val different = ScreenshotImage(1, 1, intArrayOf(0xFF112234.toInt()))
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertFalse(first == different)
        assertEquals("ScreenshotImage(1x1)", first.toString())
    }

    @Test
    fun defaultWriteOutputIsANoOp() = runTest {
        val transport =
            object : ScreenshotTransport {
                override suspend fun read(path: String): ByteArray? = null

                override suspend fun write(path: String, bytes: ByteArray) = Unit
            }
        transport.writeOutput("actual/test.png", byteArrayOf(1, 2, 3))
    }
}
