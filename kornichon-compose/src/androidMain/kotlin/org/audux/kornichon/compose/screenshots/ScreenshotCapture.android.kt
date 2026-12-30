package org.audux.kornichon.compose.screenshots

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalTestApi::class)
internal actual fun ComposeUiTest.captureScreenshotPng(): ByteArray {
    val bitmap = onRoot().captureToImage().asAndroidBitmap()
    val output = ByteArrayOutputStream()
    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
        "Failed to encode screenshot as PNG"
    }
    return output.toByteArray()
}
