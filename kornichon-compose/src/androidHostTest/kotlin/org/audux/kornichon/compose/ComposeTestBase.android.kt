package org.audux.kornichon.compose

import org.junit.runner.RunWith

/**
 * On Android host tests, Compose UI tests run under Robolectric so the Android framework is
 * available on the JVM.
 */
@RunWith(KornichonRobolectricTestRunner::class)
actual abstract class ComposeTestBase actual constructor()
