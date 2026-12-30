package org.audux.kornichon.samples.login

import java.io.OutputStream
import java.io.PrintStream
import org.robolectric.RobolectricTestRunner

/**
 * A [RobolectricTestRunner] that hides Robolectric's warning about Android SDKs that require a
 * newer Java version than the build's JDK 17 toolchain.
 */
class KornichonRobolectricTestRunner(klass: Class<*>) : RobolectricTestRunner(klass) {
    private companion object {
        init {
            System.setErr(PrintStream(FilteringOutputStream(System.err), true))
        }
    }
}

private class FilteringOutputStream(private val delegate: PrintStream) : OutputStream() {
    private val line = StringBuilder()

    override fun write(b: Int) {
        if (b == '\n'.code) {
            val text = line.toString()
            line.setLength(0)
            if (!isSuppressed(text)) {
                delegate.println(text)
            }
        } else {
            line.append(b.toChar())
        }
    }

    private fun isSuppressed(text: String): Boolean =
        text.contains("[Robolectric] WARN: Android SDK") &&
            text.contains("Tests won't be run on SDK")
}
