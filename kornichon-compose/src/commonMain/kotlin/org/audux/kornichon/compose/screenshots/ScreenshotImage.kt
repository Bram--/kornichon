package org.audux.kornichon.compose.screenshots

/** A decoded screenshot: [width] x [height] ARGB pixels in row-major order. */
internal class ScreenshotImage(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
) {
    init {
        require(width >= 0 && height >= 0) {
            "Screenshot dimensions must be non-negative: ${width}x$height"
        }
        require(pixels.size == width * height) {
            "Screenshot pixel count ${pixels.size} does not match ${width}x$height"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ScreenshotImage) return false
        return width == other.width && height == other.height && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + pixels.contentHashCode()
        return result
    }

    override fun toString(): String = "ScreenshotImage(${width}x$height)"
}
