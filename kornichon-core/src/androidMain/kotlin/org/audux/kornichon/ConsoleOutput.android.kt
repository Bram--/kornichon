package org.audux.kornichon

import java.io.BufferedWriter
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.OutputStreamWriter

// On an Android device `System.out` is redirected to logcat, while file descriptor 1 is usually
// `/dev/null`. Host tests (Robolectric) run on a JVM where Gradle captures `System.out`, so write
// to the process's real standard output there.
private val isAndroidRuntime: Boolean =
    System.getProperty("java.vm.name").orEmpty().contains("Dalvik", ignoreCase = true)

private val rawStdout: BufferedWriter by lazy {
    BufferedWriter(OutputStreamWriter(FileOutputStream(FileDescriptor.out), Charsets.UTF_8))
}

internal actual fun defaultConsoleWriter(): (String) -> Unit =
    androidConsoleWriter(isAndroidRuntime)

internal fun androidConsoleWriter(isAndroidRuntime: Boolean): (String) -> Unit =
    if (isAndroidRuntime) {
        { line -> println(line) }
    } else {
        { line ->
            synchronized(rawStdout) {
                rawStdout.write(line)
                rawStdout.newLine()
                rawStdout.flush()
            }
        }
    }
