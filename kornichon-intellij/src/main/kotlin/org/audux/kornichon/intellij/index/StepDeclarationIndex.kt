package org.audux.kornichon.intellij.index

import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.indexing.DataIndexer
import com.intellij.util.indexing.FileBasedIndex
import com.intellij.util.indexing.FileContent
import com.intellij.util.indexing.ID
import com.intellij.util.indexing.ScalarIndexExtension
import com.intellij.util.io.EnumeratorStringDescriptor
import com.intellij.util.io.KeyDescriptor
import org.audux.kornichon.expressions.CompiledExpression
import org.audux.kornichon.expressions.ExpressionCompiler

/**
 * A file-based index of step declarations in Kotlin `steps { }` blocks.
 *
 * The index maps a normalised step expression (e.g. `i have {int} items`) to the files that declare
 * it. Because Kornichon step expressions must be string literals, they can be indexed statically
 * without running any code.
 *
 * The index is intentionally coarse: it keys on the lower-cased expression text so the reference
 * contributor can do the final, precise matching with the expression engine. It deliberately does
 * **not** depend on the Kotlin or Java PSI, so the plugin only needs the base IntelliJ Platform.
 */
public class StepDeclarationIndex : ScalarIndexExtension<String>() {
    override fun getName(): ID<String, Void> = NAME

    override fun getIndexer(): DataIndexer<String, Void, FileContent> = DataIndexer { content ->
        // The index only needs the keys, so the value is always `null`. Kotlin models the Java
        // `Void` type as non-null, so the map is built with a nullable value type and cast.
        val result = HashMap<String, Void?>()
        val text = content.contentAsText.toString()
        for (expression in StepExpressionScanner.extract(text)) {
            result[StepExpressionScanner.normalise(expression)] = null
        }
        @Suppress("UNCHECKED_CAST")
        result as Map<String, Void>
    }

    override fun getKeyDescriptor(): KeyDescriptor<String> = EnumeratorStringDescriptor.INSTANCE

    override fun getVersion(): Int = VERSION

    override fun getInputFilter(): FileBasedIndex.InputFilter = FileBasedIndex.InputFilter { file ->
        file.extension == "kt" || file.extension == "kts" || file.extension == "java"
    }

    override fun dependsOnFileContent(): Boolean = true

    /**
     * Returns every step expression declared in [scope], used to offer completion variants.
     *
     * The index stores normalised (lower-cased) keys, but completion inserts the returned text
     * verbatim, and step matching is case-sensitive. The original, un-normalised expression is
     * therefore recovered from the declaring file so the inserted step matches its declaration.
     */
    public fun allExpressions(project: Project, scope: GlobalSearchScope): List<String> {
        val manager = PsiManager.getInstance(project)
        val expressions = LinkedHashSet<String>()
        for (key in indexKeys(project, scope)) {
            for (virtualFile in FileBasedIndex.getInstance().getContainingFiles(NAME, key, scope)) {
                val psiFile = manager.findFile(virtualFile) ?: continue
                for (match in StepExpressionScanner.findAll(psiFile.text)) {
                    if (StepExpressionScanner.normalise(match.expression) == key) {
                        expressions += match.expression
                    }
                }
            }
        }
        return expressions.toList()
    }

    /**
     * Returns every step declaration in [scope].
     *
     * The index is keyed on the step *expression* (e.g. `i enter the email {string}`), while a
     * feature file contains the *concrete* step text (e.g. `I enter the email "Alice"`). The two
     * never compare equal, so an exact-key lookup would always miss. Instead this returns all
     * candidate declarations and lets the caller filter them with the expression engine, which is
     * the authoritative matcher shared with the runtime.
     *
     * Each declaring file is scanned exactly once, regardless of how many keys it contributes, so
     * the cost is proportional to the number of files rather than keys × files.
     */
    public fun findDeclarations(
        project: Project,
        scope: GlobalSearchScope,
    ): List<StepDeclaration> {
        val manager = PsiManager.getInstance(project)
        val files = LinkedHashSet<com.intellij.openapi.vfs.VirtualFile>()
        for (key in indexKeys(project, scope)) {
            files += FileBasedIndex.getInstance().getContainingFiles(NAME, key, scope)
        }
        val declarations = mutableListOf<StepDeclaration>()
        for (virtualFile in files) {
            val psiFile = manager.findFile(virtualFile) ?: continue
            declarations += collectDeclarations(psiFile)
        }
        return declarations
    }

    /** Returns the index keys that have at least one containing file in [scope]. */
    private fun indexKeys(project: Project, scope: GlobalSearchScope): List<String> {
        val index = FileBasedIndex.getInstance()
        return index.getAllKeys(NAME, project).filter {
            index.getContainingFiles(NAME, it, scope).isNotEmpty()
        }
    }

    private fun collectDeclarations(psiFile: PsiFile): List<StepDeclaration> {
        val result = mutableListOf<StepDeclaration>()
        for (match in StepExpressionScanner.findAll(psiFile.text)) {
            result += StepDeclaration.from(psiFile, match.expression, match.offset)
        }
        return result
    }

    /**
     * Returns whether [text] matches the step [expression], using the same expression engine as the
     * runtime.
     *
     * Compiled expressions are cached because resolution runs on every highlighting pass and the
     * same expressions are matched repeatedly. A malformed expression (which the runtime would
     * reject) simply does not match.
     */
    public fun matches(expression: String, text: String): Boolean {
        val compiled =
            compiledExpressions.getOrPut(expression) {
                runCatching { ExpressionCompiler.compile(expression) }.getOrNull()
            } ?: return false
        return compiled.match(text) != null
    }

    private companion object {
        private val NAME: ID<String, Void> = ID.create("kornichon.step.declarations")
        private const val VERSION = 1

        /**
         * Cache of compiled expressions, keyed by the expression text. `null` marks an expression
         * that failed to compile. Bounded to avoid unbounded growth in a long-lived IDE session.
         */
        private val compiledExpressions =
            object : LinkedHashMap<String, CompiledExpression?>(64, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<String, CompiledExpression?>?,
                ): Boolean = size > MAX_CACHED_EXPRESSIONS
            }

        private const val MAX_CACHED_EXPRESSIONS = 1024
    }
}

/**
 * A lightweight textual scan for step declarations in Kotlin/Java source.
 *
 * It matches the string literal passed to a `Given`/`When`/`Then`/`And`/`But` call. The reference
 * contributor does the authoritative matching with the expression engine; this scan only needs to
 * be good enough to build the index keys. It is deliberately free of any IntelliJ or Kotlin PSI so
 * it can be unit-tested without a running IDE.
 */
internal object StepExpressionScanner {
    /**
     * Matches the string literal passed to a `Given`/`When`/`Then`/`And`/`But` call. The first
     * capture group is the expression text.
     */
    private val STEP_CALL = Regex("""\b(?:Given|When|Then|And|But)\s*\(\s*"([^"]*)"""")

    /** A step expression found in source, with the offset of the expression text. */
    data class Match(val expression: String, val offset: Int)

    /** Returns the step expressions declared in [text]. */
    fun extract(text: String): List<String> = findAll(text).map { it.expression }

    /** Returns every step expression in [text] with its offset. */
    fun findAll(text: String): List<Match> =
        STEP_CALL.findAll(text)
            .map { match ->
                // The capture group starts one character after the opening quote.
                Match(match.groupValues[1], match.range.first + match.value.indexOf('"') + 1)
            }
            .toList()

    /** Normalises an expression for case-insensitive index lookups. */
    fun normalise(expression: String): String = expression.trim().lowercase()
}

/** Convenience accessor for the singleton index instance. */
public val stepDeclarationIndex: StepDeclarationIndex
    get() = FileBasedIndexExtensionHolder.INSTANCE

private object FileBasedIndexExtensionHolder {
    val INSTANCE = StepDeclarationIndex()
}
