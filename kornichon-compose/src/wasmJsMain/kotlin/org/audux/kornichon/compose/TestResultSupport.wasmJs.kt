package org.audux.kornichon.compose

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.Promise
import kotlin.js.unsafeCast
import kotlinx.coroutines.test.TestResult

@OptIn(ExperimentalWasmJsInterop::class)
internal actual fun resolvedTestResult(): TestResult =
    Promise.resolve(Unit.toJsReference()).unsafeCast()

@OptIn(ExperimentalWasmJsInterop::class)
internal actual fun TestResult.thenRun(next: () -> TestResult): TestResult = then { next() }
