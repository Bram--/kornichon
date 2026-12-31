package org.audux.kornichon.intellij.reference

import com.intellij.openapi.util.TextRange
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.audux.kornichon.intellij.index.StepDeclaration
import org.audux.kornichon.intellij.index.stepDeclarationIndex
import org.audux.kornichon.intellij.psi.KornichonStep
import org.audux.kornichon.intellij.psi.enclosingStep

/**
 * Reproduces "Cannot find declaration to go to" for an indented step.
 *
 * The lexer folds a step line's leading indentation into the keyword token, so a [KornichonStep]'s
 * text is e.g. ` And I submit the form`. [KornichonStep.stepText] must skip that indentation before
 * matching the keyword; otherwise the keyword is not stripped and the step text (`And I submit the
 * form`) never matches the declaration (`I submit the form`).
 */
class StepReferenceResolutionTest : BasePlatformTestCase() {
    fun `test strips the keyword from an indented step`() {
        val feature =
            myFixture.configureByText(
                "login.feature",
                """
                Feature: Signing in

                  Scenario: Sign in
                    And I submit the form
                """
                    .trimIndent(),
            )

        val step = PsiTreeUtil.findChildOfType(feature, KornichonStep::class.java)
        assertNotNull("expected a KornichonStep in the feature file", step)
        assertEquals("I submit the form", step!!.stepText)
        assertEquals(
            "I submit the form",
            feature.text.substring(step.stepTextOffset, step.stepTextOffset + step.stepText.length),
        )
    }

    fun `test resolves an indented literal step to its declaration`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                When("I submit the form") { }
            }
            """
                .trimIndent(),
        )
        val feature =
            myFixture.configureByText(
                "login.feature",
                """
                Feature: Signing in

                  Scenario: Sign in
                    And I submit the form
                """
                    .trimIndent(),
            )

        val step = PsiTreeUtil.findChildOfType(feature, KornichonStep::class.java)
        assertNotNull("expected a KornichonStep in the feature file", step)
        val start = step!!.stepTextOffset - step.textOffset
        val reference =
            StepReference(step, TextRange(start, start + step.stepText.length), step.stepText)
        val targets = reference.multiResolve(false).mapNotNull { it.element }
        assertTrue("expected at least one resolve target, got none", targets.isNotEmpty())
    }

    /**
     * Looks the reference up at the caret, as "Go to Declaration" does, rather than constructing a
     * [StepReference] by hand. This guards the wiring between [KornichonStep] and
     * [StepReferenceContributor].
     */
    fun `test finds a resolvable reference at the caret`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                When("I have {string} items") { }
            }
            """
                .trimIndent(),
        )
        val feature =
            myFixture.configureByText(
                "items.feature",
                """
                Feature: Items

                  Scenario: Count items
                    When I ha<caret>ve "three" items
                """
                    .trimIndent(),
            )

        val reference = feature.findReferenceAt(myFixture.caretOffset)
        assertNotNull("expected a reference at the caret", reference)
        val target = reference!!.resolve()
        assertNotNull("expected the reference to resolve", target)
        assertEquals("Steps.kt", target!!.containingFile.name)
    }

    /**
     * Completion inserts the returned variant verbatim, and step matching is case-sensitive, so the
     * original casing of the declared expression must be preserved. The index stores lower-cased
     * keys, so this guards against completion offering `i have {int} items` for a declaration of `I
     * have {int} items`.
     */
    fun `test completion variants preserve the declared casing`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                Given("I have {int} items") { }
            }
            """
                .trimIndent(),
        )

        val expressions =
            stepDeclarationIndex.allExpressions(
                project,
                GlobalSearchScope.projectScope(project),
            )
        assertTrue(
            "expected the original-cased expression, got $expressions",
            expressions.contains("I have {int} items"),
        )
    }

    fun `test completion variants include declared expressions`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                Given("I have {int} items") { }
            }
            """
                .trimIndent(),
        )
        val feature =
            myFixture.configureByText(
                "items.feature",
                """
                Feature: Items

                  Scenario: Count
                    Given I have 3 items
                """
                    .trimIndent(),
            )
        val step = PsiTreeUtil.findChildOfType(feature, KornichonStep::class.java)
        assertNotNull("expected a KornichonStep in the feature file", step)
        val start = step!!.stepTextOffset - step.textOffset
        val reference =
            StepReference(step, TextRange(start, start + step.stepText.length), step.stepText)
        val variants = reference.variants.map { it.toString() }
        assertTrue(
            "expected the declared expression, got $variants",
            variants.contains("I have {int} items"),
        )
    }

    fun `test unresolved step has no resolve targets`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                Given("I have {int} items") { }
            }
            """
                .trimIndent(),
        )
        val feature =
            myFixture.configureByText(
                "items.feature",
                """
                Feature: Items

                  Scenario: Count
                    Given I have many items
                """
                    .trimIndent(),
            )
        val step = PsiTreeUtil.findChildOfType(feature, KornichonStep::class.java)
        assertNotNull("expected a KornichonStep in the feature file", step)
        val start = step!!.stepTextOffset - step.textOffset
        val reference =
            StepReference(step, TextRange(start, start + step.stepText.length), step.stepText)
        assertTrue(reference.multiResolve(false).isEmpty())
    }

    fun `test enclosing step is found from a child element`() {
        val feature =
            myFixture.configureByText(
                "login.feature",
                """
                Feature: Signing in

                  Scenario: Sign in
                    And I submit the form
                """
                    .trimIndent(),
            )
        val step = PsiTreeUtil.findChildOfType(feature, KornichonStep::class.java)
        assertNotNull("expected a KornichonStep in the feature file", step)
        val child = step!!.firstChild
        assertNotNull("expected a child element", child)
        assertSame(step, child.enclosingStep)
    }

    fun `test scans custom parameter types from project sources`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                parameterType("user", "[a-z]+@example\\.com") { it }
            }
            """
                .trimIndent(),
        )
        val types = stepDeclarationIndex.parameterTypes(project)
        assertTrue("expected the user parameter type, got ${types.keys}", types.containsKey("user"))
        assertEquals("[a-z]+@example\\.com", types.getValue("user").regexp)
    }

    fun `test declaration falls back to the file when offset is out of range`() {
        val file =
            myFixture.configureByText(
                "Steps.kt",
                "val steps = steps<World> { Given(\"x\") { } }",
            )
        val declaration = StepDeclaration.from(file, "x", 10_000)
        assertSame(file, declaration.element)
    }
}
