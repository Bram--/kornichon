package org.audux.kornichon.expressions.gherkin

/** The keyword that introduces a step. */
public enum class StepKeyword {
    /** `Given` */
    GIVEN,

    /** `When` */
    WHEN,

    /** `Then` */
    THEN,

    /** `And` / `But` */
    AND,
}

/** A single step line inside a scenario. */
public data class Step(
    /** The keyword that introduced the step. */
    val keyword: StepKeyword,
    /** The step text, without the keyword. */
    val text: String,
    /** 1-based line number in the source feature. */
    val line: Int,
)

/** A scenario, or a scenario outline example row. */
public data class Scenario(
    /** The scenario name. */
    val name: String,
    /** The steps of the scenario, including the background steps. */
    val steps: List<Step>,
    /** Tags declared above the scenario. */
    val tags: List<String> = emptyList(),
    /** 1-based line number of the scenario header. */
    val line: Int = 0,
)

/** A scenario outline together with its example rows. */
public data class ScenarioOutline(
    /** The outline name. */
    val name: String,
    /** The steps of the outline, with `<placeholder>` tokens. */
    val steps: List<Step>,
    /** The example table header. */
    val exampleHeaders: List<String>,
    /** The example table rows. */
    val examples: List<List<String>>,
    /** Tags declared above the outline. */
    val tags: List<String> = emptyList(),
    /** 1-based line number of the outline header. */
    val line: Int = 0,
)

/** A parsed feature file. */
public data class Feature(
    /** The feature name. */
    val name: String,
    /** The feature description lines, if any. */
    val description: String = "",
    /** Tags declared above the feature. */
    val tags: List<String> = emptyList(),
    /** The background steps shared by every scenario. */
    val background: List<Step> = emptyList(),
    /** The scenarios in declaration order. */
    val scenarios: List<Scenario> = emptyList(),
    /** The scenario outlines in declaration order. */
    val outlines: List<ScenarioOutline> = emptyList(),
)
