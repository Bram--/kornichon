package org.audux.kornichon.intellij.psi

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry

/**
 * A single step line in a feature file.
 *
 * The step text (everything after the keyword) is exposed through [stepText] so the reference
 * contributor can resolve it against the indexed `steps { }` declarations.
 */
public class KornichonStep(node: ASTNode) : ASTWrapperPsiElement(node) {
    /**
     * Returns the references registered by reference contributors.
     *
     * [ASTWrapperPsiElement] does not query contributors itself. Without this override the step has
     * no references and the IDE reports "Cannot find declaration to go to".
     */
    override fun getReferences(): Array<PsiReference> =
        ReferenceProvidersRegistry.getReferencesFromProviders(this)

    /** Returns the first contributed reference, or `null` if there is none. */
    override fun getReference(): PsiReference? = references.firstOrNull()

    /**
     * The step text without the leading keyword, or an empty string if the step is empty.
     *
     * The lexer folds the line's leading indentation into the keyword token, so the element text is
     * e.g. ` And I submit the form`. The indentation must be skipped before matching the keyword;
     * otherwise the keyword is not recognised and the whole line (keyword included) is returned,
     * which then fails to match any declaration.
     */
    public val stepText: String
        get() {
            val text = text
            val indent = text.length - text.trimStart().length
            val trimmed = text.substring(indent)
            val keyword = matchKeyword(trimmed) ?: return trimmed.trim()
            return trimmed.substring(keyword.length).trim()
        }

    /** The offset of [stepText] within the file, used to build the reference range. */
    public val stepTextOffset: Int
        get() {
            val text = text
            val indent = text.length - text.trimStart().length
            val trimmed = text.substring(indent)
            val keyword = matchKeyword(trimmed) ?: return textOffset + indent
            val afterKeyword = trimmed.substring(keyword.length)
            val leading = afterKeyword.length - afterKeyword.trimStart().length
            return textOffset + indent + keyword.length + leading
        }

    /**
     * Returns the step keyword that [trimmed] starts with, or `null` if it does not start with one.
     *
     * The keyword must be followed by whitespace or the end of the line, so that e.g. `Android` is
     * not mistaken for `And`.
     */
    private fun matchKeyword(trimmed: String): String? = STEP_KEYWORDS.firstOrNull { keyword ->
        trimmed.startsWith(keyword, ignoreCase = true) &&
            (trimmed.getOrNull(keyword.length)?.isWhitespace() ?: true)
    }

    private companion object {
        private val STEP_KEYWORDS = listOf("Given", "When", "Then", "And", "But", "*")
    }
}

/** Convenience accessor for the enclosing step, if any. */
public val PsiElement.enclosingStep: KornichonStep?
    get() = parents().filterIsInstance<KornichonStep>().firstOrNull()

private fun PsiElement.parents(): Sequence<PsiElement> = generateSequence(this) { it.parent }
