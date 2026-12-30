package org.audux.kornichon.compose.screenshots

/**
 * Configuration for feature-level screenshot capture and golden comparison.
 *
 * A feature opts in by carrying the tag named [tag] (default `@screenshot`). When the feature is
 * tagged and a [ScreenshotConfig] is passed to `ComposeScenarioRunner`, the runner captures the
 * root of the last executed scenario and either compares it with the golden PNG or, when [update]
 * is `true`, overwrites the golden.
 *
 * @property directory directory containing the golden PNGs.
 * @property outputDirectory directory that receives actual and diff images on mismatch.
 * @property platform platform subdirectory, e.g. `androidHost`, `androidDevice`, `ios` or `wasmJs`.
 * @property update when `true`, captured screenshots overwrite the goldens instead of being
 *   compared.
 * @property tag feature tag that enables screenshots. Defaults to `screenshot`.
 * @property transport reads and writes screenshot files.
 * @property maxChannelDelta maximum per-channel difference (0-255) tolerated per pixel.
 * @property maxDifferentPixelRatio maximum fraction of pixels that may differ.
 */
public data class ScreenshotConfig(
    public val directory: String,
    public val outputDirectory: String = "build/screenshots",
    public val platform: String = screenshotPlatform(),
    public val update: Boolean = false,
    public val tag: String = "screenshot",
    public val transport: ScreenshotTransport =
        defaultScreenshotTransport(directory, outputDirectory),
    public val maxChannelDelta: Int = 2,
    public val maxDifferentPixelRatio: Double = 0.0,
) {
    init {
        require(maxChannelDelta in 0..255) {
            "maxChannelDelta must be between 0 and 255, was $maxChannelDelta"
        }
        require(maxDifferentPixelRatio in 0.0..1.0) {
            "maxDifferentPixelRatio must be between 0.0 and 1.0, was $maxDifferentPixelRatio"
        }
    }
}
