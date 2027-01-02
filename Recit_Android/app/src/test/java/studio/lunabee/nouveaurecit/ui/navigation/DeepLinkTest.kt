package studio.lunabee.nouveaurecit.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.db.EntityListItemEntity
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.network.dto.EntityResultDto

class DeepLinkTest {
    @Test
    fun an_entity_link_carries_its_uri_whatever_its_prefix() {
        assertEquals(DeepLink.Entity("isbn:9782070360024"), DeepLink.parse("https://link.exlibris.lunabee.ovh/entity/isbn:9782070360024"))
        assertEquals(DeepLink.Entity("wd:Q535"), DeepLink.parse("https://link.exlibris.lunabee.ovh/entity/wd:Q535"))
    }

    @Test
    fun another_host_another_path_or_a_uri_without_a_prefix_is_not_a_link() {
        listOf(
            "https://inventaire.io/entity/wd:Q535",
            "http://link.exlibris.lunabee.ovh/entity/wd:Q535",
            "https://link.exlibris.lunabee.ovh/shelves/olivier",
            "https://link.exlibris.lunabee.ovh/entity/Q535",
            "https://link.exlibris.lunabee.ovh/entity/wd:",
            "https://link.exlibris.lunabee.ovh/entity/wd:Q535/edit",
            "https://link.exlibris.lunabee.ovh/",
            "https://link.exlibris.lunabee.ovh/entity/wd:Q1%7Cwd:Q2",
            "https://link.exlibris.lunabee.ovh/entity/wd:Q1%26autocreate=true",
            "https://link.exlibris.lunabee.ovh/entity/foo:bar",
            "not a url",
        ).forEach { url -> assertNull(url, DeepLink.parse(url)) }
    }

    @Test
    fun a_url_on_the_links_domain_that_is_no_link_goes_to_the_same_path_and_query_on_inventaire_io() {
        mapOf(
            "https://link.exlibris.lunabee.ovh/users/a%7Cb" to "https://inventaire.io/users/a%7Cb",
            "https://link.exlibris.lunabee.ovh/users/a|b" to "https://inventaire.io/users/a|b",
            "https://link.exlibris.lunabee.ovh/users/maxlath/inventory" to "https://inventaire.io/users/maxlath/inventory",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/elements/x?lang=fr" to
                "https://inventaire.io/lists/$LIST_ID/elements/x?lang=fr",
        ).forEach { (url, web) ->
            assertNull(url, DeepLink.parse(url))
            assertEquals(url, web, DeepLink.inventaireUrl(url))
        }
    }

    @Test
    fun a_link_goes_to_the_same_page_on_inventaire_io_as_its_fallback() {
        val url: String = "https://link.exlibris.lunabee.ovh/entity/wd:Q535"
        assertEquals(DeepLink.parse(url)?.webUrl, DeepLink.inventaireUrl(url))
    }

    @Test
    fun a_url_on_another_domain_or_scheme_has_no_page_on_inventaire_io() {
        listOf(
            "https://inventaire.io/users/maxlath",
            "http://link.exlibris.lunabee.ovh/users/maxlath",
            "https://link.exlibris.lunabee.ovh.example.com/users/maxlath",
            "https://link.exlibris.lunabee.ovh@example.com/users/maxlath",
            "not a url",
        ).forEach { url -> assertNull(url, DeepLink.inventaireUrl(url)) }
    }

    @Test
    fun a_reader_link_carries_the_username_as_typed() {
        mapOf(
            "https://link.exlibris.lunabee.ovh/users/OlivierB_test4" to "OlivierB_test4",
            "https://link.exlibris.lunabee.ovh/users/maxlath" to "maxlath",
            "https://link.exlibris.lunabee.ovh/users/Ana%C3%AFs" to "Anaïs",
            "https://link.exlibris.lunabee.ovh/users/ab" to "ab",
        ).forEach { (url, username) -> assertEquals(url, DeepLink.User(username), DeepLink.parse(url)) }
    }

    @Test
    fun a_group_link_carries_its_slug() {
        mapOf(
            "https://link.exlibris.lunabee.ovh/groups/le-club-de-lecture" to "le-club-de-lecture",
            "https://link.exlibris.lunabee.ovh/groups/le-club-de-lecture.2" to "le-club-de-lecture.2",
            "https://link.exlibris.lunabee.ovh/groups/lecture-%C3%A0-chamb%C3%A9ry" to "lecture-à-chambéry",
        ).forEach { (url, slug) -> assertEquals(url, DeepLink.Group(slug), DeepLink.parse(url)) }
    }

    @Test
    fun a_username_or_a_slug_outside_inventaires_rule_is_not_a_link() {
        listOf(
            "https://link.exlibris.lunabee.ovh/users/a%7Cb",
            "https://link.exlibris.lunabee.ovh/users/a%26usernames=b",
            "https://link.exlibris.lunabee.ovh/users/a",
            "https://link.exlibris.lunabee.ovh/users/abcdefghijklmnopqrstu",
            "https://link.exlibris.lunabee.ovh/users/max.lath",
            "https://link.exlibris.lunabee.ovh/users/max-lath",
            "https://link.exlibris.lunabee.ovh/users/maxlath/inventory",
            "https://link.exlibris.lunabee.ovh/users",
            "http://link.exlibris.lunabee.ovh/users/maxlath",
            "https://inventaire.io/users/maxlath",
            "https://link.exlibris.lunabee.ovh/groups/a%26b",
            "https://link.exlibris.lunabee.ovh/groups/a%7Cb",
            "https://link.exlibris.lunabee.ovh/groups/a%3Fslug=b",
            "https://link.exlibris.lunabee.ovh/groups/le%20club",
            "https://link.exlibris.lunabee.ovh/groups/le-club.",
            "https://link.exlibris.lunabee.ovh/groups/le-club/members",
            "https://link.exlibris.lunabee.ovh/groups",
            "http://link.exlibris.lunabee.ovh/groups/le-club-de-lecture",
            "https://inventaire.io/groups/le-club-de-lecture",
        ).forEach { url -> assertNull(url, DeepLink.parse(url)) }
    }

    @Test
    fun an_invitation_comes_on_the_apps_domain_or_under_its_own_scheme() {
        mapOf(
            "https://link.exlibris.lunabee.ovh/invite/OlivierB_test4" to "OlivierB_test4",
            "https://link.exlibris.lunabee.ovh/invite/Ana%C3%AFs" to "Anaïs",
            "exlibris://invite/OlivierB_test4" to "OlivierB_test4",
            "exlibris://invite/Ana%C3%AFs" to "Anaïs",
        ).forEach { (url, username) -> assertEquals(url, DeepLink.Invite(username), DeepLink.parse(url)) }
    }

    @Test
    fun the_apps_scheme_carries_nothing_but_an_invitation_to_a_valid_username() {
        listOf(
            "exlibris://users/maxlath",
            "exlibris://entity/wd:Q535",
            "exlibris://link.exlibris.lunabee.ovh/invite/maxlath",
            "exlibris:///invite/maxlath",
            "exlibris://invite",
            "exlibris://invite/",
            "exlibris://invite/a",
            "exlibris://invite/a%26b",
            "exlibris://invite/maxlath/inventory",
            "exlibris://invite/invite/maxlath",
            "https://invite/maxlath",
            "https://link.exlibris.lunabee.ovh/invite",
            "https://link.exlibris.lunabee.ovh/invite/a%7Cb",
            "https://link.exlibris.lunabee.ovh/invite/maxlath/inventory",
        ).forEach { url -> assertNull(url, DeepLink.parse(url)) }
    }

    @Test
    fun an_invitation_is_the_readers_page_on_inventaire() {
        assertEquals("https://inventaire.io/users/maxlath", DeepLink.Invite("maxlath").webUrl)
        assertEquals(
            "https://inventaire.io/users/max.lath?lang=fr",
            DeepLink.inventaireUrl("https://link.exlibris.lunabee.ovh/invite/max.lath?lang=fr"),
        )
        assertEquals(
            "https://inventaire.io/groups/invite/x",
            DeepLink.inventaireUrl("https://link.exlibris.lunabee.ovh/groups/invite/x"),
        )
        assertNull(DeepLink.inventaireUrl("exlibris://invite/max.lath"))
    }

    @Test
    fun a_list_link_carries_its_id_and_the_element_it_names_if_any() {
        assertEquals(DeepLink.EntityList(LIST_ID), DeepLink.parse("https://link.exlibris.lunabee.ovh/lists/$LIST_ID"))
        assertEquals(
            DeepLink.EntityList(LIST_ID, ELEMENT_ID),
            DeepLink.parse("https://link.exlibris.lunabee.ovh/lists/$LIST_ID/element/$ELEMENT_ID"),
        )
    }

    @Test
    fun a_list_id_or_an_element_id_that_is_not_a_couchdb_id_is_not_a_link() {
        listOf(
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID%7C$LIST_ID",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/element/a%26b",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/element/$ELEMENT_ID%26ids=x",
            "https://link.exlibris.lunabee.ovh/lists/88B00676D608D9D53C5974FD9BC1009A",
            "https://link.exlibris.lunabee.ovh/lists/88b00676d608d9d53c5974fd9bc1009",
            "https://link.exlibris.lunabee.ovh/lists/${LIST_ID}0",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/element",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/elements/$ELEMENT_ID",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/element/$ELEMENT_ID/edit",
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/$ELEMENT_ID",
            "https://link.exlibris.lunabee.ovh/lists",
            "https://link.exlibris.lunabee.ovh/list/$LIST_ID",
            "http://link.exlibris.lunabee.ovh/lists/$LIST_ID",
            "https://inventaire.io/lists/$LIST_ID",
        ).forEach { url -> assertNull(url, DeepLink.parse(url)) }
    }

    @Test
    fun a_copy_link_and_an_etagere_link_carry_their_id() {
        assertEquals(DeepLink.Item(ITEM_ID), DeepLink.parse("https://link.exlibris.lunabee.ovh/items/$ITEM_ID"))
        assertEquals(DeepLink.Shelf(SHELF_ID), DeepLink.parse("https://link.exlibris.lunabee.ovh/shelves/$SHELF_ID"))
    }

    @Test
    fun a_copy_id_or_an_etagere_id_that_is_not_a_couchdb_id_is_not_a_link() {
        listOf(
            "https://link.exlibris.lunabee.ovh/items/$ITEM_ID%7C$ITEM_ID",
            "https://link.exlibris.lunabee.ovh/items/$ITEM_ID%26ids=$ITEM_ID",
            "https://link.exlibris.lunabee.ovh/shelves/$SHELF_ID%7C$SHELF_ID",
            "https://link.exlibris.lunabee.ovh/shelves/$SHELF_ID%26with-items-ids=true",
            "https://link.exlibris.lunabee.ovh/items/D3E1127CFC074506949A3C9396E4BCCB",
            "https://link.exlibris.lunabee.ovh/items/${ITEM_ID}0",
            "https://link.exlibris.lunabee.ovh/shelves/2b8c1752cc1195dafc3a8910f80822d",
            "https://link.exlibris.lunabee.ovh/items/$ITEM_ID/edit",
            "https://link.exlibris.lunabee.ovh/shelves/$SHELF_ID/items",
            "https://link.exlibris.lunabee.ovh/items",
            "https://link.exlibris.lunabee.ovh/item/$ITEM_ID",
            "https://link.exlibris.lunabee.ovh/shelf/$SHELF_ID",
            "http://link.exlibris.lunabee.ovh/items/$ITEM_ID",
            "https://inventaire.io/shelves/$SHELF_ID",
        ).forEach { url -> assertNull(url, DeepLink.parse(url)) }
    }

    @Test
    fun an_element_id_opens_the_list_on_that_elements_entity() {
        val list = listWithElements("e1" to "wd:Q1", "e2" to "wd:Q2", "e3" to "wd:Q3")
        assertEquals(Destination.EntityList(LIST_ID, "wd:Q3"), DeepLink.listDestination(list, "e3"))
    }

    @Test
    fun an_element_gone_from_the_list_or_none_at_all_opens_it_on_its_first_element() {
        val list = listWithElements("e1" to "wd:Q1")
        assertEquals(Destination.EntityList(LIST_ID, null), DeepLink.listDestination(list, "gone"))
        assertEquals(Destination.EntityList(LIST_ID, null), DeepLink.listDestination(list, null))
    }

    @Test
    fun a_link_falls_back_to_the_same_page_on_inventaire() {
        assertEquals("https://inventaire.io/entity/wd:Q535", DeepLink.Entity("wd:Q535").webUrl)
        assertEquals("https://inventaire.io/users/maxlath", DeepLink.User("maxlath").webUrl)
        assertEquals("https://inventaire.io/groups/le-club-de-lecture", DeepLink.Group("le-club-de-lecture").webUrl)
        assertEquals("https://inventaire.io/lists/$LIST_ID", DeepLink.EntityList(LIST_ID).webUrl)
        assertEquals(
            "https://inventaire.io/lists/$LIST_ID/element/$ELEMENT_ID",
            DeepLink.EntityList(LIST_ID, ELEMENT_ID).webUrl,
        )
        assertEquals("https://inventaire.io/items/$ITEM_ID", DeepLink.Item(ITEM_ID).webUrl)
        assertEquals("https://inventaire.io/shelves/$SHELF_ID", DeepLink.Shelf(SHELF_ID).webUrl)
    }

    @Test
    fun every_link_built_then_read_gives_itself_back() {
        listOf(
            DeepLink.Entity("isbn:9782070360024"),
            DeepLink.Entity("wd:Q535"),
            DeepLink.Entity("inv:$ITEM_ID"),
            DeepLink.User("OlivierB_test4"),
            DeepLink.User("Anaïs"),
            DeepLink.Group("le-club-de-lecture.2"),
            DeepLink.Group("lecture-à-chambéry"),
            DeepLink.EntityList(LIST_ID),
            DeepLink.EntityList(LIST_ID, ELEMENT_ID),
            DeepLink.Item(ITEM_ID),
            DeepLink.Shelf(SHELF_ID),
            DeepLink.Invite("Anaïs"),
        ).forEach { link ->
            val url: String? = link.url
            assertNotNull(link.toString(), url)
            assertEquals(url, link, DeepLink.parse(url.orEmpty()))
        }
    }

    @Test
    fun a_link_is_built_on_the_apps_domain_with_inventaires_path() {
        assertEquals(
            "https://link.exlibris.lunabee.ovh/entity/isbn:9782070360024",
            DeepLink.Entity("isbn:9782070360024").url,
        )
        assertEquals("https://link.exlibris.lunabee.ovh/users/Ana%C3%AFs", DeepLink.User("Anaïs").url)
        assertEquals(
            "https://link.exlibris.lunabee.ovh/lists/$LIST_ID/element/$ELEMENT_ID",
            DeepLink.EntityList(LIST_ID, ELEMENT_ID).url,
        )
        assertEquals("https://link.exlibris.lunabee.ovh/shelves/$SHELF_ID", DeepLink.Shelf(SHELF_ID).url)
        assertEquals("https://link.exlibris.lunabee.ovh/invite/maxlath", DeepLink.Invite("maxlath").url)
    }

    @Test
    fun a_value_no_link_can_carry_builds_no_link() {
        listOf(
            DeepLink.EntityList("optimistic:$LIST_ID"),
            DeepLink.EntityList(LIST_ID, "optimistic:$ELEMENT_ID"),
            DeepLink.Shelf("optimistic:$SHELF_ID"),
            DeepLink.User("a"),
            DeepLink.Invite("a"),
            DeepLink.Group("le club"),
            DeepLink.Entity("Q535"),
        ).forEach { link -> assertNull(link.toString(), link.url) }
    }

    @Test
    fun a_reader_opens_their_profile_on_reseau_and_my_own_name_the_profil_sheet() {
        assertEquals(LinkTarget.Screen(AppTab.Network, Destination.User("reader")), DeepLink.userTarget("reader", "me"))
        assertEquals(LinkTarget.Screen(AppTab.Network, Destination.User("reader")), DeepLink.userTarget("reader", null))
        assertEquals(LinkTarget.Profile, DeepLink.userTarget("me", "me"))
    }

    @Test
    fun an_edition_opens_its_book_a_work_its_best_edition_a_person_their_screen() {
        assertEquals(Destination.Book(BookAnchor.Edition("inv:abc")), DeepLink.destination(entity("inv:abc", "edition")))
        assertEquals(
            Destination.Book(BookAnchor.BestEditionOfWork("wd:Q1", "Titre", null)),
            DeepLink.destination(entity("wd:Q1", "work")),
        )
        assertEquals(Destination.Author("wd:Q535"), DeepLink.destination(entity("wd:Q535", "human")))
        assertNull(DeepLink.destination(entity("wd:Q2", "serie")))
        assertNull(DeepLink.destination(entity("wd:Q3", null)))
    }

    private fun entity(uri: String, type: String?): EntityResultDto =
        EntityResultDto(uri = uri, type = type, labels = mapOf("fr" to "Titre"))

    private fun listWithElements(vararg elements: Pair<String, String>): ListWithElements = ListWithElements(
        list = EntityListEntity(id = LIST_ID, name = "Recommandés", creatorId = "lea"),
        elements = elements.map { (id, uri) -> EntityListItemEntity(id = id, listId = LIST_ID, uri = uri) },
    )

    private companion object {
        const val LIST_ID: String = "88b00676d608d9d53c5974fd9bc1009a"
        const val ELEMENT_ID: String = "88b00676d608d9d53c5974fd9bc8a871"
        const val ITEM_ID: String = "d3e1127cfc074506949a3c9396e4bccb"
        const val SHELF_ID: String = "2b8c1752cc1195dafc3a8910f80822df"
    }
}
