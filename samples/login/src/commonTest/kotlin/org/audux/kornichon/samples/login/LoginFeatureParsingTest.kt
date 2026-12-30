package org.audux.kornichon.samples.login

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.GherkinParser

/**
 * Pure-logic tests for the sample that run on every target, including the Android host. The
 * UI-driving test lives in [LoginFeatureTest] and runs on Android host, iOS, wasmJs and devices.
 */
class LoginFeatureParsingTest {
    @Test
    fun parsesTheLoginFeature() {
        val feature = GherkinParser.parse(Features.Login)
        assertEquals("Signing in", feature.name)
        assertEquals(1, feature.background?.steps?.size)
        assertEquals(2, feature.scenarios.size)
        assertTrue(feature.outlines.isEmpty())
        val rule = feature.rules.single()
        assertEquals("The login form", rule.name)
        assertEquals(1, rule.scenarios.size)
        val outline = rule.outlines.single()
        assertEquals(2, outline.examples.size)
        assertEquals(listOf("known"), outline.examples[0].tags)
        assertEquals(listOf("other"), outline.examples[1].tags)
    }

    @Test
    fun resolvesKnownUsers() {
        assertEquals("Alice", Fixtures.user("alice@example.com"))
        assertEquals("wonderland", Fixtures.passwordFor("alice@example.com"))
        assertTrue(Fixtures.user("mallory@example.com") == null)
    }
}
