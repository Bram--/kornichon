package org.audux.kornichon.intellij.highlight

import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.options.colors.AttributesDescriptor
import com.intellij.openapi.options.colors.ColorDescriptor
import com.intellij.openapi.options.colors.ColorSettingsPage
import javax.swing.Icon
import org.audux.kornichon.intellij.KornichonIcons

/** Exposes the Kornichon text attributes under Settings → Editor → Color Scheme → Kornichon. */
public class KornichonColorSettingsPage : ColorSettingsPage {
    override fun getIcon(): Icon = KornichonIcons.FILE

    override fun getAttributeDescriptors(): Array<AttributesDescriptor> = DESCRIPTORS

    override fun getColorDescriptors(): Array<ColorDescriptor> = ColorDescriptor.EMPTY_ARRAY

    override fun getDisplayName(): String = "Kornichon"

    override fun getAdditionalHighlightingTagToDescriptorMap(): Map<String, TextAttributesKey> =
        ADDITIONAL_TAGS

    override fun getHighlighter(): SyntaxHighlighter = KornichonSyntaxHighlighter()

    override fun getDemoText(): String = DEMO_TEXT

    private companion object {
        private val DESCRIPTORS =
            arrayOf(
                AttributesDescriptor("Keyword", KornichonHighlighting.KEYWORD),
                AttributesDescriptor("Step keyword", KornichonHighlighting.STEP_KEYWORD),
                AttributesDescriptor("Step text", KornichonHighlighting.STEP_TEXT),
                AttributesDescriptor("Tag", KornichonHighlighting.TAG),
                AttributesDescriptor("Comment", KornichonHighlighting.COMMENT),
                AttributesDescriptor("Table row", KornichonHighlighting.TABLE_ROW),
                AttributesDescriptor("Doc string", KornichonHighlighting.DOC_STRING),
                AttributesDescriptor("Text", KornichonHighlighting.TEXT),
            )

        private val ADDITIONAL_TAGS =
            mapOf(
                "keyword" to KornichonHighlighting.KEYWORD,
                "stepKeyword" to KornichonHighlighting.STEP_KEYWORD,
                "stepText" to KornichonHighlighting.STEP_TEXT,
                "tag" to KornichonHighlighting.TAG,
                "comment" to KornichonHighlighting.COMMENT,
                "tableRow" to KornichonHighlighting.TABLE_ROW,
                "docString" to KornichonHighlighting.DOC_STRING,
            )

        private val DEMO_TEXT =
            """
            <comment># A sample feature</comment>
            <tag>@smoke</tag>
            <keyword>Feature:</keyword> Sample feature

              <keyword>Rule:</keyword> A sample rule
                <keyword>Scenario:</keyword> A sample scenario
                  <stepKeyword>Given</stepKeyword> <stepText>I have 3 items</stepText>
                  <stepKeyword>When</stepKeyword> <stepText>I add 2 items</stepText>
                  <stepKeyword>Then</stepKeyword> <stepText>I have 5 items</stepText>
                  <stepKeyword>And</stepKeyword> <stepText>I have a doc string</stepText>
                  <docString>~~~</docString>
                  <docString>hello</docString>
                  <docString>~~~</docString>
            """
                .trimIndent()
                .replace("~~~", "\"\"\"")
    }
}
