package org.audux.kornichon.compose.screenshots

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.audux.kornichon.compose.ComposeTestBase

class ScreenshotVerifierTest : ComposeTestBase() {
    private class InMemoryTransport : ScreenshotTransport {
        val files = mutableMapOf<String, ByteArray>()
        val outputs = mutableMapOf<String, ByteArray>()

        override suspend fun read(path: String): ByteArray? = files[path]

        override suspend fun write(path: String, bytes: ByteArray) {
            files[path] = bytes
        }

        override suspend fun writeOutput(path: String, bytes: ByteArray) {
            outputs[path] = bytes
        }
    }

    private fun config(transport: InMemoryTransport, update: Boolean = false) =
        ScreenshotConfig(
            directory = "goldens",
            outputDirectory = "build/screenshots",
            platform = "test",
            update = update,
            transport = transport,
        )

    private fun png(pixel: Int): ByteArray = encodePng(ScreenshotImage(1, 1, intArrayOf(pixel)))

    @Test
    fun updateWritesGolden() = runTest {
        val transport = InMemoryTransport()
        val verifier = ScreenshotVerifier(config(transport, update = true))
        val bytes = png(0xFF112233.toInt())
        verifier.verify("Signing in", bytes)
        assertContentEquals(bytes, transport.files["test/signing-in.png"])
    }

    @Test
    fun missingGoldenFails() = runTest {
        val transport = InMemoryTransport()
        val verifier = ScreenshotVerifier(config(transport))
        val error = assertFailsWith<AssertionError> { verifier.verify("Signing in", png(0)) }
        assertTrue(error.message.orEmpty().contains("Golden screenshot not found"))
        assertTrue(error.message.orEmpty().contains("updateScreenshots"))
    }

    @Test
    fun matchingGoldenPasses() = runTest {
        val transport = InMemoryTransport()
        val bytes = png(0xFF112233.toInt())
        transport.files["test/signing-in.png"] = bytes
        val verifier = ScreenshotVerifier(config(transport))
        verifier.verify("Signing in", bytes)
        assertTrue(transport.outputs.isEmpty())
    }

    @Test
    fun mismatchingGoldenFailsAndWritesDiagnostics() = runTest {
        val transport = InMemoryTransport()
        transport.files["test/signing-in.png"] = png(0xFF000000.toInt())
        val verifier = ScreenshotVerifier(config(transport))
        val error =
            assertFailsWith<AssertionError> {
                verifier.verify("Signing in", png(0xFFFFFFFF.toInt()))
            }
        assertTrue(error.message.orEmpty().contains("Screenshot mismatch"))
        assertTrue(transport.outputs.containsKey("actual/test/signing-in.png"))
        assertTrue(transport.outputs.containsKey("diff/test/signing-in.png"))
    }

    @Test
    fun recordFailureWritesFailureImage() = runTest {
        val transport = InMemoryTransport()
        val verifier = ScreenshotVerifier(config(transport))
        val bytes = png(0xFF000000.toInt())
        verifier.recordFailure("Signing in", bytes)
        assertContentEquals(bytes, transport.outputs["failures/test/signing-in.png"])
    }

    @Test
    fun dimensionMismatchReportsDimensions() = runTest {
        val transport = InMemoryTransport()
        transport.files["test/signing-in.png"] =
            encodePng(ScreenshotImage(1, 1, intArrayOf(0xFF000000.toInt())))
        val verifier = ScreenshotVerifier(config(transport))
        val actual = encodePng(ScreenshotImage(2, 1, intArrayOf(0, 0)))
        val error = assertFailsWith<AssertionError> { verifier.verify("Signing in", actual) }
        assertTrue(error.message.orEmpty().contains("dimensions differ"))
    }

    @Test
    fun mismatchMessageFormatsPixelRatioAsPercent() = runTest {
        val transport = InMemoryTransport()
        transport.files["test/signing-in.png"] =
            encodePng(
                ScreenshotImage(
                    3,
                    1,
                    intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt()),
                ),
            )
        val verifier = ScreenshotVerifier(config(transport))
        val actual =
            encodePng(
                ScreenshotImage(
                    3,
                    1,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt()),
                ),
            )
        val error = assertFailsWith<AssertionError> { verifier.verify("Signing in", actual) }
        assertTrue(error.message.orEmpty().contains("33.3%"))
    }
}
