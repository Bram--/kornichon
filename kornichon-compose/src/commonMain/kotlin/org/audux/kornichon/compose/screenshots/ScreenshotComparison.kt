package org.audux.kornichon.compose.screenshots

import kotlin.math.abs

/** The result of comparing an expected screenshot with an actual one. */
internal data class ScreenshotComparisonResult(
    val matches: Boolean,
    val dimensionsMatch: Boolean,
    val differentPixels: Int,
    val totalPixels: Int,
    val differentPixelRatio: Double,
    val maxObservedChannelDelta: Int,
)

/** Pixel comparison and diff generation for screenshots. */
internal object ScreenshotComparison {
    /**
     * Compares [expected] with [actual].
     *
     * A pixel counts as different when any of its ARGB channels differs by more than
     * [maxChannelDelta]. The screenshots match when the fraction of different pixels is at most
     * [maxDifferentPixelRatio].
     */
    fun compare(
        expected: ScreenshotImage,
        actual: ScreenshotImage,
        maxChannelDelta: Int,
        maxDifferentPixelRatio: Double,
    ): ScreenshotComparisonResult {
        if (expected.width != actual.width || expected.height != actual.height) {
            val total = expected.width * expected.height
            return ScreenshotComparisonResult(
                matches = false,
                dimensionsMatch = false,
                differentPixels = total,
                totalPixels = total,
                differentPixelRatio = 1.0,
                maxObservedChannelDelta = 255,
            )
        }
        var different = 0
        var maxDelta = 0
        for (index in expected.pixels.indices) {
            val delta = pixelDelta(expected.pixels[index], actual.pixels[index])
            if (delta > maxDelta) maxDelta = delta
            if (delta > maxChannelDelta) different += 1
        }
        val total = expected.pixels.size
        val ratio = if (total == 0) 0.0 else different.toDouble() / total
        return ScreenshotComparisonResult(
            matches = ratio <= maxDifferentPixelRatio,
            dimensionsMatch = true,
            differentPixels = different,
            totalPixels = total,
            differentPixelRatio = ratio,
            maxObservedChannelDelta = maxDelta,
        )
    }

    /**
     * Builds a diff image: differing pixels are red, matching pixels are a dimmed grayscale copy of
     * [expected].
     */
    fun diff(
        expected: ScreenshotImage,
        actual: ScreenshotImage,
        maxChannelDelta: Int,
    ): ScreenshotImage {
        if (expected.width != actual.width || expected.height != actual.height) {
            return ScreenshotImage(
                expected.width,
                expected.height,
                IntArray(expected.width * expected.height) { DIFF_COLOR },
            )
        }
        val pixels =
            IntArray(expected.pixels.size) { index ->
                val expectedPixel = expected.pixels[index]
                val actualPixel = actual.pixels[index]
                if (pixelDelta(expectedPixel, actualPixel) > maxChannelDelta) {
                    DIFF_COLOR
                } else {
                    val gray =
                        ((red(expectedPixel) * 0.299 +
                                green(expectedPixel) * 0.587 +
                                blue(expectedPixel) * 0.114) * 0.3)
                            .toInt()
                            .coerceIn(0, 255)
                    (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
                }
            }
        return ScreenshotImage(expected.width, expected.height, pixels)
    }

    private fun pixelDelta(a: Int, b: Int): Int =
        maxOf(
            channelDelta(a, b, 24),
            channelDelta(a, b, 16),
            channelDelta(a, b, 8),
            channelDelta(a, b, 0),
        )

    private fun channelDelta(a: Int, b: Int, shift: Int): Int =
        abs(((a ushr shift) and 0xFF) - ((b ushr shift) and 0xFF))

    private fun red(pixel: Int): Int = (pixel ushr 16) and 0xFF

    private fun green(pixel: Int): Int = (pixel ushr 8) and 0xFF

    private fun blue(pixel: Int): Int = pixel and 0xFF

    private val DIFF_COLOR: Int = 0xFFFF0000.toInt()
}
