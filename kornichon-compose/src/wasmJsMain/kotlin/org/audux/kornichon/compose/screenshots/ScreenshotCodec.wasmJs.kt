package org.audux.kornichon.compose.screenshots

import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

internal actual fun decodePng(bytes: ByteArray): ScreenshotImage {
    val image = checkNotNull(Image.makeFromEncoded(bytes)) { "Failed to decode PNG" }
    val info = ImageInfo(image.width, image.height, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
    val bitmap = Bitmap.makeFromImage(image)
    val rgba = checkNotNull(bitmap.readPixels(info)) { "Failed to read PNG pixels" }
    val pixels =
        IntArray(image.width * image.height) { index ->
            val offset = index * 4
            val r = rgba[offset].toInt() and 0xFF
            val g = rgba[offset + 1].toInt() and 0xFF
            val b = rgba[offset + 2].toInt() and 0xFF
            val a = rgba[offset + 3].toInt() and 0xFF
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    return ScreenshotImage(image.width, image.height, pixels)
}

internal actual fun encodePng(image: ScreenshotImage): ByteArray {
    val info = ImageInfo(image.width, image.height, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
    val rgba = ByteArray(image.width * image.height * 4)
    for (index in image.pixels.indices) {
        val pixel = image.pixels[index]
        val offset = index * 4
        rgba[offset] = ((pixel ushr 16) and 0xFF).toByte()
        rgba[offset + 1] = ((pixel ushr 8) and 0xFF).toByte()
        rgba[offset + 2] = (pixel and 0xFF).toByte()
        rgba[offset + 3] = ((pixel ushr 24) and 0xFF).toByte()
    }
    val bitmap = Bitmap()
    check(bitmap.installPixels(info, rgba, image.width * 4)) {
        "Failed to install pixels for PNG encoding"
    }
    val data =
        checkNotNull(Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)) {
            "Failed to encode PNG"
        }
    return data.bytes
}
