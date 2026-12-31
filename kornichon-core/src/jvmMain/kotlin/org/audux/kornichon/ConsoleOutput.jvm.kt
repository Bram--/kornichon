package org.audux.kornichon

import java.io.BufferedWriter
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.OutputStreamWriter

// Gradle's test worker replaces `System.out` with a stream it captures and only re-emits when
// `testLogging.showStandardStreams` is enabled. Writing to the process's real standard output
// (file descriptor 1) bypasses that capture, so the report always reaches the console.
private val rawStdout: BufferedWriter by lazy {
    BufferedWriter(OutputStreamWriter(FileOutputStream(FileDescriptor.out), Charsets.UTF_8))
}

internal actual fun defaultConsoleWriter(): (String) -> Unit = { line ->
    synchronized(rawStdout) {
        rawStdout.write(line)
        rawStdout.newLine()
        rawStdout.flush()
    }
}
