package org.audux.kornichon.buildlogic

/**
 * Per-module opt-ins for the Kornichon convention plugins.
 *
 * `kornichonLibrary { jvm = true }` adds the JVM target. `androidNamespace` overrides the namespace
 * derived from the Gradle project name.
 *
 * The extension is named `kornichonLibrary` rather than `kornichon` so it does not clash with the
 * published `org.audux.kornichon` Gradle plugin's `kornichon` extension.
 */
open class KornichonLibraryExtension {
    var jvm: Boolean = false
        set(value) {
            field = value
            if (value) onJvmEnabled?.invoke()
        }

    var androidNamespace: String? = null
        set(value) {
            field = value
            if (value != null) onAndroidNamespaceChanged?.invoke(value)
        }

    internal var onJvmEnabled: (() -> Unit)? = null
    internal var onAndroidNamespaceChanged: ((String) -> Unit)? = null
}
