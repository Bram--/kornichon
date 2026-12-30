package org.audux.kornichon.expressions.gherkin

/** The keyword that introduces a step. */
public enum class StepKeyword {
    /** `Given` */
    GIVEN,

    /** `When` */
    WHEN,

    /** `Then` */
    THEN,

    /** `And` */
    AND,

    /** `But` */
    BUT,

    /** `*` */
    STAR,
}

/** An argument attached to a step: a doc string or a data table. */
public sealed interface StepArgument {
    /** 1-based line number where the argument starts. */
    public val line: Int
}

/** A multi-line doc string attached to a step. */
public data class DocString(
    /** The content of the doc string, with the opening fence's indentation removed. */
    public val content: String,
    /** The optional media type after the opening fence, e.g. `json`. */
    public val mediaType: String? = null,
    /** 1-based line number of the opening fence. */
    override val line: Int = 0,
) : StepArgument

/** A data table attached to a step. */
public data class DataTable(
    /** The rows of the table, including the header row. */
    public val rows: List<List<String>>,
    /** 1-based line number of the first row. */
    override val line: Int = 0,
) : StepArgument {
    /** The first row, or an empty list when the table has no rows. */
    public val header: List<String>
        get() = rows.firstOrNull() ?: emptyList()

    /** The rows after the header. */
    public val body: List<List<String>>
        get() = rows.drop(1)
}

/** A single step line inside a scenario. */
public data class Step(
    /** The keyword that introduced the step. */
    val keyword: StepKeyword,
    /** The step text, without the keyword. */
    val text: String,
    /** 1-based line number in the source feature. */
    val line: Int,
    /** The doc string or data table attached to the step, if any. */
    val argument: StepArgument? = null,
)

/** A background shared by the scenarios of a feature or rule. */
public data class Background(
    /** The background description lines, if any. */
    val description: String = "",
    /** The background steps. */
    val steps: List<Step> = emptyList(),
    /** 1-based line number of the background header. */
    val line: Int = 0,
)

/** A scenario. */
public data class Scenario(
    /** The scenario name. */
    val name: String,
    /** The steps of the scenario, without background steps. */
    val steps: List<Step>,
    /** Tags declared above the scenario. */
    val tags: List<String> = emptyList(),
    /** 1-based line number of the scenario header. */
    val line: Int = 0,
    /** The scenario description lines, if any. */
    val description: String = "",
) : ScenarioChild

/** An examples block of a scenario outline. */
public data class Examples(
    /** The optional examples name after the colon. */
    val name: String = "",
    /** The examples description lines, if any. */
    val description: String = "",
    /** Tags declared above the examples block. */
    val tags: List<String> = emptyList(),
    /** The example table header. */
    val headers: List<String>,
    /** The example table rows. */
    val rows: List<List<String>>,
    /** 1-based line number of the examples header. */
    val line: Int = 0,
)

/** A scenario outline together with its examples blocks. */
public data class ScenarioOutline(
    /** The outline name. */
    val name: String,
    /** The steps of the outline, with `<placeholder>` tokens. */
    val steps: List<Step>,
    /** The examples blocks of the outline, in declaration order. */
    val examples: List<Examples> = emptyList(),
    /** Tags declared above the outline. */
    val tags: List<String> = emptyList(),
    /** 1-based line number of the outline header. */
    val line: Int = 0,
    /** The outline description lines, if any. */
    val description: String = "",
) : ScenarioChild

/** A rule grouping scenarios and an optional background. */
public data class Rule(
    /** The rule name. */
    val name: String,
    /** The rule description lines, if any. */
    val description: String = "",
    /** Tags declared above the rule. */
    val tags: List<String> = emptyList(),
    /** The background shared by the rule's scenarios, if any. */
    val background: Background? = null,
    /** The scenarios and outlines of the rule, in declaration order. */
    val children: List<ScenarioChild> = emptyList(),
    /** 1-based line number of the rule header. */
    val line: Int = 0,
) : FeatureChild {
    /** The scenarios of the rule, in declaration order. */
    public val scenarios: List<Scenario>
        get() = children.filterIsInstance<Scenario>()

    /** The scenario outlines of the rule, in declaration order. */
    public val outlines: List<ScenarioOutline>
        get() = children.filterIsInstance<ScenarioOutline>()
}

/** A child of a [Feature]. */
public sealed interface FeatureChild

/** A child of a [Feature] or [Rule]. */
public sealed interface ScenarioChild : FeatureChild

/** A parsed feature file. */
public data class Feature(
    /** The feature name. */
    val name: String,
    /** The feature description lines, if any. */
    val description: String = "",
    /** Tags declared above the feature. */
    val tags: List<String> = emptyList(),
    /** The background shared by every scenario, if any. */
    val background: Background? = null,
    /** The scenarios, outlines and rules of the feature, in declaration order. */
    val children: List<FeatureChild> = emptyList(),
    /** 1-based line number of the feature header. */
    val line: Int = 0,
) {
    /** The top-level scenarios of the feature, in declaration order. */
    public val scenarios: List<Scenario>
        get() = children.filterIsInstance<Scenario>()

    /** The top-level scenario outlines of the feature, in declaration order. */
    public val outlines: List<ScenarioOutline>
        get() = children.filterIsInstance<ScenarioOutline>()

    /** The rules of the feature, in declaration order. */
    public val rules: List<Rule>
        get() = children.filterIsInstance<Rule>()
}
