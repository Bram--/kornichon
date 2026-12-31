package org.audux.kornichon

import kotlin.test.Test

class ConsoleOutputJvmTest {
    @Test
    fun defaultWriterWritesToRawStdout() {
        val write = defaultConsoleWriter()
        write("jvm line")
        write("")
        write("unicode: \u2714")
    }
}
