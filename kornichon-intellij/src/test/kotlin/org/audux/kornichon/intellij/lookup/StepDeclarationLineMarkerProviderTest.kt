package org.audux.kornichon.intellij.lookup

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class StepDeclarationLineMarkerProviderTest : BasePlatformTestCase() {
    fun `test adds a line marker for a resolved step`() {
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
        assertTrue(myFixture.findAllGutters().isNotEmpty())
    }

    fun `test adds no line marker for an unresolved step`() {
        myFixture.configureByText(
            "login.feature",
            """
            Feature: Signing in
              Scenario: Sign in
                Given I submit the form
            """
                .trimIndent(),
        )
        assertTrue(myFixture.findAllGutters().isEmpty())
    }
}
