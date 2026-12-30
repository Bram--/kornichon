package org.audux.kornichon.compose.screenshots

/** Decodes a PNG into an ARGB pixel buffer. */
internal expect fun decodePng(bytes: ByteArray): ScreenshotImage

/** Encodes an ARGB pixel buffer as a PNG. */
internal expect fun encodePng(image: ScreenshotImage): ByteArray
