package org.audux.kornichon.intellij.psi

import com.intellij.extapi.psi.PsiFileBase
import com.intellij.psi.FileViewProvider
import org.audux.kornichon.intellij.KornichonFileType
import org.audux.kornichon.intellij.KornichonLanguage

/** The PSI root of a Kornichon `*.feature` file. */
public class KornichonFile(viewProvider: FileViewProvider) :
    PsiFileBase(viewProvider, KornichonLanguage) {
    override fun getFileType(): KornichonFileType = KornichonFileType

    override fun toString(): String = "Kornichon Feature File"
}
