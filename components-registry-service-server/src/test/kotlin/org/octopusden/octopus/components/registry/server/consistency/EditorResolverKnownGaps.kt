package org.octopusden.octopus.components.registry.server.consistency

/** Read surfaces that must return what v4 wrote. The known-gaps file keys divergences by these. */
enum class Reader {
    V2_DETAILED_COMPONENT,
    V2_DETAILED_VERSION,
    V2_VCS_SETTINGS,
    V2_JIRA_COMPONENT,
    V3_PROJECTION,
    AS_CODE_FULL,
    AS_CODE_RESOLVED,
    V4_DETAIL,
    PREVIEW,
}

/** One listed divergence: `scenario × reader`, explained by a `TD-NNN` entry. */
data class KnownGap(
    val scenario: String,
    val reader: Reader,
    val td: String,
)

/**
 * The known gaps in `editor-resolver-known-gaps.txt` (test resources). One line per entry:
 * `scenario | READER | TD-NNN`; `#` starts a comment.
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
                    require(parts.size == 3) { "known gap line must be 'scenario | READER | TD-NNN': $line" }
                    KnownGap(parts[0], Reader.valueOf(parts[1]), parts[2])
                }
        }
    }

    fun isListed(
        scenario: String,
        reader: Reader,
    ): Boolean = entries.any { it.scenario == scenario && it.reader == reader }
}
