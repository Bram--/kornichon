package org.audux.kornichon.samples.login

import kotlin.test.Test
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.ConsoleReporter
import org.audux.kornichon.compose.ComposeScenarioRunner
import org.audux.kornichon.compose.screenshots.ScreenshotConfig
import org.audux.kornichon.compose.screenshots.screenshotPlatform
import org.audux.kornichon.expressions.gherkin.GherkinParser

class LoginFeatureTest : SampleComposeTestBase() {
    @Test
    fun runsTheLoginFeature(): TestResult {
        val feature = GherkinParser.parse(Features.Login)
        // The browser resolves the default font from the host OS, so wasmJs rendering differs
        // between macOS and Linux. Allow a larger tolerance there; the other platforms render
        // deterministically.
        val isWasmJs = screenshotPlatform() == "wasmJs"
        val runner =
            ComposeScenarioRunner(
                loginSteps,
                ScreenshotConfig(
                    directory = Screenshots.DIRECTORY,
                    outputDirectory = Screenshots.OUTPUT_DIRECTORY,
                    update = Screenshots.UPDATE,
                    tag = Screenshots.TAG,
                    // Device rendering can differ slightly between runs (for example a fading
                    // button ripple), so allow a small tolerance.
                    maxChannelDelta = 40,
                    maxDifferentPixelRatio = if (isWasmJs) 0.05 else 0.001,
                ),
            )
        return runner.runOrThrow(feature, reporter = ConsoleReporter())
    }
}
