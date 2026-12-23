package org.audux.kornichon.compose

/**
 * Base class for Compose UI tests.
 *
 * On Android host tests the actual implementation is annotated with
 * `@RunWith(RobolectricTestRunner::class)` so the Compose UI test environment can run on the JVM.
 * On every other target it is a plain class.
 */
expect abstract class ComposeTestBase()
