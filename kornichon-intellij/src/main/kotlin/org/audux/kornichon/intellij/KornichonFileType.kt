package org.audux.kornichon.intellij

import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

/**
 * The `*.feature` file type for Kornichon Gherkin files.
 *
 * Registered in `plugin.xml` with `fieldName="INSTANCE"`, so the single instance below is the
 * one the platform uses.
 */
public object KornichonFileType : LanguageFileType(KornichonLanguage) {
    override fun getName(): String = "Kornichon Feature"

    override fun getDescription(): String = "Kornichon Gherkin feature file"

    override fun getDefaultExtension(): String = "feature"

    override fun getIcon(): Icon = KornichonIcons.FILE
}
