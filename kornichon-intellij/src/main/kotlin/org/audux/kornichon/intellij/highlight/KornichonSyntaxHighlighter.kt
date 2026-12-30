package org.audux.kornichon.intellij.highlight

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.tree.IElementType
import org.audux.kornichon.intellij.lexer.KornichonLexer
import org.audux.kornichon.intellij.lexer.KornichonTokenTypes

/**
 * Maps lexer tokens to text attributes for the color settings page preview.
 *
 * The editor itself is highlighted by [KornichonAnnotator]; this highlighter exists so the Settings
 * → Color Scheme preview renders correctly.
 */
public class KornichonSyntaxHighlighter : SyntaxHighlighterBase() {
    override fun getHighlightingLexer(): Lexer = KornichonLexer()

    override fun getTokenHighlights(tokenType: IElementType): Array<TextAttributesKey> =
        when (tokenType) {
            KornichonTokenTypes.FEATURE_KEYWORD,
            KornichonTokenTypes.RULE_KEYWORD,
            KornichonTokenTypes.BACKGROUND_KEYWORD,
            KornichonTokenTypes.SCENARIO_KEYWORD,
            KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD,
            KornichonTokenTypes.EXAMPLES_KEYWORD -> pack(KornichonHighlighting.KEYWORD)

            KornichonTokenTypes.STEP_KEYWORD -> pack(KornichonHighlighting.STEP_KEYWORD)
            KornichonTokenTypes.STEP_TEXT -> pack(KornichonHighlighting.STEP_TEXT)
            KornichonTokenTypes.TAG -> pack(KornichonHighlighting.TAG)
            KornichonTokenTypes.COMMENT -> pack(KornichonHighlighting.COMMENT)
            KornichonTokenTypes.TABLE_ROW -> pack(KornichonHighlighting.TABLE_ROW)
            KornichonTokenTypes.DOC_STRING -> pack(KornichonHighlighting.DOC_STRING)
            KornichonTokenTypes.TEXT -> pack(KornichonHighlighting.TEXT)
            else -> TextAttributesKey.EMPTY_ARRAY
        }
}
