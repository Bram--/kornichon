package org.audux.kornichon.samples.login

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.audux.kornichon.compose.composeSteps

/**
 * The sample's user-defined steps. These live in the sample, never in the published library.
 *
 * The `{user}` parameter type is also user-defined: it resolves an email to a known user.
 */
@OptIn(ExperimentalTestApi::class)
val loginSteps = composeSteps {
    parameterType("user", "[a-z]+@example\\.com") { Fixtures.user(it) }

    Given("the login screen is shown") {
        composeTest.setContent {
            LoginScreen(
                onSignIn = { email, password ->
                    val user = Fixtures.user(email)
                    if (user != null && Fixtures.passwordFor(email) == password) {
                        "Welcome, $user"
                    } else {
                        null
                    }
                },
            )
        }
    }

    When("I enter the email {string}") { email: String ->
        composeTest.onNodeWithTag(LoginTags.EMAIL).performTextInput(email)
    }

    When("I enter the password {string}") { password: String ->
        composeTest.onNodeWithTag(LoginTags.PASSWORD).performTextInput(password)
    }

    When("I submit the form") {
        composeTest.onNodeWithTag(LoginTags.SUBMIT).performClick()
    }

    Then("I see the greeting {string}") { greeting: String ->
        composeTest.onNodeWithTag(LoginTags.GREETING).assertTextEquals(greeting)
    }

    Then("I see the error {string}") { error: String ->
        composeTest.onNodeWithTag(LoginTags.ERROR).assertTextEquals(error)
    }
}
