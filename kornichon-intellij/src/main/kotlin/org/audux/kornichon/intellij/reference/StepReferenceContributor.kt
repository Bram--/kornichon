package org.audux.kornichon.intellij.reference

import com.intellij.openapi.util.TextRange
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceContributor
import com.intellij.psi.PsiReferenceProvider
import com.intellij.psi.PsiReferenceRegistrar
import com.intellij.util.ProcessingContext
import org.audux.kornichon.intellij.psi.KornichonStep

/**
 * Registers a [StepReference] on the text of every [KornichonStep].
 *
 * This is what makes Ctrl/Cmd-click and Go to Declaration on a step line jump to the matching
 * `steps { }` declaration.
 */
public class StepReferenceContributor : PsiReferenceContributor() {
    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        registrar.registerReferenceProvider(
            PlatformPatterns.psiElement(KornichonStep::class.java),
            object : PsiReferenceProvider() {
                override fun getReferencesByElement(
                    element: PsiElement,
                    context: ProcessingContext,
                ): Array<PsiReference> {
                    val step = element as? KornichonStep ?: return PsiReference.EMPTY_ARRAY
                    val text = step.stepText
                    if (text.isEmpty()) return PsiReference.EMPTY_ARRAY
                    val start = step.stepTextOffset - step.textOffset
                    val range = TextRange(start, start + text.length)
                    return arrayOf(StepReference(step, range, text))
                }
            },
        )
    }
}
