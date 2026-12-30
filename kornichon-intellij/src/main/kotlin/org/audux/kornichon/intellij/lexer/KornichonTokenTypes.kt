package org.audux.kornichon.intellij.lexer

import com.intellij.psi.tree.IElementType
import org.audux.kornichon.intellij.KornichonLanguage

/**
 * The token types produced by [KornichonLexer].
 *
 * The set is deliberately small: the lexer classifies each line by its leading keyword, which is
 * all the annotator and the reference contributor need.
 */
public object KornichonTokenTypes {
    /** `Feature:` */
    public val FEATURE_KEYWORD: IElementType = KornichonTokenType("FEATURE_KEYWORD")

    /** `Rule:` */
    public val RULE_KEYWORD: IElementType = KornichonTokenType("RULE_KEYWORD")

    /** `Background:` */
    public val BACKGROUND_KEYWORD: IElementType = KornichonTokenType("BACKGROUND_KEYWORD")

    /** `Scenario:` / `Example:` */
    public val SCENARIO_KEYWORD: IElementType = KornichonTokenType("SCENARIO_KEYWORD")

    /** `Scenario Outline:` / `Scenario Template:` */
    public val SCENARIO_OUTLINE_KEYWORD: IElementType =
        KornichonTokenType("SCENARIO_OUTLINE_KEYWORD")

    /** `Examples:` / `Scenarios:` */
    public val EXAMPLES_KEYWORD: IElementType = KornichonTokenType("EXAMPLES_KEYWORD")

    /** `Given` / `When` / `Then` / `And` / `But` / `*` */
    public val STEP_KEYWORD: IElementType = KornichonTokenType("STEP_KEYWORD")

    /** The text of a step, without its keyword. */
    public val STEP_TEXT: IElementType = KornichonTokenType("STEP_TEXT")

    /** A `@tag`. */
    public val TAG: IElementType = KornichonTokenType("TAG")

    /** A `# comment`. */
    public val COMMENT: IElementType = KornichonTokenType("COMMENT")

    /** A `| table |` row. */
    public val TABLE_ROW: IElementType = KornichonTokenType("TABLE_ROW")

    /** A doc string fence or content line. */
    public val DOC_STRING: IElementType = KornichonTokenType("DOC_STRING")

    /** Any other text (feature description, blank lines). */
    public val TEXT: IElementType = KornichonTokenType("TEXT")

    /** A line break. */
    public val EOL: IElementType = KornichonTokenType("EOL")
}

/** A token type belonging to the Kornichon language. */
internal class KornichonTokenType(debugName: String) : IElementType(debugName, KornichonLanguage)
