package studio.lunabee.nouveaurecit.ui.network.activity

import java.time.ZoneId
import studio.lunabee.nouveaurecit.data.db.AuthorEntity
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.db.WorkWithAuthors
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.network.NetworkFeaturedPeriod
import studio.lunabee.nouveaurecit.data.network.NetworkPopularity
import studio.lunabee.nouveaurecit.data.network.NetworkPopularityEntry
import studio.lunabee.nouveaurecit.data.network.NetworkPopularityKind
import studio.lunabee.nouveaurecit.data.sorting.SortBook
import studio.lunabee.nouveaurecit.data.sorting.SortPile
import studio.lunabee.nouveaurecit.ui.lists.ListsPresentation
import studio.lunabee.nouveaurecit.ui.lists.ListsTabSections
import studio.lunabee.nouveaurecit.ui.lists.NetworkListEntry
import studio.lunabee.nouveaurecit.ui.search.FriendsCarouselState

/**
 * `NetworkActivityFeed`: what Activité draws, from what the store holds of my network — my friends' latest copies,
 * the lists of my friends and my groups' members, newest first, and the score of each work and author. Pure, built
 * once per store change by Réseau's view model.
 *
 * @param friends My friends.
 * @param groups The groups I belong to (`MyGroups.mine`).
 * @param items Every copy the store holds, the most recently added first.
 * @param lists Every list the store holds.
 * @param works Every work the store holds, with its authors.
 * @param myUserId The signed-in reader.
 */
class NetworkActivityFeed(
    friends: List<UserEntity>,
    groups: List<ReaderGroup>,
    items: List<ItemRow>,
    lists: List<ListWithElements>,
    works: List<WorkWithAuthors>,
    myUserId: String?,
) {
    private val friendsById: Map<String, UserEntity> = friends.associateBy { it.id }

    /** My friends' copies, the most recently added first. */
    val latestBooks: List<ItemRow> = items.filter { it.item.ownerId in friendsById }

    /** The lists of my network, the most recently created first. */
    val recentLists: List<NetworkListEntry> = ListsTabSections.of(lists, myUserId, friends, groups).network
        .sortedByDescending { it.list.list.created }

    val popularity: NetworkPopularity = NetworkPopularity.of(latestBooks, recentLists.map { it.list }, works, myUserId)

    private val worksByUri: Map<String, WorkWithAuthors> = works.associateBy { it.work.uri }
    private val authorsByUri: Map<String, AuthorEntity> = works.flatMap { it.authors }.associateBy { it.uri }

    /** A friend's latest copy of each work, whose cover paints its spine. */
    private val editionsByWork: Map<String, EditionEntity> = buildMap {
        latestBooks.forEach { row ->
            val edition: EditionEntity = row.edition ?: return@forEach
            row.editionWorks?.works.orEmpty().forEach { putIfAbsent(it.work.uri, edition) }
        }
    }

    /** Each author's best ranked work the store holds. */
    private val bestWorkByAuthor: Map<String, WorkWithAuthors> = buildMap {
        popularity.works.forEach { entry ->
            val work: WorkWithAuthors = worksByUri[entry.uri] ?: return@forEach
            work.authors.forEach { putIfAbsent(it.uri, work) }
        }
    }

    /**
     * Every section, with what is at [now] (epoch milliseconds) for À la une and its days in [zone], and Listes
     * récentes' covers from [listCovers], by entity uri.
     */
    fun activity(now: Double, listCovers: Map<String, String?> = emptyMap(), zone: ZoneId = ZoneId.systemDefault()): NetworkActivity {
        return NetworkActivity(
            featured = featured(now, zone),
            latestBooks = latestBooks.take(LATEST_BOOKS_LIMIT),
            hasMoreLatestBooks = latestBooks.size > LATEST_BOOKS_LIMIT,
            podiumWorks = podium(NetworkPopularityKind.Works),
            podiumAuthors = podium(NetworkPopularityKind.Authors),
            recentLists = recentLists.take(RECENT_LISTS_LIMIT).map { listCard(it, listCovers) },
            hasMoreLists = recentLists.size > RECENT_LISTS_LIMIT,
        )
    }

    /** À la une, named, with its holders and its days in [zone], or `null` when nothing circulates enough. */
    fun featured(now: Double, zone: ZoneId = ZoneId.systemDefault()): ActivityFeatured? {
        val entity: ActivityEntity = popularity.featured(now)?.let { work(it, rank = 1) } ?: return null
        return ActivityFeatured(
            entity = entity,
            holders = holders(entity.entry),
            period = NetworkFeaturedPeriod.of(NetworkPopularity.featuredInterval(now), zone),
        )
    }

    /** The palmarès, among what the store can name, numbered after the unnamed are dropped, or nothing under its minimum. */
    fun podium(kind: NetworkPopularityKind): List<ActivityEntity> =
        popularity.podium(kind) { entity(it, kind, rank = 1) != null }
            .mapIndexedNotNull { index, entry -> entity(entry, kind, rank = index + 1) }

    /** The friends who hold the work, the one who added it last first. */
    fun holders(entry: NetworkPopularityEntry): List<UserEntity> = entry.holderIds.mapNotNull(friendsById::get)

    /** The name of a work or an author the store holds — the title a list's piled cover falls back on. */
    fun name(uri: String): String? = worksByUri[uri]?.work?.title ?: authorsByUri[uri]?.name

    private fun listCard(entry: NetworkListEntry, covers: Map<String, String?>): ActivityListCardModel = ActivityListCardModel(
        row = ListsPresentation.row(entry.list, covers, entry.owner),
        pile = SortPile(
            ListsPresentation.previewUris(entry.list.elements).map { uri ->
                SortBook(id = uri, title = name(uri).orEmpty(), coverImageUrl = covers[uri])
            },
        ),
    )

    private fun entity(entry: NetworkPopularityEntry, kind: NetworkPopularityKind, rank: Int): ActivityEntity? = when (kind) {
        NetworkPopularityKind.Works -> work(entry, rank)
        NetworkPopularityKind.Authors -> author(entry, rank)
    }

    private fun work(entry: NetworkPopularityEntry, rank: Int): ActivityEntity? {
        val work: WorkWithAuthors = worksByUri[entry.uri] ?: return null
        val authorNames: String = work.authors.joinToString(", ") { it.name }
        val imageUrl: String? = work.work.image ?: editionsByWork[entry.uri]?.image
        return ActivityEntity(
            kind = NetworkPopularityKind.Works,
            entry = entry,
            rank = rank,
            title = work.work.title,
            subtitle = listOfNotNull(work.work.subtitle, authorNames).firstOrNull { it.isNotEmpty() },
            imageUrl = imageUrl,
            spineImageUrl = editionsByWork[entry.uri]?.image ?: imageUrl,
        )
    }

    private fun author(entry: NetworkPopularityEntry, rank: Int): ActivityEntity? {
        val bestWork: WorkWithAuthors = bestWorkByAuthor[entry.uri] ?: return null
        val author: AuthorEntity = bestWork.authors.firstOrNull { it.uri == entry.uri } ?: return null
        return ActivityEntity(
            kind = NetworkPopularityKind.Authors,
            entry = entry,
            rank = rank,
            title = author.name,
            subtitle = null,
            imageUrl = author.image,
            spineImageUrl = editionsByWork[bestWork.work.uri]?.image ?: bestWork.work.image,
        )
    }

    companion object {
        /** As many as « Chez mes amis » shows; « Tout voir » past them. */
        const val LATEST_BOOKS_LIMIT: Int = FriendsCarouselState.LIMIT

        const val RECENT_LISTS_LIMIT: Int = 4
    }
}
