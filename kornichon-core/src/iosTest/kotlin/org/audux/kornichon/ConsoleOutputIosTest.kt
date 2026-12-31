package org.audux.kornichon

import kotlin.test.Test

class ConsoleOutputIosTest {
    @Test
    fun defaultWriterWritesLines() {
        val write = defaultConsoleWriter()
        write("ios line")
        write("")
    }
}
