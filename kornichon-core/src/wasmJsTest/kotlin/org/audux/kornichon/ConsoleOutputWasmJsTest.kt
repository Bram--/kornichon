package org.audux.kornichon

import kotlin.test.Test

class ConsoleOutputWasmJsTest {
    @Test
    fun defaultWriterWritesLines() {
        val write = defaultConsoleWriter()
        write("wasm line")
        write("")
    }
}
