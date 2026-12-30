package org.audux.kornichon.compose.screenshots

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

@OptIn(ExperimentalTestApi::class)
internal actual fun ComposeUiTest.captureScreenshotPng(): ByteArray {
    val bitmap = onRoot().captureToImage().asSkiaBitmap()
    val data =
        checkNotNull(Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)) {
            "Failed to encode screenshot as PNG"
        }
    return data.bytes
}
