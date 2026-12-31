package org.audux.kornichon.compose.screenshots

import android.os.Build

public actual fun screenshotPlatform(): String = screenshotPlatform(Build.FINGERPRINT)

internal fun screenshotPlatform(fingerprint: String?): String =
    if (fingerprint?.lowercase() == "robolectric") "androidHost" else "androidDevice"
