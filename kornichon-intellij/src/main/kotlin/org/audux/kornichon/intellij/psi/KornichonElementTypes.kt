package org.audux.kornichon.intellij.psi

import com.intellij.psi.tree.IElementType
import org.audux.kornichon.intellij.KornichonLanguage

/** PSI element types for Kornichon feature files. */
public object KornichonElementTypes {
    /** The root element of a feature file. */
    public val FEATURE_FILE: IElementType = KornichonElementType("FEATURE_FILE")

    /** A single step line. */
    public val STEP: IElementType = KornichonElementType("STEP")
}

/** A PSI element type belonging to the Kornichon language. */
internal class KornichonElementType(debugName: String) : IElementType(debugName, KornichonLanguage)
