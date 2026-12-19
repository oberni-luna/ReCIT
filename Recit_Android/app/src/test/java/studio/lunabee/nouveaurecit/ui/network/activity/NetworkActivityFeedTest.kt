package studio.lunabee.nouveaurecit.ui.network.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.AuthorEntity
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.db.EditionWorkAuthors
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.db.EntityListItemEntity
import studio.lunabee.nouveaurecit.data.db.InventoryItemEntity
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.db.WorkEntity
import studio.lunabee.nouveaurecit.data.db.WorkWithAuthors
import studio.lunabee.nouveaurecit.data.groups.GroupMembership
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.data.model.TransactionType
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.data.network.NetworkPopularity
import studio.lunabee.nouveaurecit.data.network.NetworkPopularityKind
import studio.lunabee.nouveaurecit.ui.lists.NetworkListEntry

/** `NetworkActivityFeedTests`: what Activité reads off the store — copies, lists and works as Room returns them. */
class NetworkActivityFeedTest {
    private val now: Double = 1_800_000_000_000.0
    private val camille: UserEntity = UserEntity(id = "camille", username = "Camille", relation = UserRelation.Friend)
    private val polars: ReaderGroup = ReaderGroup(
        id = "polars",
        name = "Polars",
        admins = listOf(GroupMembership(user = "me")),
        members = listOf(GroupMembership(user = "zoe")),
    )

    private fun work(uri: String, authors: List<AuthorEntity> = emptyList()): WorkWithAuthors = WorkWithAuthors(WorkEntity(uri = uri, title = uri), authors)

    private fun copy(of: List<WorkWithAuthors>, by: String, daysAgo: Double = 1.0): ItemRow {
        val edition: EditionEntity = EditionEntity(uri = "isbn:$by-${of.map { it.work.uri }}", title = "")
        return ItemRow(
            item = InventoryItemEntity(
                id = "item-$by-${of.map { it.work.uri }}-$daysAgo",
                rev = "1",
                editionUri = edition.uri,
                transaction = TransactionType.Inventorying,
                visibility = emptyList(),
                ownerId = by,
                created = now - daysAgo * DAY,
            ),
            edition = edition,
            owner = null,
            editionWorks = EditionWorkAuthors(edition, of),
        )
    }

    private fun list(
        id: String,
        by: String,
        citing: List<String>,
        type: EntityListType = EntityListType.Work,
        createdDaysAgo: Double = 1.0,
    ): ListWithElements = ListWithElements(
        list = EntityListEntity(id = id, name = id, created = now - createdDaysAgo * DAY, type = type, creatorId = by),
        elements = citing.map { EntityListItemEntity(id = "$id-$it", listId = id, uri = it, created = now, entityType = type) },
    )

    private fun feed(items: List<ItemRow>, lists: List<ListWithElements> = emptyList(), works: List<WorkWithAuthors>): NetworkActivityFeed =
        NetworkActivityFeed(
            friends = listOf(camille),
            groups = listOf(polars),
            items = items,
            lists = lists,
            works = works,
            myUserId = "me",
        )

    @Test
    fun an_edition_of_two_works_counts_for_each_and_a_copy_with_no_work_for_nothing() {
        val first: WorkWithAuthors = work("wd:first")
        val second: WorkWithAuthors = work("wd:second")
        val items: List<ItemRow> = listOf(copy(listOf(first, second), "camille"), copy(emptyList(), "camille", daysAgo = 2.0))

        val ranking: Set<String> = feed(items, works = listOf(first, second)).popularity.works.map { it.uri }.toSet()

        assertEquals(setOf("wd:first", "wd:second"), ranking)
    }

    @Test
    fun nouveautes_keep_my_friends_copies_only_newest_first() {
        val lucioles: WorkWithAuthors = work("wd:lucioles")
        val mine: ItemRow = copy(listOf(lucioles), "me", daysAgo = 0.0)
        val stranger: ItemRow = copy(listOf(lucioles), "stranger", daysAgo = 0.0)
        val newer: ItemRow = copy(listOf(lucioles), "camille", daysAgo = 1.0)
        val older: ItemRow = copy(listOf(lucioles), "camille", daysAgo = 5.0)

        val latest: List<ItemRow> = feed(listOf(mine, stranger, newer, older), works = listOf(lucioles)).latestBooks

        assertEquals(listOf(newer.item.id, older.item.id), latest.map { it.item.id })
    }

    @Test
    fun only_lists_of_works_the_store_holds_are_scored_an_authors_list_never() {
        val faye: AuthorEntity = AuthorEntity(uri = "wd:faye", name = "Gaël Faye")
        val petitPays: WorkWithAuthors = work("wd:petit-pays", listOf(faye))
        val lists: List<ListWithElements> = listOf(
            list("works", "camille", listOf("wd:petit-pays", "wd:unknown")),
            list("authors", "camille", listOf("wd:faye"), type = EntityListType.Author),
        )

        val popularity: NetworkPopularity = feed(emptyList(), lists, listOf(petitPays)).popularity

        assertEquals(listOf("wd:petit-pays"), popularity.works.map { it.uri })
        assertEquals(1, popularity.authors.first().score)
    }

    @Test
    fun the_palmares_numbers_only_the_works_the_store_can_name_and_counts_its_minimum_after() {
        val gone: WorkWithAuthors = work("wd:gone")
        val first: WorkWithAuthors = work("wd:first")
        val second: WorkWithAuthors = work("wd:second")
        val third: WorkWithAuthors = work("wd:third")
        val items: List<ItemRow> = listOf(
            copy(listOf(gone), "camille", daysAgo = 1.0),
            copy(listOf(first), "camille", daysAgo = 2.0),
            copy(listOf(second), "camille", daysAgo = 3.0),
            copy(listOf(third), "camille", daysAgo = 4.0),
        )

        val podium: List<ActivityEntity> = feed(items, works = listOf(first, second, third)).podium(NetworkPopularityKind.Works)
        val short: List<ActivityEntity> = feed(items, works = listOf(first, second)).podium(NetworkPopularityKind.Works)

        assertEquals(listOf("wd:first", "wd:second", "wd:third"), podium.map { it.entry.uri })
        assertEquals(listOf(1, 2, 3), podium.map { it.rank })
        assertTrue(short.isEmpty())
    }

    @Test
    fun listes_recentes_come_newest_first_a_group_members_under_the_group() {
        val older: ListWithElements = list("camille", "camille", emptyList(), createdDaysAgo = 9.0)
        val newer: ListWithElements = list("zoe", "zoe", emptyList(), createdDaysAgo = 2.0)

        val recent: List<NetworkListEntry> = feed(emptyList(), listOf(older, newer), emptyList()).recentLists

        assertEquals(listOf("zoe", "camille"), recent.map { it.list.list.id })
        assertEquals("Polars", recent.first().owner.name)
    }

    @Test
    fun a_la_une_names_the_work_and_its_holders() {
        val lucioles: WorkWithAuthors = work("wd:lucioles")
        val items: List<ItemRow> = listOf(copy(listOf(lucioles), "camille", daysAgo = 3.0))
        val lists: List<ListWithElements> = listOf(list("polars", "camille", listOf("wd:lucioles")))

        val activity: NetworkActivity = feed(items, lists, listOf(lucioles)).activity(now)

        assertEquals("wd:lucioles", activity.featured?.entity?.entry?.uri)
        assertEquals(listOf(camille), activity.featured?.holders)
    }

    private companion object {
        const val DAY: Double = 24.0 * 60 * 60 * 1_000
    }
}
