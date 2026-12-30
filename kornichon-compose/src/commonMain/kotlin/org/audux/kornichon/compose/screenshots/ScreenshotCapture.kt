package org.audux.kornichon.compose.screenshots

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi

/** Captures the root of the active Compose UI test as a PNG. */
@OptIn(ExperimentalTestApi::class)
internal expect fun ComposeUiTest.captureScreenshotPng(): ByteArray
