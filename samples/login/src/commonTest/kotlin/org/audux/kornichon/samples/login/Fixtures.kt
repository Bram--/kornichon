package org.audux.kornichon.samples.login

/** A tiny in-memory user directory used by the sample's step definitions. */
public object Fixtures {
    private val users: Map<String, Pair<String, String>> =
        mapOf(
            "alice@example.com" to ("Alice" to "wonderland"),
            "bob@example.com" to ("Bob" to "builder"),
        )

    /** Returns the password for [email], or `null` if the user is unknown. */
    public fun passwordFor(email: String): String? = users[email]?.second

    /** Returns the display name for [email], or `null` if the user is unknown. */
    public fun user(email: String): String? = users[email]?.first
}
