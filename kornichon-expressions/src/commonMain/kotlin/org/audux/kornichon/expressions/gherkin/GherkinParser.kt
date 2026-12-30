package org.audux.kornichon.expressions.gherkin

/**
 * A small, dependency-free Gherkin parser.
 *
 * It supports the English Gherkin syntax: `Feature`, `Rule`, `Background`, `Scenario` (and the
 * `Example` alias), `Scenario Outline` (and the `Scenario Template` alias) with one or more
 * `Examples` (or `Scenarios`) blocks, tags on features, rules, scenarios, outlines and examples,
 * descriptions, the `Given`/`When`/`Then`/`And`/`But`/`*` step keywords, doc strings and data
 * tables. Comments (`#`) and blank lines are ignored.
 *
 * The parser is strict: a line that is not valid in its current context throws a
 * [GherkinParseException] with the 1-based line number. Localized Gherkin (`# language:`) is not
 * supported; only English keywords are recognized.
 */
public object GherkinParser {
    private val STEP_KEYWORDS: List<Pair<String, StepKeyword>> =
        listOf(
            "given" to StepKeyword.GIVEN,
            "when" to StepKeyword.WHEN,
            "then" to StepKeyword.THEN,
            "and" to StepKeyword.AND,
            "but" to StepKeyword.BUT,
        )

    /**
     * Parses [source] into a [Feature].
     *
     * @throws GherkinParseException if the source is not a valid feature.
     */
    public fun parse(source: String): Feature {
        val lines = source.lines().mapIndexed { index, raw -> SourceLine(index + 1, raw) }
        var featureName: String? = null
        var featureLine = 0
        val featureDescription = StringBuilder()
        val featureTags = mutableListOf<String>()
        var featureBackground: Background? = null
        val featureChildren = mutableListOf<FeatureChild>()

        var currentRule: RuleBuilder? = null
        var currentBackground: BackgroundBuilder? = null
        var currentScenario: ScenarioBuilder? = null
        var currentOutline: OutlineBuilder? = null
        var currentExamples: ExamplesBuilder? = null
        val pendingTags = mutableListOf<String>()
        var pendingTagsLine: Int? = null

        fun addChild(child: ScenarioChild) {
            val rule = currentRule
            if (rule != null) rule.children += child else featureChildren += child
        }

        fun flushExamples() {
            val examples = currentExamples ?: return
            val outline =
                currentOutline
                    ?: throw GherkinParseException(
                        "Examples block at line ${examples.line} is not inside a Scenario Outline",
                    )
            outline.examples += examples.build()
            currentExamples = null
        }

        fun flushOutline() {
            flushExamples()
            val outline = currentOutline ?: return
            addChild(outline.build())
            currentOutline = null
        }

        fun flushScenario() {
            val scenario = currentScenario ?: return
            addChild(scenario.build())
            currentScenario = null
        }

        fun flushBackground() {
            val background = currentBackground ?: return
            val rule = currentRule
            if (rule != null) {
                rule.background = background.build()
            } else {
                featureBackground = background.build()
            }
            currentBackground = null
        }

        fun flushRule() {
            flushExamples()
            flushOutline()
            flushScenario()
            flushBackground()
            val rule = currentRule ?: return
            featureChildren += rule.build()
            currentRule = null
        }

        fun currentSteps(): MutableList<Step>? {
            if (currentExamples != null) return null
            currentBackground?.let {
                return it.steps
            }
            currentScenario?.let {
                return it.steps
            }
            currentOutline?.let {
                return it.steps
            }
            return null
        }

        fun attachDocString(docString: DocString) {
            val steps =
                currentSteps()
                    ?: throw GherkinParseException(
                        "Doc string at line ${docString.line} must follow a step",
                    )
            val last =
                steps.lastOrNull()
                    ?: throw GherkinParseException(
                        "Doc string at line ${docString.line} must follow a step",
                    )
            if (last.argument != null) {
                throw GherkinParseException("Step at line ${last.line} already has an argument")
            }
            steps[steps.lastIndex] = last.copy(argument = docString)
        }

        fun attachTableRow(cells: List<String>, lineNumber: Int) {
            if (cells.isEmpty()) {
                throw GherkinParseException("Empty table row at line $lineNumber")
            }
            val steps =
                currentSteps()
                    ?: throw GherkinParseException(
                        "Data table at line $lineNumber must follow a step",
                    )
            val last =
                steps.lastOrNull()
                    ?: throw GherkinParseException(
                        "Data table at line $lineNumber must follow a step",
                    )
            val table =
                when (val argument = last.argument) {
                    null -> DataTable(listOf(cells), lineNumber)
                    is DataTable -> argument.copy(rows = argument.rows + listOf(cells))
                    is DocString ->
                        throw GherkinParseException(
                            "Step at line ${last.line} already has a doc string; a data table cannot follow it",
                        )
                }
            steps[steps.lastIndex] = last.copy(argument = table)
        }

        fun appendDescription(line: String): Boolean {
            val target: StringBuilder? =
                when {
                    currentExamples != null && currentExamples?.headers == null ->
                        currentExamples?.description
                    currentOutline != null &&
                        currentOutline?.steps?.isEmpty() == true &&
                        currentOutline?.examples?.isEmpty() == true -> currentOutline?.description
                    currentScenario != null && currentScenario?.steps?.isEmpty() == true ->
                        currentScenario?.description
                    currentBackground != null && currentBackground?.steps?.isEmpty() == true ->
                        currentBackground?.description
                    currentRule != null &&
                        currentRule?.children?.isEmpty() == true &&
                        currentRule?.background == null -> currentRule?.description
                    featureName != null &&
                        featureChildren.isEmpty() &&
                        featureBackground == null &&
                        currentRule == null &&
                        currentScenario == null &&
                        currentOutline == null &&
                        currentExamples == null -> featureDescription
                    else -> null
                }
            if (target == null) return false
            if (target.isNotEmpty()) target.append('\n')
            target.append(line)
            return true
        }

        fun requireFeature(lineNumber: Int) {
            if (featureName == null) {
                throw GherkinParseException("No 'Feature:' line found before line $lineNumber")
            }
        }

        fun consumePendingTags(): List<String> {
            val tags = pendingTags.toList()
            pendingTags.clear()
            pendingTagsLine = null
            return tags
        }

        fun rejectPendingTags() {
            if (pendingTags.isNotEmpty()) {
                throw GherkinParseException(
                    "Tags at line ${pendingTagsLine ?: 0} must be followed by a Feature, Rule, " +
                        "Scenario, Scenario Outline or Examples",
                )
            }
        }

        var index = 0
        while (index < lines.size) {
            val line = lines[index]
            val trimmed = line.trimmed
            when {
                trimmed.isEmpty() -> {
                    if (pendingTags.isEmpty()) appendDescription("")
                    index += 1
                }

                trimmed.startsWith("#") -> {
                    index += 1
                }

                trimmed.startsWith("@") -> {
                    flushExamples()
                    flushScenario()
                    flushBackground()
                    val tags = parseTags(trimmed, line.number)
                    if (pendingTags.isEmpty()) pendingTagsLine = line.number
                    pendingTags += tags
                    index += 1
                }

                trimmed.startsWith("Feature:") -> {
                    if (featureName != null) {
                        throw GherkinParseException(
                            "Multiple 'Feature:' lines are not supported (line ${line.number})",
                        )
                    }
                    featureName = trimmed.removePrefix("Feature:").trim()
                    featureLine = line.number
                    featureTags += consumePendingTags()
                    index += 1
                }

                trimmed.startsWith("Rule:") -> {
                    requireFeature(line.number)
                    flushExamples()
                    flushOutline()
                    flushScenario()
                    flushBackground()
                    flushRule()
                    currentRule =
                        RuleBuilder(
                            name = trimmed.removePrefix("Rule:").trim(),
                            line = line.number,
                            tags = consumePendingTags(),
                        )
                    index += 1
                }

                trimmed.startsWith("Background:") -> {
                    requireFeature(line.number)
                    if (pendingTags.isNotEmpty()) {
                        throw GherkinParseException(
                            "Tags are not allowed on Background (line ${line.number})",
                        )
                    }
                    flushExamples()
                    flushOutline()
                    flushScenario()
                    flushBackground()
                    val rule = currentRule
                    if (rule != null) {
                        if (rule.background != null) {
                            throw GherkinParseException(
                                "Multiple Background blocks are not allowed in a Rule " +
                                    "(line ${line.number})",
                            )
                        }
                        if (rule.children.isNotEmpty()) {
                            throw GherkinParseException(
                                "Background must appear before scenarios in a Rule " +
                                    "(line ${line.number})",
                            )
                        }
                    } else {
                        if (featureBackground != null) {
                            throw GherkinParseException(
                                "Multiple Background blocks are not allowed in a Feature " +
                                    "(line ${line.number})",
                            )
                        }
                        if (featureChildren.isNotEmpty()) {
                            throw GherkinParseException(
                                "Background must appear before scenarios and rules " +
                                    "(line ${line.number})",
                            )
                        }
                    }
                    currentBackground = BackgroundBuilder(line.number)
                    index += 1
                }

                trimmed.startsWith("Scenario Outline:") ||
                    trimmed.startsWith("Scenario Template:") -> {
                    requireFeature(line.number)
                    flushExamples()
                    flushOutline()
                    flushScenario()
                    flushBackground()
                    currentOutline =
                        OutlineBuilder(
                            name = trimmed.substringAfter(":").trim(),
                            line = line.number,
                            tags = consumePendingTags(),
                        )
                    index += 1
                }

                trimmed.startsWith("Scenario:") || trimmed.startsWith("Example:") -> {
                    requireFeature(line.number)
                    flushExamples()
                    flushOutline()
                    flushScenario()
                    flushBackground()
                    currentScenario =
                        ScenarioBuilder(
                            name = trimmed.substringAfter(":").trim(),
                            line = line.number,
                            tags = consumePendingTags(),
                        )
                    index += 1
                }

                trimmed.startsWith("Examples:") || trimmed.startsWith("Scenarios:") -> {
                    requireFeature(line.number)
                    if (currentOutline == null) {
                        throw GherkinParseException(
                            "'Examples:' is only allowed inside a Scenario Outline " +
                                "(line ${line.number})",
                        )
                    }
                    flushExamples()
                    currentExamples =
                        ExamplesBuilder(
                            name = trimmed.substringAfter(":").trim(),
                            line = line.number,
                            tags = consumePendingTags(),
                        )
                    index += 1
                }

                trimmed.startsWith("\"\"\"") || trimmed.startsWith("```") -> {
                    rejectPendingTags()
                    val (docString, nextIndex) = parseDocString(lines, index)
                    attachDocString(docString)
                    index = nextIndex
                }

                trimmed.startsWith("|") -> {
                    rejectPendingTags()
                    val cells = parseTableRow(trimmed, line.number)
                    val examples = currentExamples
                    if (examples != null) {
                        examples.addRow(cells, line.number)
                    } else {
                        attachTableRow(cells, line.number)
                    }
                    index += 1
                }

                else -> {
                    val step = matchStep(trimmed)
                    if (step != null) {
                        rejectPendingTags()
                        val steps =
                            currentSteps()
                                ?: throw GherkinParseException(
                                    "Step '${trimmed}' is not allowed here (line ${line.number})",
                                )
                        steps += Step(step.first, step.second, line.number)
                        index += 1
                    } else {
                        rejectPendingTags()
                        if (!appendDescription(trimmed)) {
                            throw GherkinParseException(
                                "Unexpected line at line ${line.number}: '$trimmed'",
                            )
                        }
                        index += 1
                    }
                }
            }
        }

        if (pendingTags.isNotEmpty()) {
            throw GherkinParseException(
                "Tags at line ${pendingTagsLine ?: 0} must be followed by a Feature, Rule, " +
                    "Scenario, Scenario Outline or Examples",
            )
        }
        flushExamples()
        flushOutline()
        flushScenario()
        flushBackground()
        flushRule()

        val name =
            featureName
                ?: throw GherkinParseException("No 'Feature:' line found in the provided source")
        return Feature(
            name = name,
            description = featureDescription.toString().trim(),
            tags = featureTags,
            background = featureBackground,
            children = featureChildren,
            line = featureLine,
        )
    }

    private fun parseTags(line: String, lineNumber: Int): List<String> {
        val tags =
            line
                .split(Regex("\\s+"))
                .filter { it.startsWith("@") && it.length > 1 }
                .map { it.removePrefix("@") }
        if (tags.isEmpty()) {
            throw GherkinParseException("Invalid tag line at line $lineNumber: '$line'")
        }
        return tags
    }

    private fun matchStep(line: String): Pair<StepKeyword, String>? {
        if (line.startsWith("*")) {
            val rest = line.substring(1)
            if (rest.isEmpty() || rest.first().isWhitespace()) {
                return StepKeyword.STAR to rest.trim()
            }
        }
        for ((word, keyword) in STEP_KEYWORDS) {
            if (
                line.length > word.length &&
                    line.startsWith(word, ignoreCase = true) &&
                    line[word.length].isWhitespace()
            ) {
                return keyword to line.substring(word.length).trim()
            }
        }
        return null
    }

    private fun parseTableRow(line: String, lineNumber: Int): List<String> {
        val trimmed = line.trim()
        if (!trimmed.startsWith("|")) {
            throw GherkinParseException("Invalid table row at line $lineNumber: '$line'")
        }
        if (trimmed == "|") return emptyList()
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var index = 1
        var closed = false
        while (index < trimmed.length) {
            val char = trimmed[index]
            when {
                char == '\\' && index + 1 < trimmed.length -> {
                    when (trimmed[index + 1]) {
                        '|' -> {
                            current.append('|')
                            index += 2
                        }
                        '\\' -> {
                            current.append('\\')
                            index += 2
                        }
                        'n' -> {
                            current.append('\n')
                            index += 2
                        }
                        else -> {
                            current.append(char)
                            index += 1
                        }
                    }
                }
                char == '|' -> {
                    cells += current.toString().trim()
                    current.clear()
                    index += 1
                    if (index == trimmed.length) closed = true
                }
                else -> {
                    current.append(char)
                    index += 1
                }
            }
        }
        if (!closed) {
            cells += current.toString().trim()
        }
        return cells
    }

    private fun parseDocString(lines: List<SourceLine>, startIndex: Int): Pair<DocString, Int> {
        val opening = lines[startIndex]
        val trimmed = opening.trimmed
        val delimiter = if (trimmed.startsWith("\"\"\"")) "\"\"\"" else "```"
        val mediaType = trimmed.removePrefix(delimiter).trim().ifEmpty { null }
        val indent = opening.indent
        val content = StringBuilder()
        var first = true
        var index = startIndex + 1
        var closed = false
        while (index < lines.size) {
            val line = lines[index]
            if (line.trimmed == delimiter) {
                closed = true
                index += 1
                break
            }
            if (!first) content.append('\n')
            content.append(dedent(line.raw, indent))
            first = false
            index += 1
        }
        if (!closed) {
            throw GherkinParseException("Unclosed doc string starting at line ${opening.number}")
        }
        return DocString(content.toString(), mediaType, opening.number) to index
    }

    private fun dedent(raw: String, indent: Int): String {
        var removed = 0
        while (removed < indent && removed < raw.length && raw[removed].isWhitespace()) {
            removed += 1
        }
        return raw.substring(removed)
    }

    private data class SourceLine(val number: Int, val raw: String) {
        val trimmed: String = raw.trim()
        val indent: Int =
            raw.indexOfFirst { !it.isWhitespace() }.let { if (it == -1) raw.length else it }
    }

    private class BackgroundBuilder(val line: Int) {
        val description = StringBuilder()
        val steps = mutableListOf<Step>()

        fun build(): Background = Background(description.toString().trim(), steps.toList(), line)
    }

    private class ScenarioBuilder(val name: String, val line: Int, val tags: List<String>) {
        val description = StringBuilder()
        val steps = mutableListOf<Step>()

        fun build(): Scenario =
            Scenario(name, steps.toList(), tags, line, description.toString().trim())
    }

    private class OutlineBuilder(val name: String, val line: Int, val tags: List<String>) {
        val description = StringBuilder()
        val steps = mutableListOf<Step>()
        val examples = mutableListOf<Examples>()

        fun build(): ScenarioOutline =
            ScenarioOutline(
                name,
                steps.toList(),
                examples.toList(),
                tags,
                line,
                description.toString().trim(),
            )
    }

    private class ExamplesBuilder(val name: String, val line: Int, val tags: List<String>) {
        val description = StringBuilder()
        var headers: List<String>? = null
        val rows = mutableListOf<List<String>>()

        fun addRow(cells: List<String>, lineNumber: Int) {
            if (cells.isEmpty()) {
                throw GherkinParseException("Empty table row at line $lineNumber")
            }
            val currentHeaders = headers
            if (currentHeaders == null) {
                headers = cells
            } else {
                if (cells.size != currentHeaders.size) {
                    throw GherkinParseException(
                        "Examples table row at line $lineNumber has ${cells.size} cells, " +
                            "expected ${currentHeaders.size}",
                    )
                }
                rows += cells
            }
        }

        fun build(): Examples {
            val currentHeaders =
                headers ?: throw GherkinParseException("Examples block at line $line has no table")
            return Examples(
                name,
                description.toString().trim(),
                tags,
                currentHeaders,
                rows.toList(),
                line,
            )
        }
    }

    private class RuleBuilder(val name: String, val line: Int, val tags: List<String>) {
        val description = StringBuilder()
        var background: Background? = null
        val children = mutableListOf<ScenarioChild>()

        fun build(): Rule =
            Rule(name, description.toString().trim(), tags, background, children.toList(), line)
    }
}
