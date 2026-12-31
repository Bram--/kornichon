package org.audux.kornichon.compose.screenshots

import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

public actual fun defaultScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport =
    defaultScreenshotTransport(goldenDirectory, outputDirectory, Build.FINGERPRINT)

internal fun defaultScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
    fingerprint: String?,
): ScreenshotTransport =
    if (isRobolectric(fingerprint)) {
        AndroidFileScreenshotTransport(goldenDirectory, outputDirectory)
    } else {
        AndroidDeviceScreenshotTransport()
    }

internal actual fun createFileScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport = AndroidFileScreenshotTransport(goldenDirectory, outputDirectory)

internal fun isRobolectric(fingerprint: String?): Boolean =
    fingerprint?.lowercase() == "robolectric"

private class AndroidFileScreenshotTransport(
    private val goldenDirectory: String,
    private val outputDirectory: String,
) : ScreenshotTransport {
    override suspend fun read(path: String): ByteArray? {
        val file = File(goldenDirectory, path)
        return if (file.isFile) file.readBytes() else null
    }

    override suspend fun write(path: String, bytes: ByteArray) {
        val file = File(goldenDirectory, path)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    override suspend fun writeOutput(path: String, bytes: ByteArray) {
        val file = File(outputDirectory, path)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }
}

/**
 * Stores screenshots in the app's external media directory on a real Android device.
 *
 * The media directory is writable without storage permissions and survives the test APK being
 * uninstalled after the test run, so the Gradle plugin's `pullScreenshotsFromDevice` task can still
 * read the output. The `pushScreenshotsToDevice` and `pullScreenshotsFromDevice` tasks sync the
 * host golden and output directories with this location over `adb`.
 */
private class AndroidDeviceScreenshotTransport : ScreenshotTransport {
    // `getExternalMediaDirs` is deprecated on API 37 but remains the only app-scoped directory
    // that is writable without permissions and survives the test APK being uninstalled.
    @Suppress("DEPRECATION")
    private val root: File by lazy {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val external =
            context.getExternalMediaDirs().firstOrNull()
                ?: error("External media directory is not available on this device")
        File(external, "kornichon-screenshots")
    }

    private val goldenDirectory: File
        get() = File(root, "golden")

    private val outputDirectory: File
        get() = File(root, "output")

    override suspend fun read(path: String): ByteArray? {
        val file = File(goldenDirectory, path)
        return if (file.isFile) file.readBytes() else null
    }

    override suspend fun write(path: String, bytes: ByteArray) {
        val file = File(goldenDirectory, path)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    override suspend fun writeOutput(path: String, bytes: ByteArray) {
        val file = File(outputDirectory, path)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }
}
