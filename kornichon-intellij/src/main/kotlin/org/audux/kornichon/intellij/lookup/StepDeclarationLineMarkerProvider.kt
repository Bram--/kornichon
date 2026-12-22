package org.audux.kornichon.intellij.lookup

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiPolyVariantReference
import org.audux.kornichon.intellij.KornichonIcons
import org.audux.kornichon.intellij.psi.KornichonStep

/**
 * Adds a gutter icon on each step line that navigates to its declaration.
 *
 * The icon is only shown when the step resolves to at least one `steps { }` declaration, so an
 * unresolved step is visually distinct.
 */
public class StepDeclarationLineMarkerProvider : RelatedItemLineMarkerProvider() {
    override fun collectNavigationMarkers(
        element: PsiElement,
        result: MutableCollection<in RelatedItemLineMarkerInfo<*>>,
    ) {
        val step = element as? KornichonStep ?: return
        val reference = step.references.firstOrNull() as? PsiPolyVariantReference ?: return
        val targets = reference.multiResolve(false)
            .mapNotNull { it.element }
            .filter { it.isValid }
        if (targets.isEmpty()) return

        val builder = NavigationGutterIconBuilder.create(KornichonIcons.FILE)
            .setTargets(targets)
            .setTooltipText("Go to step declaration")
        result.add(builder.createLineMarkerInfo(step.firstChild ?: step))
    }
}
