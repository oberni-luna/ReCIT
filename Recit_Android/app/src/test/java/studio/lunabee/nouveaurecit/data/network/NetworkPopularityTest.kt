package studio.lunabee.nouveaurecit.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `NetworkPopularityTests`: one point per friend holding a work, one per network list citing it, mine never. */
class NetworkPopularityTest {
    private val now: Double = 1_800_000_000_000.0

    private fun daysAgo(days: Double): Double = now - days * DAY

    private fun copy(workUri: String, by: String, daysAgo: Double = 1.0): NetworkCopy = NetworkCopy(workUri, by, daysAgo(daysAgo))

    private fun citation(workUri: String, inList: String, by: String = "lea", daysAgo: Double = 1.0): NetworkCitation =
        NetworkCitation(workUri, inList, by, daysAgo(daysAgo))

    private fun popularity(
        copies: List<NetworkCopy> = emptyList(),
        citations: List<NetworkCitation> = emptyList(),
        authorUrisByWork: Map<String, List<String>> = emptyMap(),
    ): NetworkPopularity = NetworkPopularity(copies, citations, authorUrisByWork, myUserId = "me")

    @Test
    fun a_friend_holding_two_editions_of_a_work_counts_one() {
        val ranking: NetworkPopularity = popularity(copies = listOf(copy("wd:lucioles", "camille"), copy("wd:lucioles", "camille", daysAgo = 4.0)))

        val entry: NetworkPopularityEntry = ranking.works.first()
        assertEquals(1, entry.copyCount)
        assertEquals(listOf("camille"), entry.holderIds)
        assertEquals(1, entry.score)
    }

    @Test
    fun my_own_copy_and_my_own_list_count_nothing() {
        val ranking: NetworkPopularity = popularity(
            copies = listOf(copy("wd:lucioles", "me")),
            citations = listOf(citation("wd:lucioles", "my-list", by = "me")),
        )

        assertTrue(ranking.works.isEmpty())
    }

    @Test
    fun two_lists_citing_a_work_count_two() {
        val ranking: NetworkPopularity = popularity(citations = listOf(citation("wd:lucioles", "polars"), citation("wd:lucioles", "janvier", by = "remi")))

        val entry: NetworkPopularityEntry = ranking.works.first()
        assertEquals(2, entry.listCount)
        assertEquals(0, entry.copyCount)
        assertEquals(2, entry.score)
    }

    @Test
    fun an_author_scores_the_sum_of_their_works() {
        val ranking: NetworkPopularity = popularity(
            copies = listOf(copy("wd:petit-pays", "camille"), copy("wd:petit-pays", "remi"), copy("wd:jacaranda", "camille")),
            citations = listOf(citation("wd:jacaranda", "polars")),
            authorUrisByWork = mapOf("wd:petit-pays" to listOf("wd:gael-faye"), "wd:jacaranda" to listOf("wd:gael-faye")),
        )

        val author: NetworkPopularityEntry = ranking.authors.first()
        assertEquals("wd:gael-faye", author.uri)
        assertEquals(4, author.score)
        assertEquals(3, author.copyCount)
        assertEquals(1, author.listCount)
        assertEquals(1, ranking.authors.size)
    }

    @Test
    fun a_tie_goes_to_the_most_recently_added() {
        val ranking: NetworkPopularity = popularity(copies = listOf(copy("wd:older", "camille", daysAgo = 10.0), copy("wd:newer", "remi", daysAgo = 2.0)))

        assertEquals(listOf("wd:newer", "wd:older"), ranking.works.map { it.uri })
    }

    @Test
    fun a_copy_added_31_days_ago_counts_in_the_palmares_not_a_la_une() {
        val ranking: NetworkPopularity = popularity(
            copies = listOf(
                copy("wd:lucioles", "camille", daysAgo = 31.0),
                copy("wd:lucioles", "remi", daysAgo = 31.0),
                copy("wd:lucioles", "ines", daysAgo = 3.0),
            ),
        )

        assertEquals(3, ranking.works.first().score)
        assertNull(ranking.featured(now))
    }

    @Test
    fun a_friends_copy_and_a_friends_list_this_week_put_the_work_a_la_une() {
        val ranking: NetworkPopularity = popularity(
            copies = listOf(copy("wd:lucioles", "camille", daysAgo = 3.0)),
            citations = listOf(citation("wd:lucioles", "polars", daysAgo = 2.0)),
        )

        val featured: NetworkPopularityEntry? = ranking.featured(now)
        assertNotNull(featured)
        assertEquals("wd:lucioles", featured?.uri)
        assertEquals(1, featured?.copyCount)
        assertEquals(1, featured?.listCount)
    }

    @Test
    fun under_two_points_over_the_last_30_days_nothing_is_a_la_une() {
        assertNull(popularity(copies = listOf(copy("wd:lucioles", "camille"))).featured(now))
    }

    @Test
    fun the_palmares_shows_from_three_works_and_its_filter_stops_at_eight() {
        val two: NetworkPopularity = popularity(copies = listOf(copy("wd:a", "camille"), copy("wd:b", "camille")))
        val ten: NetworkPopularity = popularity(copies = (0 until 10).map { copy("wd:$it", "camille") })

        var asked: Int = 0
        val kept: List<NetworkPopularityEntry> = ten.podium(NetworkPopularityKind.Works) {
            asked += 1
            true
        }

        assertTrue(two.podium(NetworkPopularityKind.Works).isEmpty())
        assertEquals(NetworkPopularity.PODIUM_LIMIT, ten.podium(NetworkPopularityKind.Works).size)
        assertEquals(NetworkPopularity.PODIUM_LIMIT, kept.size)
        assertEquals(NetworkPopularity.PODIUM_LIMIT, asked)
    }

    @Test
    fun holders_come_the_one_who_added_it_last_first() {
        val ranking: NetworkPopularity = popularity(copies = listOf(copy("wd:lucioles", "camille", daysAgo = 5.0), copy("wd:lucioles", "remi", daysAgo = 1.0)))

        assertEquals(listOf("remi", "camille"), ranking.works.first().holderIds)
    }

    private companion object {
        const val DAY: Double = 24.0 * 60 * 60 * 1_000
    }
}
