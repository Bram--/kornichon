package org.audux.kornichon.intellij.index

import org.audux.kornichon.expressions.ExpressionCompiler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that the expression engine used by the reference contributor matches step text the
 * same way the runtime does. This is the contract that makes IDE navigation correct.
 */
class StepExpressionMatchingTest {
    @Test
    fun `matches a literal step`() {
        val compiled = ExpressionCompiler.compile("I am on the login screen")
        assertNotNull(compiled.match("I am on the login screen"))
        assertNull(compiled.match("I am on the home screen"))
    }

    @Test
    fun `matches a step with an int parameter`() {
        val compiled = ExpressionCompiler.compile("I have {int} items")
        assertNotNull(compiled.match("I have 3 items"))
        assertNull(compiled.match("I have many items"))
    }

    @Test
    fun `matches a step with a string parameter`() {
        val compiled = ExpressionCompiler.compile("I log in as {string}")
        assertNotNull(compiled.match("I log in as \"alice\""))
    }

    @Test
    fun `does not match an unrelated step`() {
        val compiled = ExpressionCompiler.compile("I have {int} items")
        assertFalse(compiled.match("I add 2 items") != null)
    }

    /**
     * The index stores the step *expression* (e.g. `I enter the email {string}`), while a feature
     * file contains the *concrete* step text (e.g. `I enter the email "Alice"`). Resolution must
     * match the concrete text against the indexed expression, not compare the two strings. This
     * guards against the regression where the index was queried with the concrete text and never
     * matched, so "Go to Declaration" reported "Cannot find declaration to go to".
     */
    @Test
    fun `matches concrete feature text against an indexed expression`() {
        val source = """val steps = steps<World> { When("I enter the email {string}") { } }"""
        val indexed = StepExpressionScanner.extract(source)
        assertEquals(listOf("I enter the email {string}"), indexed)

        val concrete = "I enter the email \"Alice\""
        val resolved = indexed.filter { expression ->
            ExpressionCompiler.compile(expression).match(concrete) != null
        }
        assertEquals(listOf("I enter the email {string}"), resolved)
    }

    @Test
    fun `does not resolve concrete text against an unrelated indexed expression`() {
        val source = """val steps = steps<World> { When("I enter the password {string}") { } }"""
        val indexed = StepExpressionScanner.extract(source)

        val concrete = "I enter the email \"Alice\""
        val resolved = indexed.filter { expression ->
            ExpressionCompiler.compile(expression).match(concrete) != null
        }
        assertTrue(resolved.isEmpty())
    }

    /**
     * The index's `matches` helper is what the reference contributor uses. It must agree with the
     * expression engine and must be case-sensitive, because completion inserts the original
     * expression text and the runtime matches case-sensitively.
     */
    @Test
    fun `index matches helper agrees with the expression engine`() {
        val index = StepDeclarationIndex()
        assertTrue(index.matches("I have {int} items", "I have 3 items"))
        assertFalse(index.matches("I have {int} items", "I have many items"))
        assertFalse(index.matches("I have {int} items", "i have 3 items"))
    }

    @Test
    fun `index matches helper returns false for a malformed expression`() {
        val index = StepDeclarationIndex()
        assertFalse(index.matches("I have {unknown} items", "I have 3 items"))
    }
}
