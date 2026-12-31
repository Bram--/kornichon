package org.audux.kornichon.compose.screenshots

import org.audux.kornichon.expressions.TestNameSanitiser

/**
 * Compares a captured screenshot with its golden, or updates the golden when
 * [ScreenshotConfig.update] is `true`.
 */
internal class ScreenshotVerifier(
    private val config: ScreenshotConfig,
    private val decode: (ByteArray) -> ScreenshotImage = ::decodePng,
    private val encode: (ScreenshotImage) -> ByteArray = ::encodePng,
) {
    /**
     * Records a screenshot for a failed scenario under `failures/<platform>/`.
     *
     * The image is written to the diagnostic output directory and is not compared with the golden.
     */
    suspend fun recordFailure(featureName: String, png: ByteArray) {
        val relativePath = "failures/${config.platform}/${goldenName(featureName)}.png"
        config.transport.writeOutput(relativePath, png)
    }

    /**
     * Verifies [png] for [featureName].
     *
     * @throws AssertionError when the golden is missing or does not match.
     */
    suspend fun verify(featureName: String, png: ByteArray) {
        val relativePath = "${config.platform}/${goldenName(featureName)}.png"
        if (config.update) {
            config.transport.write(relativePath, png)
            return
        }
        val golden = config.transport.read(relativePath)
        if (golden == null) {
            throw AssertionError(
                "Golden screenshot not found: ${config.directory}/$relativePath. " +
                    "Run ./gradlew updateScreenshots to create it.",
            )
        }
        val expected = decode(golden)
        val actual = decode(png)
        val result =
            ScreenshotComparison.compare(
                expected = expected,
                actual = actual,
                maxChannelDelta = config.maxChannelDelta,
                maxDifferentPixelRatio = config.maxDifferentPixelRatio,
            )
        if (result.matches) return

        val actualPath = "actual/$relativePath"
        val diffPath = "diff/$relativePath"
        config.transport.writeOutput(actualPath, png)
        config.transport.writeOutput(
            diffPath,
            encode(ScreenshotComparison.diff(expected, actual, config.maxChannelDelta)),
        )
        val details =
            if (!result.dimensionsMatch) {
                "dimensions differ: expected ${expected.width}x${expected.height}, " +
                    "actual ${actual.width}x${actual.height}"
            } else {
                "${result.differentPixels} of ${result.totalPixels} pixels differ " +
                    "(${result.differentPixelRatio.asPercent()}), " +
                    "max channel delta ${result.maxObservedChannelDelta}"
            }
        throw AssertionError(
            "Screenshot mismatch for '$featureName' on ${config.platform}: $details. " +
                "Golden: ${config.directory}/$relativePath. " +
                "Actual: ${config.outputDirectory}/$actualPath. " +
                "Diff: ${config.outputDirectory}/$diffPath. " +
                "Run ./gradlew updateScreenshots to update the golden.",
        )
    }

    private fun goldenName(featureName: String): String =
        TestNameSanitiser.sanitise(featureName).lowercase().replace(' ', '-')

    private fun Double.asPercent(): String {
        val tenths = (this * 1000).toInt()
        return "${tenths / 10}.${tenths % 10}%"
    }
}
