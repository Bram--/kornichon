package org.audux.kornichon.intellij

import com.intellij.lang.Language

/**
 * The Kornichon Gherkin language.
 *
 * A single instance is shared by the file type, parser definition and every language extension
 * point registered in `plugin.xml`.
 */
public object KornichonLanguage : Language("Kornichon") {
    override fun getDisplayName(): String = "Kornichon Feature"
}
