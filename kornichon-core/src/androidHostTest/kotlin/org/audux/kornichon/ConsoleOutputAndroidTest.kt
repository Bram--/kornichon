package org.audux.kornichon

import kotlin.test.Test

class ConsoleOutputAndroidTest {
    @Test
    fun androidRuntimeWriterUsesPrintln() {
        val write = androidConsoleWriter(isAndroidRuntime = true)
        write("android line")
        write("")
    }

    @Test
    fun hostWriterUsesRawStdout() {
        val write = androidConsoleWriter(isAndroidRuntime = false)
        write("host line")
        write("")
    }

    @Test
    fun defaultWriterWritesLines() {
        val write = defaultConsoleWriter()
        write("default line")
    }
}
