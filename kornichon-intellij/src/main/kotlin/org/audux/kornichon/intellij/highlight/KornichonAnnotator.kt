package org.audux.kornichon.intellij.highlight

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiPolyVariantReference
import org.audux.kornichon.intellij.lexer.KornichonTokenTypes
import org.audux.kornichon.intellij.psi.KornichonStep

/**
 * Applies syntax highlighting to Kornichon feature files.
 *
 * The annotator walks the leaf tokens produced by the lexer and maps each token type to a
 * [TextAttributesKey]. It also flags a step that has no matching declaration, mirroring the runtime
 * dry-run report.
 */
public class KornichonAnnotator : Annotator {
    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        val node = element.node ?: return
        val key = attributeKeyFor(node.elementType) ?: return
        holder
            .newSilentAnnotation(HighlightSeverity.INFORMATION)
            .range(element.textRange)
            .textAttributes(key)
            .create()

        if (element is KornichonStep) {
            warnIfUnresolved(element, holder)
        }
    }

    /**
     * Flags a step whose text does not resolve to any `steps { }` declaration, mirroring the
     * runtime dry-run report. A step with no text is ignored.
     */
    private fun warnIfUnresolved(step: KornichonStep, holder: AnnotationHolder) {
        if (step.stepText.isEmpty()) return
        val reference = step.references.firstOrNull() as? PsiPolyVariantReference ?: return
        if (reference.multiResolve(false).any { it.element != null }) return
        holder
            .newAnnotation(HighlightSeverity.WARNING, "No matching step declaration")
            .range(step.textRange)
            .create()
    }

    private fun attributeKeyFor(type: Any?): TextAttributesKey? =
        when (type) {
            KornichonTokenTypes.FEATURE_KEYWORD,
            KornichonTokenTypes.RULE_KEYWORD,
            KornichonTokenTypes.BACKGROUND_KEYWORD,
            KornichonTokenTypes.SCENARIO_KEYWORD,
            KornichonTokenTypes.SCENARIO_OUTLINE_KEYWORD,
            KornichonTokenTypes.EXAMPLES_KEYWORD -> KornichonHighlighting.KEYWORD

            KornichonTokenTypes.STEP_KEYWORD -> KornichonHighlighting.STEP_KEYWORD
            KornichonTokenTypes.STEP_TEXT -> KornichonHighlighting.STEP_TEXT
            KornichonTokenTypes.TAG -> KornichonHighlighting.TAG
            KornichonTokenTypes.COMMENT -> KornichonHighlighting.COMMENT
            KornichonTokenTypes.TABLE_ROW -> KornichonHighlighting.TABLE_ROW
            KornichonTokenTypes.DOC_STRING -> KornichonHighlighting.DOC_STRING
            KornichonTokenTypes.TEXT -> KornichonHighlighting.TEXT
            else -> null
        }
}
