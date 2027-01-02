package studio.lunabee.nouveaurecit.data.creation

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import studio.lunabee.nouveaurecit.data.PhoneLocaleRule
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import java.util.Locale

/**
 * `EntityCreationModelEntityTests` (iOS feature 0057): reading and saving a work or a person on its own,
 * against a local server — every request is redirected from inventaire.io to it. What is asserted is
 * what the form opens on, the order of the calls (the person created before the claim that names them,
 * the claims before the labels) and what a failure halfway leaves: what landed is not sent again.
 */
class EntityCreationRepositoryEntityTest {
    @get:Rule
    val phone: PhoneLocaleRule = PhoneLocaleRule(Locale.FRENCH)

    private lateinit var server: MockWebServer
    private lateinit var repository: EntityCreationRepository

    private val workUri: String = "inv:work"

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = EntityCreationRepository(api = ApiService(client("session")), publicApi = ApiService(client("public")))
    }

    @After
    fun tearDown() {
        server.close()
    }

    /** A client sent to the local server, which says in a header which of the two it is. */
    private fun client(name: String): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val redirected = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
            chain.proceed(chain.request().newBuilder().url(redirected).header(CLIENT_HEADER, name).build())
        }
        .build()

    private fun answer(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    private fun ok() = answer("""{"ok":true}""")

    private fun requests(): List<RecordedRequest> = List(server.requestCount) { server.takeRequest() }

    private fun body(request: RecordedRequest): String = request.body?.utf8().orEmpty()

    private fun claim(request: RecordedRequest): EditionClaimUpdate =
        ApiService.DefaultJson.decodeFromString(EditionClaimUpdate.serializer(), body(request))

    private fun label(request: RecordedRequest): EntityLabelUpdate =
        ApiService.DefaultJson.decodeFromString(EntityLabelUpdate.serializer(), body(request))

    /** A work as it opens: titled in French, one author, a type. */
    private fun opened(): EntityEdit = EntityEdit.open(
        uri = workUri,
        labels = mapOf("fr" to "Lucioles"),
        properties = EditionProperties(catalogue = EditionPropertyCatalogue.Work)
            .add(EditionEntityValue(uri = "inv:lucie", label = "Lucie Durand"), WorkProperties.Author)
            .setLiteral(ClaimLiteral.Text("wd:Q7725634"), WorkProperties.Type),
    )

    // Reading

    @Test
    fun aWorkIsReadCookielessInItsCatalogueItsEntitiesNamedByASecondCall() = runTest {
        answer(
            """{"entities":{"inv:work":{"uri":"inv:work","type":"work","originalLang":"fr",
              "labels":{"en":"Fireflies","fr":"Lucioles","it":"Lucciole"},
              "claims":{"wdt:P31":["wd:Q7725634"],"wdt:P50":["inv:lucie"],"wdt:P407":["wd:Q150"],"wdt:P1545":["2"],
                "wdt:P648":["OL36858W"]}}}}""",
        )
        answer(
            """{"entities":{"inv:lucie":{"uri":"inv:lucie","labels":{"fr":"Lucie Durand"}},
              "wd:Q150":{"uri":"wd:Q150","labels":{"fr":"français"}}}}""",
        )

        val edit: EntityEdit = repository.editableEntity(workUri)

        assertEquals(EditionPropertyCatalogue.Work, edit.catalogue)
        // One field for the original language, which is the one shown; the others open on what the entity has.
        assertEquals(listOf("fr"), edit.labels.map { it.language })
        assertEquals("Fireflies", edit.addingLabel("en").labels.last().value)
        assertEquals("Lucioles", edit.displayName)
        assertEquals(listOf("Lucie Durand"), edit.properties.entities(WorkProperties.Author).map { it.label })
        // A work's `wdt:P407` is its original language, an entity.
        assertEquals(listOf("français"), edit.properties.entities(WorkProperties.OriginalLanguage).map { it.label })
        assertEquals(ClaimLiteral.Text("2"), edit.properties.literal(WorkProperties.SeriesOrdinal))
        assertEquals(ClaimLiteral.Text("wd:Q7725634"), edit.properties.literal(WorkProperties.Type))
        assertFalse(edit.hasChanges)

        val requests: List<RecordedRequest> = requests()
        assertEquals(listOf("public", "public"), requests.map { it.headers[CLIENT_HEADER] })
        assertEquals("info|claims|labels", requests[0].url.queryParameter("attributes"))
        // With a `lang` the server answers one label, and the others would be written over unseen.
        assertNull(requests[0].url.queryParameter("lang"))
        assertEquals("inv:lucie|wd:Q150", requests[1].url.queryParameter("uris"))
        assertEquals("fr", requests[1].url.queryParameter("lang"))
    }

    @Test
    fun aPersonIsReadInTheirCatalogue() = runTest {
        answer(
            """{"entities":{"inv:lucie":{"uri":"inv:lucie","type":"human","labels":{"fr":"Lucie Durand"},
              "claims":{"wdt:P742":["L. D."],"wdt:P569":["1971-06"]}}}}""",
        )

        val edit: EntityEdit = repository.editableEntity("inv:lucie")

        assertEquals(EditionPropertyCatalogue.Human, edit.catalogue)
        assertEquals(listOf(ClaimLiteral.Text("L. D.")), edit.properties.values(HumanProperties.Pseudonym).mapNotNull { it.claim })
        assertEquals(ClaimLiteral.Text("1971-06"), edit.properties.literal(HumanProperties.BirthDate))
        // Nothing named: no second call.
        assertEquals(1, server.requestCount)
    }

    @Test
    fun aWikidataWorkIsReadLikeAnyOther() = runTest {
        answer(
            """{"entities":{"wd:Q1":{"uri":"wd:Q1","type":"work","originalLang":"it",
              "labels":{"de":"Der Graf von Monte Christo","fr":"Le Comte de Monte-Cristo","it":"Il conte di Montecristo"}}}}""",
        )

        val edit: EntityEdit = repository.editableEntity("wd:Q1")

        assertEquals("wd:Q1", edit.uri)
        assertEquals(EditionPropertyCatalogue.Work, edit.catalogue)
        assertEquals("Le Comte de Monte-Cristo", edit.displayName)
        assertEquals(listOf("fr", "it"), edit.labels.map { it.language })
        assertEquals("Der Graf von Monte Christo", edit.addingLabel("de").labels.last().value)
        assertFalse(edit.addingLabel("de").hasChanges)
        assertNull(requests().single().url.queryParameter("lang"))
    }

    @Test
    fun anEditionIsNotOpenedWhereverItLives() = runTest {
        answer("""{"entities":{"wd:Q2":{"uri":"wd:Q2","type":"edition"}}}""")
        answer("""{"entities":{"inv:e":{"uri":"inv:e","type":"edition"}}}""")
        for (uri in listOf("wd:Q2", "inv:e")) {
            try {
                repository.editableEntity(uri)
                fail("expected a failure for $uri")
            } catch (_: NetworkError.BadResponse) {
            }
        }
    }

    // Saving

    @Test
    fun aPersonToCreateGoesFirstThenEachClaimThenTheLabels() = runTest {
        answer("""{"entity":{"uri":"inv:illustrator"}}""")
        ok()
        ok()
        ok()
        val start: EntityEdit = opened()
        val edit: EntityEdit = start
            .copy(
                properties = start.properties
                    .add(EditionEntityValue(label = "Paul Martin"), WorkProperties.roles[1])
                    .setLiteral(ClaimLiteral.Text("wd:Q1004"), WorkProperties.Type),
            )
            .addingLabel("en")
            .withLabel("en", "Fireflies")

        val result: EntitySaveResult = repository.saveEntity(edit)

        val requests: List<RecordedRequest> = requests()
        assertEquals(
            listOf("/api/entities", "/api/entities/update-claim", "/api/entities/update-claim", "/api/entities/update-label"),
            requests.map { it.url.encodedPath },
        )
        assertEquals(EditionClaimUpdate(workUri, "wdt:P31", ClaimLiteral.Text("wd:Q7725634"), ClaimLiteral.Text("wd:Q1004")), claim(requests[1]))
        assertEquals(EditionClaimUpdate(workUri, "wdt:P110", null, ClaimLiteral.Text("inv:illustrator")), claim(requests[2]))
        assertEquals(EntityLabelUpdate(workUri, "en", "Fireflies"), label(requests[3]))
        val saved: EntityEdit = (result as? EntitySaveResult.Saved ?: return@runTest fail("expected a success")).edit
        assertFalse(saved.hasChanges)
    }

    @Test
    fun aRefusalHalfwayKeepsWhatLandedAndTheRetrySendsOnlyTheRest() = runTest {
        ok()
        answer("""{"status_verbose":"invalid value"}""", code = 400)
        val start: EntityEdit = opened()
        val edit: EntityEdit = start
            .copy(properties = start.properties.remove(setOf(0), WorkProperties.Author).setLiteral(ClaimLiteral.Text("3"), WorkProperties.SeriesOrdinal))
            .withLabel("fr", "Lucioles, quinze fictions")

        val failed: EntitySaveResult.Failed = repository.saveEntity(edit) as? EntitySaveResult.Failed ?: return@runTest fail("expected a failure")

        assertEquals(CreateBookFailure.Refused, failed.failure)
        assertEquals(listOf("wdt:P1545"), failed.edit.claimUpdates.map { it.property })
        assertEquals(listOf("Lucioles, quinze fictions"), failed.edit.labelUpdates.map { it.value })

        ok()
        ok()
        val retried: EntitySaveResult = repository.saveEntity(failed.edit)

        val requests: List<RecordedRequest> = requests()
        assertEquals(4, requests.size)
        assertEquals(EditionClaimUpdate(workUri, "wdt:P50", ClaimLiteral.Text("inv:lucie"), null), claim(requests[0]))
        // The author's removal is not sent again: only the rank, then the title.
        assertEquals(EditionClaimUpdate(workUri, "wdt:P1545", null, ClaimLiteral.Text("3")), claim(requests[2]))
        assertEquals(EntityLabelUpdate(workUri, "fr", "Lucioles, quinze fictions"), label(requests[3]))
        assertFalse((retried as? EntitySaveResult.Saved ?: return@runTest fail("expected a success")).edit.hasChanges)
    }

    // Saving on Wikidata, where a claim sent twice is stated twice

    /** A Wikidata work given two subjects and a new title. */
    private fun wikidataEdit(): EntityEdit {
        val start: EntityEdit = EntityEdit.open("wd:Q1", mapOf("fr" to "Lucioles"), EditionProperties(catalogue = EditionPropertyCatalogue.Work))
        return start
            .copy(
                properties = start.properties
                    .add(EditionEntityValue(uri = "wd:Q5", label = "Mer"), WorkProperties.MainSubject)
                    .add(EditionEntityValue(uri = "wd:Q6", label = "Nuit"), WorkProperties.MainSubject),
            )
            .withLabel("fr", "Lucioles II")
    }

    private suspend fun failedSave(edit: EntityEdit): EntitySaveResult.Failed =
        repository.saveEntity(edit) as? EntitySaveResult.Failed ?: throw AssertionError("expected a failure")

    @Test
    fun aClaimThatLandedWithoutAnAnswerIsNotSentAgain() = runTest {
        answer("", code = 504)
        val failed: EntitySaveResult.Failed = failedSave(wikidataEdit())

        answer("""{"entities":{"wd:Q1":{"uri":"wd:Q1","type":"work","labels":{"fr":"Lucioles"},"claims":{"wdt:P921":["wd:Q5"]}}}}""")
        ok()
        ok()
        val retried: EntitySaveResult = repository.saveEntity(failed.edit)

        val requests: List<RecordedRequest> = requests()
        assertEquals(
            listOf("/api/entities/update-claim", "/api/entities/by-uris", "/api/entities/update-claim", "/api/entities/update-label"),
            requests.map { it.url.encodedPath },
        )
        assertEquals("true", requests[1].url.queryParameter("refresh"))
        assertNull(requests[1].url.queryParameter("lang"))
        assertEquals(EditionClaimUpdate("wd:Q1", "wdt:P921", null, ClaimLiteral.Text("wd:Q6")), claim(requests[2]))
        assertFalse((retried as? EntitySaveResult.Saved ?: return@runTest fail("expected a success")).edit.hasChanges)
    }

    @Test
    fun aClaimThatDidNotLandIsSentAgainOnceTheEntityWasRead() = runTest {
        answer("", code = 500)
        val failed: EntitySaveResult.Failed = failedSave(wikidataEdit())

        answer("""{"entities":{"wd:Q1":{"uri":"wd:Q1","type":"work","labels":{"fr":"Lucioles"}}}}""")
        repeat(3) { ok() }
        val retried: EntitySaveResult = repository.saveEntity(failed.edit)

        assertEquals(ClaimLiteral.Text("wd:Q5"), claim(requests()[2]).newValue)
        assertFalse((retried as? EntitySaveResult.Saved ?: return@runTest fail("expected a success")).edit.hasChanges)
    }

    @Test
    fun nothingIsSentWhileTheEntityCannotBeReadAgain() = runTest {
        answer("", code = 500)
        answer("", code = 503)
        answer("", code = 503)

        val failed: EntitySaveResult.Failed = failedSave(wikidataEdit())
        val unread: EntitySaveResult.Failed = failedSave(failed.edit)
        val stillUnread: EntitySaveResult.Failed = failedSave(unread.edit)

        assertEquals(CreateBookFailure.Network, stillUnread.failure)
        assertEquals(failed.edit, stillUnread.edit)
        assertEquals(
            listOf("/api/entities/update-claim", "/api/entities/by-uris", "/api/entities/by-uris"),
            requests().map { it.url.encodedPath },
        )
    }

    @Test
    fun anUnansweredAdditionUndoneSinceCanStillBeSavedAndIsTakenAway() = runTest {
        answer("", code = 504)
        val start: EntityEdit = EntityEdit.open("wd:Q1", mapOf("fr" to "Lucioles"), EditionProperties(catalogue = EditionPropertyCatalogue.Work))
        val added: EntityEdit = start.copy(properties = start.properties.add(EditionEntityValue(uri = "wd:Q5", label = "Mer"), WorkProperties.MainSubject))
        val undone: EntityEdit = failedSave(added).edit.copy(properties = start.properties)
        assertTrue(undone.isSaveable)

        answer("""{"entities":{"wd:Q1":{"uri":"wd:Q1","type":"work","labels":{"fr":"Lucioles"},"claims":{"wdt:P921":["wd:Q5"]}}}}""")
        ok()
        val saved: EntitySaveResult = repository.saveEntity(undone)

        assertEquals(EditionClaimUpdate("wd:Q1", "wdt:P921", ClaimLiteral.Text("wd:Q5"), null), claim(requests()[2]))
        assertEquals(EntitySaveResult.Saved(start), saved)
    }

    @Test
    fun anUnansweredTitleTypedBackSinceIsSentAgainAsItWas() = runTest {
        answer("", code = 504)
        val start: EntityEdit = EntityEdit.open("wd:Q1", mapOf("fr" to "Lucioles"), EditionProperties(catalogue = EditionPropertyCatalogue.Work))
        val undone: EntityEdit = failedSave(start.withLabel("fr", "Lucioles II")).edit.withLabel("fr", "Lucioles")

        answer("""{"entities":{"wd:Q1":{"uri":"wd:Q1","type":"work","labels":{"fr":"Lucioles II"}}}}""")
        ok()
        val saved: EntitySaveResult = repository.saveEntity(undone)

        assertEquals(EntityLabelUpdate("wd:Q1", "fr", "Lucioles"), label(requests()[2]))
        assertEquals(EntitySaveResult.Saved(start), saved)
    }

    @Test
    fun anUnansweredChangeUndoneThatNeverLandedIsSavedWithoutARequest() = runTest {
        answer("", code = 504)
        val start: EntityEdit = EntityEdit.open("wd:Q1", mapOf("fr" to "Lucioles"), EditionProperties(catalogue = EditionPropertyCatalogue.Work))
        val undone: EntityEdit = failedSave(start.withLabel("fr", "Lucioles II")).edit.withLabel("fr", "Lucioles")

        answer("""{"entities":{"wd:Q1":{"uri":"wd:Q1","type":"work","labels":{"fr":"Lucioles"}}}}""")

        assertEquals(EntitySaveResult.Saved(start), repository.saveEntity(undone))
        assertEquals(2, server.requestCount)
    }

    @Test
    fun aRefusalOnWikidataIsRetriedWithoutReadingAgain() = runTest {
        answer("""{"status_verbose":"invalid value"}""", code = 400)
        val failed: EntitySaveResult.Failed = failedSave(wikidataEdit())
        assertNull(failed.edit.unconfirmed)

        repeat(3) { ok() }
        repository.saveEntity(failed.edit)

        assertFalse(requests().any { it.url.encodedPath == "/api/entities/by-uris" })
    }

    private companion object {
        const val CLIENT_HEADER: String = "X-Test-Client"
    }
}
