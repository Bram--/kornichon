package org.audux.kornichon.intellij.lexer

import com.intellij.psi.tree.IElementType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit tests for [KornichonLexer]. These do not need a running IDE. */
class KornichonLexerTest {
    private fun tokenize(source: String): List<Pair<IElementType, String>> {
        val lexer = KornichonLexer()
        lexer.start(source)
        val tokens = mutableListOf<Pair<IElementType, String>>()
        while (lexer.tokenType != null) {
            val type = lexer.tokenType ?: break
            tokens += type to source.substring(lexer.tokenStart, lexer.tokenEnd)
            lexer.advance()
        }
        return tokens
    }

    @Test
    fun `classifies a feature keyword`() {
        val tokens = tokenize("Feature: Sample")
        assertEquals(KornichonTokenTypes.FEATURE_KEYWORD, tokens.first().first)
        assertEquals("Feature:", tokens.first().second)
    }

    @Test
    fun `classifies a step keyword and text`() {
        val tokens = tokenize("Given I have 3 items")
        assertEquals(KornichonTokenTypes.STEP_KEYWORD, tokens[0].first)
        assertEquals("Given", tokens[0].second)
        assertEquals(KornichonTokenTypes.STEP_TEXT, tokens[1].first)
        assertEquals(" I have 3 items", tokens[1].second)
    }

    @Test
    fun `classifies each step keyword and its text`() {
        for (keyword in listOf("Given", "When", "Then", "And", "But")) {
            val tokens = tokenize("$keyword something")
            assertEquals(KornichonTokenTypes.STEP_KEYWORD, tokens[0].first)
            assertEquals(keyword, tokens[0].second)
            assertEquals(KornichonTokenTypes.STEP_TEXT, tokens[1].first)
            assertEquals(" something", tokens[1].second)
        }
    }

    @Test
    fun `does not treat a non-step line as step text`() {
        val tokens = tokenize("Feature: Sample")
        assertEquals(KornichonTokenTypes.FEATURE_KEYWORD, tokens[0].first)
        assertEquals(KornichonTokenTypes.TEXT, tokens[1].first)
    }

    @Test
    fun `classifies tags and comments`() {
        assertEquals(KornichonTokenTypes.TAG, tokenize("@smoke").first().first)
        assertEquals(KornichonTokenTypes.COMMENT, tokenize("# note").first().first)
    }

    @Test
    fun `classifies table rows`() {
        assertEquals(KornichonTokenTypes.TABLE_ROW, tokenize("| a | b |").first().first)
    }

    @Test
    fun `classifies a step keyword followed by a tab`() {
        val tokens = tokenize("Given\tI have 3 items")
        assertEquals(KornichonTokenTypes.STEP_KEYWORD, tokens[0].first)
        assertEquals("Given", tokens[0].second)
        assertEquals(KornichonTokenTypes.STEP_TEXT, tokens[1].first)
    }

    @Test
    fun `classifies a bare step keyword at end of line`() {
        val tokens = tokenize("Given")
        assertEquals(KornichonTokenTypes.STEP_KEYWORD, tokens[0].first)
        assertEquals("Given", tokens[0].second)
    }

    @Test
    fun `does not treat a word starting with a step keyword as a step`() {
        val tokens = tokenize("Android is a platform")
        assertEquals(KornichonTokenTypes.TEXT, tokens.first().first)
    }

    @Test
    fun `classifies scenario outline keyword`() {
        val tokens = tokenize("Scenario Outline: outline")
        assertEquals(KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD, tokens.first().first)
    }

    @Test
    fun `classifies rule and example keywords`() {
        assertEquals(KornichonTokenTypes.RULE_KEYWORD, tokenize("Rule: A rule").first().first)
        assertEquals(
            KornichonTokenTypes.SCENARIO_KEYWORD,
            tokenize("Example: One").first().first,
        )
    }

    @Test
    fun `classifies star step keyword`() {
        val tokens = tokenize("* I have 3 items")
        assertEquals(KornichonTokenTypes.STEP_KEYWORD, tokens[0].first)
        assertEquals("*", tokens[0].second)
        assertEquals(KornichonTokenTypes.STEP_TEXT, tokens[1].first)
    }

    @Test
    fun `classifies doc string fences and content`() {
        val source = "Given a doc string\n  \"\"\"json\n  {\"a\": 1}\n  \"\"\"\n"
        val docTokens = tokenize(source).filter { it.first == KornichonTokenTypes.DOC_STRING }
        assertEquals(3, docTokens.size)
        assertEquals("  \"\"\"json", docTokens[0].second)
        assertEquals("  {\"a\": 1}", docTokens[1].second)
        assertEquals("  \"\"\"", docTokens[2].second)
    }

    @Test
    fun `classifies backtick doc strings`() {
        val source = "Given a doc string\n  ```\n  hello\n  ```\n"
        val docTokens = tokenize(source).filter { it.first == KornichonTokenTypes.DOC_STRING }
        assertEquals(3, docTokens.size)
    }

    @Test
    fun `emits an EOL token for each newline`() {
        val tokens = tokenize("Feature: Sample\nGiven a step")
        val eol = tokens.first { it.first == KornichonTokenTypes.EOL }
        assertEquals("\n", eol.second)
    }

    @Test
    fun `covers the whole buffer with no zero-length tokens`() {
        val source = "Feature: Sample\n\nGiven I have 3 items\n"
        val lexer = KornichonLexer()
        lexer.start(source)
        var covered = 0
        while (lexer.tokenType != null) {
            val length = lexer.tokenEnd - lexer.tokenStart
            assert(length > 0) { "zero-length token ${lexer.tokenType}" }
            covered += length
            lexer.advance()
        }
        assertEquals(source.length, covered)
    }

    @Test
    fun `classifies background and examples keywords`() {
        assertEquals(
            KornichonTokenTypes.BACKGROUND_KEYWORD,
            tokenize("Background:").first().first,
        )
        assertEquals(KornichonTokenTypes.EXAMPLES_KEYWORD, tokenize("Examples:").first().first)
        assertEquals(KornichonTokenTypes.EXAMPLES_KEYWORD, tokenize("Scenarios:").first().first)
    }

    @Test
    fun `classifies scenario template keyword`() {
        assertEquals(
            KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD,
            tokenize("Scenario Template: outline").first().first,
        )
    }

    @Test
    fun `matches keywords case-insensitively`() {
        assertEquals(KornichonTokenTypes.FEATURE_KEYWORD, tokenize("feature: Sample").first().first)
        assertEquals(KornichonTokenTypes.STEP_KEYWORD, tokenize("given something").first().first)
    }

    @Test
    fun `closes a doc string with trailing whitespace`() {
        val source = "Given a doc string\n  \"\"\"\n  hello\n  \"\"\"  \n"
        val docTokens = tokenize(source).filter { it.first == KornichonTokenTypes.DOC_STRING }
        assertEquals(3, docTokens.size)
    }

    @Test
    fun `reports zero state`() {
        val lexer = KornichonLexer()
        lexer.start("Feature: Sample")
        assertEquals(0, lexer.state)
    }

    @Test
    fun `lexes from a non-zero start offset`() {
        val source = "xxFeature: Sample"
        val lexer = KornichonLexer()
        lexer.start(source, 2, source.length, 0)
        val tokens = mutableListOf<Pair<IElementType, String>>()
        while (lexer.tokenType != null) {
            val type = lexer.tokenType ?: break
            tokens += type to source.substring(lexer.tokenStart, lexer.tokenEnd)
            lexer.advance()
        }
        assertEquals(KornichonTokenTypes.FEATURE_KEYWORD, tokens.first().first)
        assertEquals("Feature:", tokens.first().second)
    }
}
