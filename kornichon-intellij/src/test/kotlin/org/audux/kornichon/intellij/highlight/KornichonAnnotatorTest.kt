package org.audux.kornichon.intellij.highlight

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class KornichonAnnotatorTest : BasePlatformTestCase() {
    fun `test warns on an unresolved step`() {
        myFixture.configureByText(
            "login.feature",
            """
            Feature: Signing in
              Scenario: Sign in
                Given I submit the form
            """
                .trimIndent(),
        )
        val warnings =
            myFixture.doHighlighting().filter { it.severity == HighlightSeverity.WARNING }
        assertTrue(warnings.any { it.description == "No matching step declaration" })
    }

    fun `test does not warn on a resolved step`() {
        myFixture.addFileToProject(
            "Steps.kt",
            """
            package sample

            val steps = steps<World> {
                Given("I submit the form") { }
            }
            """
                .trimIndent(),
        )
        myFixture.configureByText(
            "login.feature",
            """
            Feature: Signing in
              Scenario: Sign in
                Given I submit the form
            """
                .trimIndent(),
        )
        val warnings =
            myFixture.doHighlighting().filter { it.severity == HighlightSeverity.WARNING }
        assertTrue(warnings.none { it.description == "No matching step declaration" })
    }

    fun `test ignores an empty step`() {
        myFixture.configureByText(
            "login.feature",
            """
            Feature: Signing in
              Scenario: Sign in
                Given
            """
                .trimIndent(),
        )
        val warnings =
            myFixture.doHighlighting().filter { it.severity == HighlightSeverity.WARNING }
        assertTrue(warnings.none { it.description == "No matching step declaration" })
    }
}
