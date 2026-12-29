package org.audux.kornichon.compose

import kotlinx.coroutines.test.TestResult

internal actual fun resolvedTestResult(): TestResult = Unit

internal actual fun TestResult.thenRun(next: () -> TestResult): TestResult = next()
