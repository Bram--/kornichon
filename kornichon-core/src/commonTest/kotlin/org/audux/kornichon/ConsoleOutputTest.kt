package org.audux.kornichon

import kotlin.test.Test

class ConsoleOutputTest {
    @Test
    fun defaultWriterWritesLines() {
        val write = defaultConsoleWriter()
        write("first line")
        write("second line")
        write("")
    }
}
