package org.audux.kornichon.compose

import kotlinx.coroutines.test.TestResult

/**
 * Returns a [TestResult] that has already completed.
 *
 * On JVM and Native [TestResult] is [Unit], so this is a no-op. On wasmJs it is a resolved
 * `Promise`.
 */
internal expect fun resolvedTestResult(): TestResult

/**
 * Runs [next] after this [TestResult] completes and returns a [TestResult] that completes when
 * [next] completes.
 *
 * On JVM and Native [TestResult] is [Unit], so [next] runs immediately. On wasmJs the returned
 * `Promise` is chained to the one returned by [next].
 */
internal expect fun TestResult.thenRun(next: () -> TestResult): TestResult
