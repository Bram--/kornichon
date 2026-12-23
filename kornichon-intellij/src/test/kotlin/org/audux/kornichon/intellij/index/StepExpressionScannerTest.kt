package org.audux.kornichon.intellij.index

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [StepExpressionScanner]. These do not need a running IDE: the scanner is a plain
 * textual scan so the index can be built without the Kotlin or Java PSI.
 */
class StepExpressionScannerTest {
    @Test
    fun `extracts a single step expression`() {
        val source = """val steps = steps<World> { Given("I have {int} items") { } }"""
        assertEquals(listOf("I have {int} items"), StepExpressionScanner.extract(source))
    }

    @Test
    fun `extracts every step keyword`() {
        val source =
            """
            Given("a given")
            When("a when")
            Then("a then")
            And("an and")
            But("a but")
            """
                .trimIndent()
        assertEquals(
            listOf("a given", "a when", "a then", "an and", "a but"),
            StepExpressionScanner.extract(source),
        )
    }

    @Test
    fun `ignores non-step calls`() {
        val source = """parameterType("user", "[A-Z][a-z]+") { }"""
        assertTrue(StepExpressionScanner.extract(source).isEmpty())
    }

    @Test
    fun `normalises case and surrounding whitespace`() {
        assertEquals(
            "i have {int} items",
            StepExpressionScanner.normalise("  I Have {int} Items  "),
        )
    }

    /**
     * The offset must point at the first character of the expression text, because
     * [StepDeclaration.from] uses it with `PsiFile.findElementAt` to locate the declaring element.
     * If the offset were off by one (e.g. pointing at the opening quote), navigation would land on
     * the wrong element and "Go to Declaration" would report "Cannot find declaration to go to".
     */
    @Test
    fun `offset points at the first character of the expression`() {
        val source = """val steps = steps<World> { Given("I have {int} items") { } }"""
        val match = StepExpressionScanner.findAll(source).single()
        assertEquals("I have {int} items", match.expression)
        assertEquals(
            "I have {int} items",
            source.substring(match.offset, match.offset + match.expression.length),
        )
    }
}
