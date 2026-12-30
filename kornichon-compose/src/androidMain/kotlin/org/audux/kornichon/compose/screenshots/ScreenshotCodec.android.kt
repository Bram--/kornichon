package org.audux.kornichon.compose.screenshots

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

internal actual fun decodePng(bytes: ByteArray): ScreenshotImage {
    val bitmap =
        checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) {
            "Failed to decode PNG"
        }
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return ScreenshotImage(bitmap.width, bitmap.height, pixels)
}

internal actual fun encodePng(image: ScreenshotImage): ByteArray {
    val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(image.pixels, 0, image.width, 0, 0, image.width, image.height)
    val output = ByteArrayOutputStream()
    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
        "Failed to encode PNG"
    }
    return output.toByteArray()
}
