package org.octopusden.octopus.components.registry.server.consistency

/** Read surfaces the scenarios pass to `cell()`. The known-gaps file keys divergences by these. */
enum class Reader {
    V2_JIRA_COMPONENT,
    V2_DETAILED_VERSION,
    AS_CODE_FULL,
    AS_CODE_RESOLVED,
    V4_DETAIL,
}

/** One listed divergence: `scenario/step × reader`, explained by a `TD-NNN` entry. */
data class KnownGap(
    val cell: String,
    val reader: Reader,
    val td: String,
)

/**
 * The known gaps in `editor-resolver-known-gaps.txt` (test resources). One line per entry:
 * `scenario/step | READER | TD-NNN`; `#` starts a comment.
 */
object EditorResolverKnownGaps {
    private const val RESOURCE = "/editor-resolver-known-gaps.txt"

    val entries: List<KnownGap> by lazy {
        val stream =
            requireNotNull(EditorResolverKnownGaps::class.java.getResourceAsStream(RESOURCE)) { "missing $RESOURCE" }
        stream.bufferedReader().use { reader ->
            reader
                .readLines()
                .map { it.substringBefore('#').trim() }
                .filter { it.isNotEmpty() }
                .map { line ->
                    val parts = line.split('|').map { it.trim() }
                    require(parts.size == 3) { "known gap line must be 'scenario/step | READER | TD-NNN': $line" }
                    KnownGap(parts[0], Reader.valueOf(parts[1]), parts[2])
                }
        }
    }

    fun isListed(
        cell: String,
        reader: Reader,
    ): Boolean = entries.any { it.cell == cell && it.reader == reader }
}
