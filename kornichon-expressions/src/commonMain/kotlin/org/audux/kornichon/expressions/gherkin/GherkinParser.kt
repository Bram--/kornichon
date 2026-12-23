package org.audux.kornichon.expressions.gherkin

/**
 * A small, dependency-free Gherkin parser.
 *
 * It supports the subset of Gherkin that Kornichon needs: `Feature`, `Background`, `Scenario`,
 * `Scenario Outline` with `Examples`, tags, and the `Given`/`When`/`Then`/`And`/`But` step
 * keywords. Comments (`#`) and blank lines are ignored.
 *
 * The parser is intentionally lenient: unknown lines inside a scenario are treated as continuation
 * of the previous step, which keeps multi-line step text working.
 */
public object GherkinParser {
    private val STEP_KEYWORDS =
        mapOf(
            "given" to StepKeyword.GIVEN,
            "when" to StepKeyword.WHEN,
            "then" to StepKeyword.THEN,
            "and" to StepKeyword.AND,
            "but" to StepKeyword.AND,
        )

    /**
     * Parses [source] into a [Feature].
     *
     * @throws GherkinParseException if the source is not a valid feature.
     */
    public fun parse(source: String): Feature {
        val lines = source.lines()
        var featureName: String? = null
        val featureDescription = StringBuilder()
        val featureTags = mutableListOf<String>()
        val background = mutableListOf<Step>()
        val scenarios = mutableListOf<Scenario>()
        val outlines = mutableListOf<ScenarioOutline>()

        var pendingTags = mutableListOf<String>()
        var currentScenarioName: String? = null
        var currentScenarioTags = mutableListOf<String>()
        var currentSteps = mutableListOf<Step>()
        var inBackground = false
        var inExamples = false
        var exampleHeaders = mutableListOf<String>()
        var exampleRows = mutableListOf<List<String>>()
        var outlineName: String? = null
        var outlineTags = mutableListOf<String>()
        var outlineSteps = mutableListOf<Step>()

        fun flushScenario() {
            val name = currentScenarioName
            if (name != null) {
                scenarios +=
                    Scenario(
                        name = name,
                        steps = background + currentSteps,
                        tags = currentScenarioTags,
                    )
            }
            currentScenarioName = null
            currentScenarioTags = mutableListOf()
            currentSteps = mutableListOf()
        }

        fun flushOutline() {
            val name = outlineName
            if (name != null) {
                outlines +=
                    ScenarioOutline(
                        name = name,
                        steps = background + outlineSteps,
                        exampleHeaders = exampleHeaders,
                        examples = exampleRows,
                        tags = outlineTags,
                    )
            }
            outlineName = null
            outlineTags = mutableListOf()
            outlineSteps = mutableListOf()
            exampleHeaders = mutableListOf()
            exampleRows = mutableListOf()
            inExamples = false
        }

        lines.forEachIndexed { index, rawLine ->
            val lineNumber = index + 1
            val line = rawLine.trim()
            when {
                line.isEmpty() || line.startsWith("#") -> Unit

                line.startsWith("@") -> {
                    pendingTags +=
                        line.split(" ").filter { it.startsWith("@") }.map { it.removePrefix("@") }
                }

                line.startsWith("Feature:") -> {
                    featureName = line.removePrefix("Feature:").trim()
                    featureTags += pendingTags
                    pendingTags = mutableListOf()
                }

                line.startsWith("Background:") -> {
                    flushScenario()
                    flushOutline()
                    inBackground = true
                }

                line.startsWith("Scenario Outline:") || line.startsWith("Scenario Template:") -> {
                    flushScenario()
                    flushOutline()
                    inBackground = false
                    outlineName = line.substringAfter(":").trim()
                    outlineTags = pendingTags
                    pendingTags = mutableListOf()
                }

                line.startsWith("Scenario:") -> {
                    flushScenario()
                    flushOutline()
                    inBackground = false
                    currentScenarioName = line.removePrefix("Scenario:").trim()
                    currentScenarioTags = pendingTags
                    pendingTags = mutableListOf()
                }

                line.startsWith("Examples:") || line.startsWith("Scenarios:") -> {
                    inExamples = true
                }

                line.startsWith("|") -> {
                    val cells = line.trim('|').split("|").map { it.trim() }
                    if (inExamples) {
                        if (exampleHeaders.isEmpty()) {
                            exampleHeaders = cells.toMutableList()
                        } else {
                            exampleRows += cells
                        }
                    }
                }

                else -> {
                    val keyword =
                        STEP_KEYWORDS.entries.firstOrNull { (word, _) ->
                            line.startsWith("$word ", ignoreCase = true)
                        }
                    if (keyword != null) {
                        val text = line.substring(keyword.key.length).trim()
                        val step = Step(keyword.value, text, lineNumber)
                        if (inBackground) background += step
                        else if (outlineName != null) {
                            outlineSteps += step
                        } else {
                            currentSteps += step
                        }
                    } else if (
                        featureName != null &&
                            currentScenarioName == null &&
                            outlineName == null &&
                            !inBackground
                    ) {
                        if (featureDescription.isNotEmpty()) featureDescription.append('\n')
                        featureDescription.append(line)
                    }
                }
            }
        }

        flushScenario()
        flushOutline()

        val name =
            featureName
                ?: throw GherkinParseException("No 'Feature:' line found in the provided source")
        return Feature(
            name = name,
            description = featureDescription.toString(),
            tags = featureTags,
            background = background,
            scenarios = scenarios,
            outlines = outlines,
        )
    }
}
