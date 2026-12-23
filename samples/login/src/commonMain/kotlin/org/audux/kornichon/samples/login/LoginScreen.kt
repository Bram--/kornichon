package org.audux.kornichon.samples.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Test tags used by the sample's step definitions. */
public object LoginTags {
    public const val EMAIL: String = "email"
    public const val PASSWORD: String = "password"
    public const val SUBMIT: String = "submit"
    public const val GREETING: String = "greeting"
    public const val ERROR: String = "error"
}

/**
 * A tiny login screen: email, password, submit, and a greeting or error message.
 *
 * The screen is deliberately simple; it exists to demonstrate user-defined steps driving a Compose
 * UI test.
 */
@Composable
public fun LoginScreen(
    onSignIn: (email: String, password: String) -> String?,
    modifier: Modifier = Modifier,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.testTag(LoginTags.EMAIL),
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.testTag(LoginTags.PASSWORD),
        )
        Button(
            onClick = {
                val result = onSignIn(email, password)
                isError = result == null
                message = result ?: "Invalid credentials"
            },
            modifier = Modifier.testTag(LoginTags.SUBMIT),
        ) {
            Text("Sign in")
        }
        message?.let { text ->
            Text(
                text = text,
                modifier = Modifier.testTag(if (isError) LoginTags.ERROR else LoginTags.GREETING),
            )
        }
    }
}
