package org.audux.kornichon.compose

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.compose.screenshots.ScreenshotConfig
import org.audux.kornichon.compose.screenshots.ScreenshotTransport
import org.audux.kornichon.compose.screenshots.captureScreenshotPng
import org.audux.kornichon.compose.screenshots.decodePng
import org.audux.kornichon.expressions.gherkin.GherkinParser

@OptIn(ExperimentalTestApi::class)
class ComposeScenarioRunnerScreenshotTest : ComposeTestBase() {
    private class InMemoryTransport : ScreenshotTransport {
        val files = mutableMapOf<String, ByteArray>()
        val outputs = mutableMapOf<String, ByteArray>()

        override suspend fun read(path: String): ByteArray? = files[path]

        override suspend fun write(path: String, bytes: ByteArray) {
            files[path] = bytes
        }

        override suspend fun writeOutput(path: String, bytes: ByteArray) {
            outputs[path] = bytes
        }
    }

    private val feature =
        GherkinParser.parse(
            """
            @screenshot
            Feature: Greeting
              Scenario: Show greeting
                Given the greeting is shown
                Then the greeting reads "Hello"
            """
                .trimIndent(),
        )

    private val registry = composeSteps {
        Given("the greeting is shown") {
            composeTest.setContent {
                Text(text = "Hello", modifier = Modifier.testTag("greeting"))
            }
        }
        Then("the greeting reads {string}") { expected: String ->
            composeTest.onNodeWithTag("greeting").assertTextEquals(expected)
        }
    }

    @Test
    fun updateModeWritesGolden(): TestResult {
        val transport = InMemoryTransport()
        val config =
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                update = true,
                transport = transport,
            )
        return ComposeScenarioRunner(registry, config).run(feature) { results ->
            assertEquals(1, results.size)
            assertTrue(transport.files.containsKey("test/greeting.png"))
            assertTrue(transport.files.getValue("test/greeting.png").isNotEmpty())
        }
    }

    @Test
    fun featureWithoutScreenshotTagDoesNotCapture(): TestResult {
        val transport = InMemoryTransport()
        val config =
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                update = true,
                transport = transport,
            )
        val untagged =
            GherkinParser.parse(
                """
                Feature: Greeting
                  Scenario: Show greeting
                    Given the greeting is shown
                """
                    .trimIndent(),
            )
        return ComposeScenarioRunner(registry, config).run(untagged) { results ->
            assertEquals(1, results.size)
            assertTrue(transport.files.isEmpty())
        }
    }

    @Test
    fun compareModePassesWithMatchingGolden(): TestResult {
        val transport = InMemoryTransport()
        return runComposeUiTest {
            setContent { Text(text = "Hello", modifier = Modifier.testTag("greeting")) }
            transport.files["test/greeting.png"] = captureScreenshotPng()
        }
            .thenRun {
                val config =
                    ScreenshotConfig(
                        directory = "goldens",
                        platform = "test",
                        transport = transport,
                    )
                ComposeScenarioRunner(registry, config).run(feature) { results ->
                    assertEquals(1, results.size)
                    assertTrue(transport.outputs.isEmpty())
                }
            }
    }

    @Test
    fun capturesAndDecodesScreenshot(): TestResult {
        return runComposeUiTest {
            setContent { Text(text = "Hello", modifier = Modifier.testTag("greeting")) }
            val image = decodePng(captureScreenshotPng())
            assertTrue(image.width > 0)
            assertTrue(image.height > 0)
        }
    }
}
