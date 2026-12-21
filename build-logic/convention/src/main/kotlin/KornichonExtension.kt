package org.audux.kornichon.buildlogic

/**
 * Per-module opt-ins for the Kornichon convention plugins.
 *
 * `kornichon { jvm = true }` adds the JVM target. `androidNamespace` overrides the
 * namespace derived from the Gradle project name.
 */
open class KornichonExtension {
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
