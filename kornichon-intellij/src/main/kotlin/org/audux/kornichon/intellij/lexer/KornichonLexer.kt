package org.audux.kornichon.intellij.lexer

import com.intellij.lexer.LexerBase
import com.intellij.psi.tree.IElementType

/**
 * A line-oriented lexer for Kornichon Gherkin files.
 *
 * Each line is classified by its leading token: a keyword (`Feature:`, `Rule:`, `Scenario:`,
 * `Given`, …), a tag, a comment, a table row, a doc string, or plain text. The lexer emits one
 * token per line segment plus an [KornichonTokenTypes.EOL] token, which keeps the annotator and
 * reference contributor simple.
 */
public class KornichonLexer : LexerBase() {
    private var buffer: CharSequence = ""
    private var endOffset: Int = 0
    private var tokenStart: Int = 0
    private var tokenEnd: Int = 0
    private var tokenType: IElementType? = null

    /**
     * True when the previous token was a step keyword, so the remainder of the line is the step
     * text and must be emitted as [KornichonTokenTypes.STEP_TEXT] rather than plain text.
     */
    private var afterStepKeyword: Boolean = false

    /** The delimiter of the doc string currently being lexed, or `null` outside a doc string. */
    private var docStringDelimiter: String? = null

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        this.buffer = buffer
        this.endOffset = endOffset
        this.tokenStart = startOffset
        this.tokenEnd = startOffset
        this.tokenType = null
        this.afterStepKeyword = false
        this.docStringDelimiter = null
        advance()
    }

    override fun getState(): Int = 0

    override fun getTokenType(): IElementType? = tokenType

    override fun getTokenStart(): Int = tokenStart

    override fun getTokenEnd(): Int = tokenEnd

    override fun getBufferSequence(): CharSequence = buffer

    override fun getBufferEnd(): Int = endOffset

    override fun advance() {
        tokenStart = tokenEnd
        if (tokenStart >= endOffset) {
            tokenType = null
            return
        }

        // A newline is always emitted as its own EOL token so the token stream covers the whole
        // buffer. Without this the platform's incremental lexer sees a gap and highlighting breaks.
        if (buffer[tokenStart] == '\n') {
            tokenType = KornichonTokenTypes.EOL
            tokenEnd = tokenStart + 1
            return
        }

        // The remainder of a step line is the step text, not a new line.
        if (afterStepKeyword) {
            afterStepKeyword = false
            val lineEnd = findLineEnd(tokenStart)
            tokenType = KornichonTokenTypes.STEP_TEXT
            tokenEnd = lineEnd
            return
        }

        val lineEnd = findLineEnd(tokenStart)
        val line = buffer.subSequence(tokenStart, lineEnd).toString()
        val trimmed = line.trimStart()
        val leading = line.length - trimmed.length

        val activeDocString = docStringDelimiter
        if (activeDocString != null) {
            tokenType = KornichonTokenTypes.DOC_STRING
            tokenEnd = lineEnd
            if (trimmed.trimEnd() == activeDocString) {
                docStringDelimiter = null
            }
            return
        }
        if (trimmed.startsWith("\"\"\"") || trimmed.startsWith("```")) {
            val delimiter = if (trimmed.startsWith("\"\"\"")) "\"\"\"" else "```"
            tokenType = KornichonTokenTypes.DOC_STRING
            tokenEnd = lineEnd
            docStringDelimiter = delimiter
            return
        }

        when {
            trimmed.isEmpty() -> {
                tokenType = KornichonTokenTypes.TEXT
                tokenEnd = lineEnd
            }

            trimmed.startsWith("#") -> {
                tokenType = KornichonTokenTypes.COMMENT
                tokenEnd = lineEnd
            }

            trimmed.startsWith("@") -> {
                tokenType = KornichonTokenTypes.TAG
                tokenEnd = lineEnd
            }

            trimmed.startsWith("|") -> {
                tokenType = KornichonTokenTypes.TABLE_ROW
                tokenEnd = lineEnd
            }

            else -> {
                val keyword = matchKeyword(trimmed)
                if (keyword != null) {
                    // Emit the keyword first, then the remainder of the line as a second token.
                    tokenType = keyword.type
                    tokenEnd = tokenStart + leading + keyword.length
                    afterStepKeyword = keyword.type == KornichonTokenTypes.STEP_KEYWORD
                } else {
                    tokenType = KornichonTokenTypes.TEXT
                    tokenEnd = lineEnd
                }
            }
        }
    }

    private fun findLineEnd(from: Int): Int {
        var index = from
        while (index < endOffset && buffer[index] != '\n') {
            index++
        }
        return index
    }

    private fun matchKeyword(trimmed: String): Keyword? {
        for (keyword in KEYWORDS) {
            if (trimmed.startsWith(keyword.text, ignoreCase = true)) {
                // A step keyword must be followed by whitespace or the end of the line, so that
                // e.g. `Android` is not mistaken for `And`. A tab is accepted as a separator.
                if (keyword.type == KornichonTokenTypes.STEP_KEYWORD) {
                    val next = trimmed.getOrNull(keyword.length)
                    if (next != null && !next.isWhitespace()) continue
                }
                return keyword
            }
        }
        return null
    }

    private data class Keyword(val text: String, val type: IElementType, val length: Int)

    private companion object {
        private val KEYWORDS: List<Keyword> =
            listOf(
                Keyword("Feature:", KornichonTokenTypes.FEATURE_KEYWORD, "Feature:".length),
                Keyword("Rule:", KornichonTokenTypes.RULE_KEYWORD, "Rule:".length),
                Keyword(
                    "Background:",
                    KornichonTokenTypes.BACKGROUND_KEYWORD,
                    "Background:".length,
                ),
                Keyword(
                    "Scenario Outline:",
                    KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD,
                    "Scenario Outline:".length,
                ),
                Keyword(
                    "Scenario Template:",
                    KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD,
                    "Scenario Template:".length,
                ),
                Keyword("Scenario:", KornichonTokenTypes.SCENARIO_KEYWORD, "Scenario:".length),
                Keyword("Example:", KornichonTokenTypes.SCENARIO_KEYWORD, "Example:".length),
                Keyword("Examples:", KornichonTokenTypes.EXAMPLES_KEYWORD, "Examples:".length),
                Keyword("Scenarios:", KornichonTokenTypes.EXAMPLES_KEYWORD, "Scenarios:".length),
                Keyword("Given", KornichonTokenTypes.STEP_KEYWORD, "Given".length),
                Keyword("When", KornichonTokenTypes.STEP_KEYWORD, "When".length),
                Keyword("Then", KornichonTokenTypes.STEP_KEYWORD, "Then".length),
                Keyword("And", KornichonTokenTypes.STEP_KEYWORD, "And".length),
                Keyword("But", KornichonTokenTypes.STEP_KEYWORD, "But".length),
                Keyword("*", KornichonTokenTypes.STEP_KEYWORD, 1),
            )
    }
}
