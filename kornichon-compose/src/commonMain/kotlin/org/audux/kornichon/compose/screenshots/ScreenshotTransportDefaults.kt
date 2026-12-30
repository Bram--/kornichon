package org.audux.kornichon.compose.screenshots

/**
 * Creates the default transport for the current platform.
 *
 * Host targets read and write [goldenDirectory] and [outputDirectory] directly. wasmJs uses the
 * Karma middleware, which maps the golden and output directories on the host.
 */
public expect fun defaultScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport

/**
 * Creates a filesystem transport rooted at [goldenDirectory] and [outputDirectory].
 *
 * Not supported on wasmJs, where the browser cannot access the filesystem; use the Karma middleware
 * transport instead.
 */
public fun fileScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport = createFileScreenshotTransport(goldenDirectory, outputDirectory)

internal expect fun createFileScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport
