package org.audux.kornichon.samples.login

/** A tiny in-memory user directory used by the sample's step definitions. */
public object Fixtures {
    private val users: Map<String, String> =
        mapOf(
            "Alice" to "wonderland",
            "Bob" to "builder",
        )

    /** Returns the password for [user], or `null` if the user is unknown. */
    public fun passwordFor(user: String): String? = users[user]

    /** Returns the display name for [user], or `null` if the user is unknown. */
    public fun user(user: String): String? = if (user in users) user else null
}
