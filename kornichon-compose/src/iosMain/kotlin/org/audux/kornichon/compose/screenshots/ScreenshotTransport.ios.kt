package org.audux.kornichon.compose.screenshots

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fwrite
import platform.posix.mkdir

public actual fun defaultScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport = fileScreenshotTransport(goldenDirectory, outputDirectory)

internal actual fun createFileScreenshotTransport(
    goldenDirectory: String,
    outputDirectory: String,
): ScreenshotTransport = IosFileScreenshotTransport(goldenDirectory, outputDirectory)

@OptIn(ExperimentalForeignApi::class)
private class IosFileScreenshotTransport(
    private val goldenDirectory: String,
    private val outputDirectory: String,
) : ScreenshotTransport {
    override suspend fun read(path: String): ByteArray? {
        val fullPath = join(goldenDirectory, path)
        val file = fopen(fullPath, "rb") ?: return null
        try {
            val chunks = mutableListOf<ByteArray>()
            val buffer = ByteArray(8192)
            while (true) {
                val count = buffer.usePinned { pinned ->
                    fread(pinned.addressOf(0), 1uL, buffer.size.toULong(), file)
                }
                if (count == 0uL) break
                chunks += buffer.copyOf(count.toInt())
            }
            return if (chunks.isEmpty()) ByteArray(0)
            else chunks.reduce { acc, bytes -> acc + bytes }
        } finally {
            fclose(file)
        }
    }

    override suspend fun write(path: String, bytes: ByteArray) {
        val fullPath = join(goldenDirectory, path)
        ensureParentDirectory(fullPath)
        writeBytes(fullPath, bytes)
    }

    override suspend fun writeOutput(path: String, bytes: ByteArray) {
        val fullPath = join(outputDirectory, path)
        ensureParentDirectory(fullPath)
        writeBytes(fullPath, bytes)
    }

    private fun writeBytes(path: String, bytes: ByteArray) {
        val file = fopen(path, "wb") ?: error("Failed to open '$path' for writing")
        try {
            bytes.usePinned { pinned ->
                val written = fwrite(pinned.addressOf(0), 1uL, bytes.size.toULong(), file)
                check(written == bytes.size.toULong()) {
                    "Failed to write all bytes to '$path'"
                }
            }
        } finally {
            fclose(file)
        }
    }

    private fun ensureParentDirectory(path: String) {
        val parent = path.substringBeforeLast('/', missingDelimiterValue = "")
        if (parent.isEmpty()) return
        mkdirs(parent)
    }

    private fun mkdirs(path: String) {
        val parts = path.split('/')
        var current = if (path.startsWith("/")) "/" else ""
        for (part in parts) {
            if (part.isEmpty()) continue
            current = if (current.isEmpty() || current == "/") "$current$part" else "$current/$part"
            mkdir(current, 0x1EDu)
        }
    }

    private fun join(root: String, path: String): String =
        if (root.endsWith("/")) "$root$path" else "$root/$path"
}
