package org.audux.kornichon.intellij.highlight

import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey

/** The text-attribute keys used to highlight Kornichon feature files. */
public object KornichonHighlighting {
    /** `Feature:`, `Rule:`, `Scenario:`, `Background:`, `Examples:` and outline keywords. */
    public val KEYWORD: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_KEYWORD",
            DefaultLanguageHighlighterColors.KEYWORD,
        )

    /** `Given` / `When` / `Then` / `And` / `But` / `*`. */
    public val STEP_KEYWORD: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_STEP_KEYWORD",
            DefaultLanguageHighlighterColors.KEYWORD,
        )

    /** The text of a step. */
    public val STEP_TEXT: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_STEP_TEXT",
            DefaultLanguageHighlighterColors.STRING,
        )

    /** A `@tag`. */
    public val TAG: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_TAG",
            DefaultLanguageHighlighterColors.METADATA,
        )

    /** A `# comment`. */
    public val COMMENT: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_COMMENT",
            DefaultLanguageHighlighterColors.LINE_COMMENT,
        )

    /** A `| table |` row. */
    public val TABLE_ROW: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_TABLE_ROW",
            DefaultLanguageHighlighterColors.NUMBER,
        )

    /** A doc string fence or content line. */
    public val DOC_STRING: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_DOC_STRING",
            DefaultLanguageHighlighterColors.STRING,
        )

    /** Plain text such as the feature description. */
    public val TEXT: TextAttributesKey =
        TextAttributesKey.createTextAttributesKey(
            "KORNICHON_TEXT",
            HighlighterColors.TEXT,
        )
}
