package org.audux.kornichon.compose.screenshots

/**
 * The platform subdirectory used for golden screenshots.
 *
 * Returns `androidHost` under Robolectric, `androidDevice` on a real Android device, `ios` on iOS
 * and `wasmJs` in the browser.
 */
public expect fun screenshotPlatform(): String
