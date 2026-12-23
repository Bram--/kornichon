package org.audux.kornichon.intellij.index

import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.SmartPointerManager
import com.intellij.psi.SmartPsiElementPointer

/**
 * A step declaration found in a `steps { }` block.
 *
 * @property expression the step expression string literal, e.g. `I have {int} items`.
 * @property pointer a pointer to the element that declares the step, used for navigation.
 * @property rangeInElement the range of the expression text relative to the declaring element.
 */
public class StepDeclaration(
    public val expression: String,
    public val pointer: SmartPsiElementPointer<PsiElement>,
    public val rangeInElement: TextRange,
) {
    /** The element that declares the step, or `null` if it has been invalidated. */
    public val element: PsiElement?
        get() = pointer.element

    /** Creates a declaration for [element], which must be a string literal. */
    public companion object {
        /**
         * Builds a declaration from the [file] that contains the step and the [expression] text.
         *
         * The pointer targets the leaf element at [offset] (the string literal that declares the
         * step), not the file itself. "Go to Declaration" only navigates to a resolve target that
         * is a real declaration element; resolving to a [PsiFile] makes the IDE report "Cannot find
         * declaration to go to".
         *
         * @param file the file that declares the step.
         * @param expression the step expression string literal, e.g. `I have {int} items`.
         * @param offset the offset of the expression within [file], used for navigation.
         */
        public fun from(file: PsiFile, expression: String, offset: Int): StepDeclaration {
            val manager = SmartPointerManager.getInstance(file.project)
            val target = file.findElementAt(offset) ?: file
            // `offset` is file-absolute; the range is expressed relative to the target element.
            val start = offset - target.textRange.startOffset
            return StepDeclaration(
                expression = expression,
                pointer = manager.createSmartPsiElementPointer(target),
                rangeInElement = TextRange(start, start + expression.length),
            )
        }
    }
}
