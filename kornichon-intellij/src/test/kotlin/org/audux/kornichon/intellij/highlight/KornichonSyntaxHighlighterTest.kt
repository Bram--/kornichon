package org.audux.kornichon.intellij.highlight

import com.intellij.openapi.editor.colors.TextAttributesKey
import org.audux.kornichon.intellij.lexer.KornichonLexer
import org.audux.kornichon.intellij.lexer.KornichonTokenTypes
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KornichonSyntaxHighlighterTest {
    private val highlighter = KornichonSyntaxHighlighter()

    @Test
    fun `uses the Kornichon lexer`() {
        assertTrue(highlighter.highlightingLexer is KornichonLexer)
    }

    @Test
    fun `maps keyword tokens`() {
        for (type in
            listOf(
                KornichonTokenTypes.FEATURE_KEYWORD,
                KornichonTokenTypes.RULE_KEYWORD,
                KornichonTokenTypes.BACKGROUND_KEYWORD,
                KornichonTokenTypes.SCENARIO_KEYWORD,
                KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD,
                KornichonTokenTypes.EXAMPLES_KEYWORD,
            )) {
            assertArrayEquals(
                arrayOf(KornichonHighlighting.KEYWORD),
                highlighter.getTokenHighlights(type),
            )
        }
    }

    @Test
    fun `maps step and content tokens`() {
        assertArrayEquals(
            arrayOf(KornichonHighlighting.STEP_KEYWORD),
            highlighter.getTokenHighlights(KornichonTokenTypes.STEP_KEYWORD),
        )
        assertArrayEquals(
            arrayOf(KornichonHighlighting.STEP_TEXT),
            highlighter.getTokenHighlights(KornichonTokenTypes.STEP_TEXT),
        )
        assertArrayEquals(
            arrayOf(KornichonHighlighting.TAG),
            highlighter.getTokenHighlights(KornichonTokenTypes.TAG),
        )
        assertArrayEquals(
            arrayOf(KornichonHighlighting.COMMENT),
            highlighter.getTokenHighlights(KornichonTokenTypes.COMMENT),
        )
        assertArrayEquals(
            arrayOf(KornichonHighlighting.TABLE_ROW),
            highlighter.getTokenHighlights(KornichonTokenTypes.TABLE_ROW),
        )
        assertArrayEquals(
            arrayOf(KornichonHighlighting.DOC_STRING),
            highlighter.getTokenHighlights(KornichonTokenTypes.DOC_STRING),
        )
        assertArrayEquals(
            arrayOf(KornichonHighlighting.TEXT),
            highlighter.getTokenHighlights(KornichonTokenTypes.TEXT),
        )
    }

    @Test
    fun `returns empty highlights for unknown tokens`() {
        assertArrayEquals(
            TextAttributesKey.EMPTY_ARRAY,
            highlighter.getTokenHighlights(KornichonTokenTypes.EOL),
        )
    }
}
