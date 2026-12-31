package org.audux.kornichon.compose.screenshots

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class ScreenshotAndroidHostTest {
    @get:Rule val tempFolder = TemporaryFolder()

    @Test
    fun fileTransportReadsWritesAndWritesOutput() = runTest {
        val golden = File(tempFolder.root, "goldens")
        val output = File(tempFolder.root, "output")
        val transport = fileScreenshotTransport(golden.absolutePath, output.absolutePath)

        assertNull(transport.read("test/missing.png"))

        val bytes = byteArrayOf(1, 2, 3)
        transport.write("test/greeting.png", bytes)
        assertContentEquals(bytes, transport.read("test/greeting.png"))

        transport.writeOutput("actual/test/greeting.png", bytes)
        assertContentEquals(bytes, File(output, "actual/test/greeting.png").readBytes())
    }

    @Test
    fun isRobolectricDetectsFingerprint() {
        assertTrue(isRobolectric("robolectric"))
        assertTrue(isRobolectric("Robolectric"))
        assertFalse(isRobolectric("google/sdk"))
        assertFalse(isRobolectric(null))
    }

    @Test
    fun defaultTransportFallsBackToDeviceTransportOnHost() {
        val transport = defaultScreenshotTransport("goldens", "output")
        assertNotNull(transport)
    }

    @Test
    fun defaultTransportUsesFileTransportOnRobolectric() {
        val transport = defaultScreenshotTransport("goldens", "output", "robolectric")
        assertNotNull(transport)
    }

    @Test
    fun screenshotConfigUsesDefaultTransport() {
        val config = ScreenshotConfig(directory = "goldens", platform = "test")
        assertNotNull(config.transport)
    }

    @Test
    fun screenshotPlatformDetectsRobolectric() {
        assertEquals("androidHost", screenshotPlatform("robolectric"))
        assertEquals("androidHost", screenshotPlatform("Robolectric"))
        assertEquals("androidDevice", screenshotPlatform("google/sdk"))
        assertEquals("androidDevice", screenshotPlatform(null))
        assertEquals("androidDevice", screenshotPlatform())
    }
}
