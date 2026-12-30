package org.audux.kornichon.compose.screenshots

import android.os.Build

public actual fun screenshotPlatform(): String =
    if (Build.FINGERPRINT.lowercase() == "robolectric") "androidHost" else "androidDevice"
