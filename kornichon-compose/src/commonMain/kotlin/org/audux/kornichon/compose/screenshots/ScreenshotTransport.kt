package org.audux.kornichon.compose.screenshots

/**
 * Reads and writes screenshot files.
 *
 * Implementations map relative paths such as `androidHost/signing-in.png` to a concrete storage
 * location. Host targets use the filesystem, wasmJs uses the Karma middleware, and Android device
 * tests use the device's external files directory.
 */
public interface ScreenshotTransport {
    /**
     * Reads the file at [path], or returns `null` when it does not exist.
     *
     * @param path the path relative to the golden screenshot directory.
     */
    public suspend fun read(path: String): ByteArray?

    /**
     * Writes [bytes] to the golden file at [path], creating parent directories as needed.
     *
     * @param path the path relative to the golden screenshot directory.
     * @param bytes the PNG bytes to write.
     */
    public suspend fun write(path: String, bytes: ByteArray)

    /**
     * Writes [bytes] to a diagnostic output file at [path], such as an actual or diff image.
     *
     * The default implementation does nothing, so transports that cannot write diagnostics still
     * work.
     *
     * @param path the path relative to the output directory.
     * @param bytes the PNG bytes to write.
     */
    public suspend fun writeOutput(path: String, bytes: ByteArray) {}
}
