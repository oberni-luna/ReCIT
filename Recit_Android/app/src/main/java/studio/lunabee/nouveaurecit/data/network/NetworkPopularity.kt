package studio.lunabee.nouveaurecit.data.network

import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.WorkWithAuthors
import studio.lunabee.nouveaurecit.data.model.EntityListType

/**
 * `NetworkPopularity`: how much a work, or an author, circulates in my network — one point per friend who holds
 * the work, whatever their number of copies or editions, and one per network list citing it. An author scores the
 * sum of their works. My copies and my lists never count.
 *
 * Pure: Réseau's view model hands it plain values read from the store, and Activité draws À la une and the
 * palmarès from what comes back.
 *
 * @param copies My friends' copies, one per work of their edition.
 * @param citations The works of my network's lists.
 * @param authorUrisByWork The authors of each work, by work uri. A work missing here gives its author nothing.
 * @param myUserId The signed-in reader, whose copies and lists are left out.
 */
class NetworkPopularity(
    copies: List<NetworkCopy>,
    citations: List<NetworkCitation>,
    authorUrisByWork: Map<String, List<String>>,
    myUserId: String?,
) {
    private val copies: List<NetworkCopy> = copies.filter { it.ownerId != myUserId }
    private val citations: List<NetworkCitation> = citations.filter { it.creatorId != myUserId }

    /** Every work held or cited, all time, best first. */
    val works: List<NetworkPopularityEntry> = rankWorks(this.copies, this.citations)

    /** Every author of a work held or cited, all time, best first. */
    val authors: List<NetworkPopularityEntry> = rankAuthors(works, authorUrisByWork)

    /** The palmarès: the first [PODIUM_LIMIT] entries [isShown] keeps, asking no further, or none under [PODIUM_MINIMUM_COUNT]. */
    fun podium(kind: NetworkPopularityKind, isShown: (NetworkPopularityEntry) -> Boolean = { true }): List<NetworkPopularityEntry> {
        val ranking: List<NetworkPopularityEntry> = when (kind) {
            NetworkPopularityKind.Works -> works
            NetworkPopularityKind.Authors -> authors
        }
        val shown: List<NetworkPopularityEntry> = ranking.asSequence().filter(isShown).take(PODIUM_LIMIT).toList()
        return if (shown.size >= PODIUM_MINIMUM_COUNT) shown else emptyList()
    }

    /** À la une: the best work counting only what was added in the last [FEATURED_WINDOW_MILLIS], or `null` under [FEATURED_MINIMUM_SCORE]. */
    fun featured(now: Double): NetworkPopularityEntry? {
        val since: Double = featuredInterval(now).start
        return rankWorks(copies.filter { it.created >= since }, citations.filter { it.created >= since })
            .firstOrNull()
            ?.takeIf { it.score >= FEATURED_MINIMUM_SCORE }
    }

    companion object {
        /** How far back À la une looks: 30 days. */
        const val FEATURED_WINDOW_MILLIS: Double = 30.0 * 24 * 60 * 60 * 1_000

        /** The score under which À la une says nothing. */
        const val FEATURED_MINIMUM_SCORE: Int = 2

        /** The number of ranked entries under which the palmarès says nothing. */
        const val PODIUM_MINIMUM_COUNT: Int = 3

        /** The number of spines on the plank. */
        const val PODIUM_LIMIT: Int = 8

        /** The days À la une counts: the last [FEATURED_WINDOW_MILLIS], up to [now]. */
        fun featuredInterval(now: Double): ClosedFloatingPointRange<Double> = (now - FEATURED_WINDOW_MILLIS)..now

        /**
         * `NetworkPopularity+Store`: the score of what the store holds of my network.
         *
         * @param friendItems My friends' copies. A copy whose edition names no work counts for nothing.
         * @param networkLists My friends' lists and my groups' members'. Only lists of works cite one, and only a
         *   work the store holds: one it cannot name could not be drawn.
         * @param works The works the store holds, for their authors.
         * @param myUserId The signed-in reader.
         */
        fun of(
            friendItems: List<ItemRow>,
            networkLists: List<ListWithElements>,
            works: List<WorkWithAuthors>,
            myUserId: String?,
        ): NetworkPopularity {
            val copies: List<NetworkCopy> = friendItems.flatMap { row ->
                row.editionWorks?.works.orEmpty().map { NetworkCopy(it.work.uri, row.item.ownerId, row.item.created) }
            }
            val known: Set<String> = works.mapTo(HashSet()) { it.work.uri }
            val citations: List<NetworkCitation> = networkLists
                .filter { it.list.type == EntityListType.Work }
                .flatMap { entry ->
                    val creatorId: String = entry.list.creatorId ?: return@flatMap emptyList()
                    entry.elements
                        .filter { it.uri in known }
                        .map { NetworkCitation(it.uri, entry.list.id, creatorId, it.created) }
                }
            val scored: Set<String> = copies.mapTo(HashSet()) { it.workUri } + citations.map { it.workUri }
            val authorUrisByWork: Map<String, List<String>> = works
                .filter { it.work.uri in scored }
                .distinctBy { it.work.uri }
                .associate { it.work.uri to it.authors.map { author -> author.uri } }
            return NetworkPopularity(copies, citations, authorUrisByWork, myUserId)
        }

        private fun rankWorks(copies: List<NetworkCopy>, citations: List<NetworkCitation>): List<NetworkPopularityEntry> {
            val copiesByWork: Map<String, List<NetworkCopy>> = copies.groupBy { it.workUri }
            val citationsByWork: Map<String, List<NetworkCitation>> = citations.groupBy { it.workUri }
            return ranked(
                (copiesByWork.keys + citationsByWork.keys).map { uri ->
                    val workCopies: List<NetworkCopy> = copiesByWork[uri].orEmpty()
                    val workCitations: List<NetworkCitation> = citationsByWork[uri].orEmpty()
                    val holderIds: List<String> = holders(workCopies)
                    NetworkPopularityEntry(
                        uri = uri,
                        holderIds = holderIds,
                        copyCount = holderIds.size,
                        listCount = workCitations.map { it.listId }.distinct().size,
                        latest = (workCopies.map { it.created } + workCitations.map { it.created }).maxOrNull() ?: 0.0,
                    )
                },
            )
        }

        private fun rankAuthors(works: List<NetworkPopularityEntry>, authorUrisByWork: Map<String, List<String>>): List<NetworkPopularityEntry> {
            val worksByAuthor: MutableMap<String, MutableList<NetworkPopularityEntry>> = linkedMapOf()
            works.forEach { work ->
                authorUrisByWork[work.uri].orEmpty().distinct().forEach { worksByAuthor.getOrPut(it) { mutableListOf() } += work }
            }
            return ranked(
                worksByAuthor.map { (uri, authorWorks) ->
                    val newestFirst: List<NetworkPopularityEntry> = authorWorks.sortedByDescending { it.latest }
                    NetworkPopularityEntry(
                        uri = uri,
                        holderIds = newestFirst.flatMap { it.holderIds }.distinct(),
                        copyCount = authorWorks.sumOf { it.copyCount },
                        listCount = authorWorks.sumOf { it.listCount },
                        latest = newestFirst.firstOrNull()?.latest ?: 0.0,
                    )
                },
            )
        }

        /** Best score first; a tie goes to the most recently added, then to the uri, so the order never moves between two readings. */
        private fun ranked(entries: List<NetworkPopularityEntry>): List<NetworkPopularityEntry> = entries.sortedWith(
            compareByDescending<NetworkPopularityEntry> { it.score }.thenByDescending { it.latest }.thenBy { it.uri },
        )

        /** Each owner once, the one who added a copy last first. */
        private fun holders(copies: List<NetworkCopy>): List<String> = copies
            .groupBy { it.ownerId }
            .mapValues { (_, owned) -> owned.maxOf { it.created } }
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .map { it.key }
    }
}
