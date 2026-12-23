package org.audux.kornichon.intellij.parser

import com.intellij.lang.ASTNode
import com.intellij.lang.PsiBuilder
import com.intellij.lang.PsiParser
import com.intellij.psi.tree.IElementType
import org.audux.kornichon.intellij.lexer.KornichonTokenTypes
import org.audux.kornichon.intellij.psi.KornichonElementTypes

/**
 * A minimal parser that wraps each step line in a [KornichonElementTypes.STEP] element.
 *
 * Everything else is left as leaf tokens under the file root. This is enough for the annotator and
 * the reference contributor, which both work line by line.
 */
public class KornichonParser : PsiParser {
    override fun parse(root: IElementType, builder: PsiBuilder): ASTNode {
        val rootMarker = builder.mark()
        while (!builder.eof()) {
            if (builder.tokenType == KornichonTokenTypes.STEP_KEYWORD) {
                parseStep(builder)
            } else {
                builder.advanceLexer()
            }
        }
        rootMarker.done(root)
        return builder.treeBuilt
    }

    private fun parseStep(builder: PsiBuilder) {
        val stepMarker = builder.mark()
        // The keyword token.
        builder.advanceLexer()
        // The step text token, if present on the same line.
        if (builder.tokenType == KornichonTokenTypes.STEP_TEXT) {
            builder.advanceLexer()
        }
        stepMarker.done(KornichonElementTypes.STEP)
    }
}
