package org.audux.kornichon.compose.screenshots

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ScreenshotVerifierTest {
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

    private fun verifier(config: ScreenshotConfig) =
        ScreenshotVerifier(config, decode = ::decode, encode = ::encode)

    private fun png(pixel: Int): ByteArray = encode(ScreenshotImage(1, 1, intArrayOf(pixel)))

    private fun encode(image: ScreenshotImage): ByteArray {
        val bytes = ByteArray(2 + image.pixels.size * 4)
        bytes[0] = image.width.toByte()
        bytes[1] = image.height.toByte()
        image.pixels.forEachIndexed { index, pixel ->
            val base = 2 + index * 4
            bytes[base] = (pixel ushr 24).toByte()
            bytes[base + 1] = (pixel ushr 16).toByte()
            bytes[base + 2] = (pixel ushr 8).toByte()
            bytes[base + 3] = pixel.toByte()
        }
        return bytes
    }

    private fun decode(bytes: ByteArray): ScreenshotImage {
        val width = bytes[0].toInt() and 0xFF
        val height = bytes[1].toInt() and 0xFF
        val pixels =
            IntArray(width * height) { index ->
                val base = 2 + index * 4
                ((bytes[base].toInt() and 0xFF) shl 24) or
                    ((bytes[base + 1].toInt() and 0xFF) shl 16) or
                    ((bytes[base + 2].toInt() and 0xFF) shl 8) or
                    (bytes[base + 3].toInt() and 0xFF)
            }
        return ScreenshotImage(width, height, pixels)
    }

    @Test
    fun updateWritesGolden() = runTest {
        val transport = InMemoryTransport()
        val verifier = verifier(config(transport, update = true))
        val bytes = png(0xFF112233.toInt())
        verifier.verify("Signing in", bytes)
        assertContentEquals(bytes, transport.files["test/signing-in.png"])
    }

    @Test
    fun defaultCodecsAreUsedWhenNotProvided() = runTest {
        val transport = InMemoryTransport()
        val verifier = ScreenshotVerifier(config(transport, update = true))
        val bytes = byteArrayOf(1, 2, 3)
        verifier.verify("Signing in", bytes)
        assertContentEquals(bytes, transport.files["test/signing-in.png"])
    }

    @Test
    fun missingGoldenFails() = runTest {
        val transport = InMemoryTransport()
        val verifier = verifier(config(transport))
        val error = assertFailsWith<AssertionError> { verifier.verify("Signing in", png(0)) }
        assertTrue(error.message.orEmpty().contains("Golden screenshot not found"))
        assertTrue(error.message.orEmpty().contains("updateScreenshots"))
    }

    @Test
    fun matchingGoldenPasses() = runTest {
        val transport = InMemoryTransport()
        val bytes = png(0xFF112233.toInt())
        transport.files["test/signing-in.png"] = bytes
        val verifier = verifier(config(transport))
        verifier.verify("Signing in", bytes)
        assertTrue(transport.outputs.isEmpty())
    }

    @Test
    fun mismatchingGoldenFailsAndWritesDiagnostics() = runTest {
        val transport = InMemoryTransport()
        transport.files["test/signing-in.png"] = png(0xFF000000.toInt())
        val verifier = verifier(config(transport))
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
        val verifier = verifier(config(transport))
        val bytes = png(0xFF000000.toInt())
        verifier.recordFailure("Signing in", bytes)
        assertContentEquals(bytes, transport.outputs["failures/test/signing-in.png"])
    }

    @Test
    fun dimensionMismatchReportsDimensions() = runTest {
        val transport = InMemoryTransport()
        transport.files["test/signing-in.png"] =
            encode(ScreenshotImage(1, 1, intArrayOf(0xFF000000.toInt())))
        val verifier = verifier(config(transport))
        val actual = encode(ScreenshotImage(2, 1, intArrayOf(0, 0)))
        val error = assertFailsWith<AssertionError> { verifier.verify("Signing in", actual) }
        assertTrue(error.message.orEmpty().contains("dimensions differ"))
    }

    @Test
    fun mismatchMessageFormatsPixelRatioAsPercent() = runTest {
        val transport = InMemoryTransport()
        transport.files["test/signing-in.png"] =
            encode(
                ScreenshotImage(
                    3,
                    1,
                    intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt()),
                ),
            )
        val verifier = verifier(config(transport))
        val actual =
            encode(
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
