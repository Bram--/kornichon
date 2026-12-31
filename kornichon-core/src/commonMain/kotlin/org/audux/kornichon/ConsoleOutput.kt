package org.audux.kornichon

/**
 * Returns the default line writer used by [ConsoleReporter].
 *
 * On the JVM and on Android host tests this writes to the process's real standard output, so the
 * report is visible even when Gradle captures `System.out`. On other targets it uses `println`.
 */
internal expect fun defaultConsoleWriter(): (String) -> Unit
