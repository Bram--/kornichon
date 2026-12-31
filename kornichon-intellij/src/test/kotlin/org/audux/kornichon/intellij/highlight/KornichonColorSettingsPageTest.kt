package org.audux.kornichon.intellij.highlight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KornichonColorSettingsPageTest {
    private val page = KornichonColorSettingsPage()

    @Test
    fun `exposes display name and descriptors`() {
        assertEquals("Kornichon", page.displayName)
        assertEquals(8, page.attributeDescriptors.size)
        assertEquals(0, page.colorDescriptors.size)
        assertNotNull(page.icon)
    }

    @Test
    fun `exposes additional highlighting tags`() {
        val tags = page.additionalHighlightingTagToDescriptorMap
        assertTrue(tags.containsKey("keyword"))
        assertTrue(tags.containsKey("stepKeyword"))
        assertTrue(tags.containsKey("stepText"))
        assertTrue(tags.containsKey("tag"))
        assertTrue(tags.containsKey("comment"))
        assertTrue(tags.containsKey("tableRow"))
        assertTrue(tags.containsKey("docString"))
    }

    @Test
    fun `exposes a highlighter and demo text`() {
        assertTrue(page.highlighter is KornichonSyntaxHighlighter)
        assertTrue(page.demoText.contains("Feature:"))
    }
}
