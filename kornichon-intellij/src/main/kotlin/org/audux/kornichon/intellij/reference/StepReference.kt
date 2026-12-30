package org.audux.kornichon.intellij.reference

import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementResolveResult
import com.intellij.psi.PsiPolyVariantReferenceBase
import com.intellij.psi.ResolveResult
import com.intellij.psi.search.GlobalSearchScope
import org.audux.kornichon.expressions.ParameterType
import org.audux.kornichon.intellij.index.StepDeclaration
import org.audux.kornichon.intellij.index.stepDeclarationIndex

/**
 * A reference from a step's text to its declaration(s) in a `steps { }` block.
 *
 * Resolution reuses the Kornichon expression engine, so the IDE and the runtime agree on which step
 * text matches which expression.
 */
public class StepReference(
    element: PsiElement,
    rangeInElement: TextRange,
    private val stepText: String,
) : PsiPolyVariantReferenceBase<PsiElement>(element, rangeInElement, true) {
    override fun multiResolve(incompleteCode: Boolean): Array<ResolveResult> {
        val project = element.project
        val scope = GlobalSearchScope.projectScope(project)
        val declarations = stepDeclarationIndex.findDeclarations(project, scope)
        val parameterTypes = stepDeclarationIndex.parameterTypes(project)
        val matching = declarations.filter { matches(it, stepText, parameterTypes) }
        return matching
            .mapNotNull { declaration ->
                declaration.element?.let { PsiElementResolveResult(it) }
            }
            .toTypedArray()
    }

    /**
     * Returns the step expressions declared in the project, so the IDE can offer them as completion
     * variants for a step line.
     */
    override fun getVariants(): Array<Any> {
        val project = element.project
        val scope = GlobalSearchScope.projectScope(project)
        return stepDeclarationIndex.allExpressions(project, scope).toTypedArray()
    }

    private fun matches(
        declaration: StepDeclaration,
        text: String,
        parameterTypes: Map<String, ParameterType<*>>,
    ): Boolean = stepDeclarationIndex.matches(declaration.expression, text, parameterTypes)
}
