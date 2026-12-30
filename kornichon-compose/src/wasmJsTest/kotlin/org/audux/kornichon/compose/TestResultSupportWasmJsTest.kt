package org.audux.kornichon.compose

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult

class TestResultSupportWasmJsTest {
    @Test
    fun resolvedTestResultRunsChainedBlock(): TestResult {
        var ran = false
        return resolvedTestResult()
            .thenRun {
                ran = true
                resolvedTestResult()
            }
            .thenRun {
                assertTrue(ran, "thenRun did not run the next block")
                resolvedTestResult()
            }
    }

    @Test
    fun thenRunChainsBlocksInOrder(): TestResult {
        val order = mutableListOf<String>()
        return resolvedTestResult()
            .thenRun {
                order += "first"
                resolvedTestResult()
            }
            .thenRun {
                order += "second"
                resolvedTestResult()
            }
            .thenRun {
                order += "third"
                assertEquals(listOf("first", "second", "third"), order)
                resolvedTestResult()
            }
    }
}
