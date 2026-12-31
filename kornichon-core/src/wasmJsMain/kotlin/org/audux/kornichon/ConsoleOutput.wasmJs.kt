package org.audux.kornichon

internal actual fun defaultConsoleWriter(): (String) -> Unit = { line -> println(line) }
