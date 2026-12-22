package org.audux.kornichon.intellij

import com.intellij.openapi.util.IconLoader
import javax.swing.Icon

/** Icons used by the Kornichon plugin. */
public object KornichonIcons {
    /** The icon shown for `*.feature` files. */
    @JvmField
    public val FILE: Icon = IconLoader.getIcon("/icons/kornichon.svg", KornichonIcons::class.java)
}
