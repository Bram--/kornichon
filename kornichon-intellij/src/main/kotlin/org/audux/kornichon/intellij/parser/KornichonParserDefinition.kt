package org.audux.kornichon.intellij.parser

import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet
import org.audux.kornichon.intellij.KornichonLanguage
import org.audux.kornichon.intellij.lexer.KornichonLexer
import org.audux.kornichon.intellij.lexer.KornichonTokenTypes
import org.audux.kornichon.intellij.psi.KornichonElementTypes
import org.audux.kornichon.intellij.psi.KornichonFile
import org.audux.kornichon.intellij.psi.KornichonStep

/** Wires the [KornichonLexer] and [KornichonParser] into the IntelliJ Platform. */
public class KornichonParserDefinition : ParserDefinition {
    override fun createLexer(project: Project?): Lexer = KornichonLexer()

    override fun createParser(project: Project?): PsiParser = KornichonParser()

    override fun getFileNodeType(): IFileElementType = FILE

    override fun getCommentTokens(): TokenSet = COMMENTS

    override fun getWhitespaceTokens(): TokenSet = WHITESPACES

    override fun getStringLiteralElements(): TokenSet = TokenSet.EMPTY

    override fun createElement(node: ASTNode): PsiElement =
        when (node.elementType) {
            KornichonElementTypes.STEP -> KornichonStep(node)
            else -> com.intellij.extapi.psi.ASTWrapperPsiElement(node)
        }

    override fun createFile(viewProvider: FileViewProvider): PsiFile = KornichonFile(viewProvider)

    private companion object {
        private val FILE = IFileElementType(KornichonLanguage)
        private val COMMENTS = TokenSet.create(KornichonTokenTypes.COMMENT)
        private val WHITESPACES = TokenSet.create(KornichonTokenTypes.EOL)
    }
}
