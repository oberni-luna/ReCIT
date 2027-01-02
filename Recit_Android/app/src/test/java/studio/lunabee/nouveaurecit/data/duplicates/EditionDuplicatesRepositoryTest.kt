package studio.lunabee.nouveaurecit.data.duplicates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import studio.lunabee.nouveaurecit.data.ErrorReporter
import studio.lunabee.nouveaurecit.data.OptimisticRunner
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * `EditionDuplicatesModelTests`, against a local server: every call is redirected from inventaire.io to it, so no
 * merge is ever made for real.
 */
class EditionDuplicatesRepositoryTest {
    private val kept: EditionEntity = EditionEntity(uri = "wd:Q1", title = "Tome 1", isbn = "978-2-07-036822-8")
    private val gone: EditionEntity = EditionEntity(uri = "inv:A", title = "Tome 1 bis", isbn = "978-2-07-036822-8", invUri = "inv:A")

    private val store: InMemoryEditionDuplicatesStore = InMemoryEditionDuplicatesStore(kept, gone)
    private val errors: ErrorReporter = ErrorReporter()
    private val refreshed: MutableList<String> = CopyOnWriteArrayList()
    private lateinit var server: MockWebServer
    private lateinit var repository: EditionDuplicatesRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val client: OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val redirected = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
                chain.proceed(chain.request().newBuilder().url(redirected).build())
            }
            .build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        repository = EditionDuplicatesRepository(
            api = ApiService(client),
            store = store,
            runner = OptimisticRunner(scope, errors),
            scope = scope,
            refreshEdition = { refreshed += it },
        )
    }

    @After
    fun tearDown() = server.close()

    private fun answer(body: String, code: Int = 200) = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private fun duplicates(): EditionDuplicates = EditionDuplicateDetector.detect(store.all.map(EditionFacts::of))

    private fun pair(): EditionDuplicatePair = duplicates().pairs.single()

    private suspend fun merge(pair: EditionDuplicatePair = pair()): MergeOutcome = repository.merge(pair, MergeChoice.proposedKeep(pair))

    private suspend fun failureOf(call: suspend () -> Unit): Throwable? = runCatching { call() }.exceptionOrNull()

    private fun RecordedRequest.json(): JsonObject = Json.parseToJsonElement(body!!.utf8()).jsonObject

    private fun assertStoreUntouched() {
        assertEquals(listOf(kept, gone), store.all)
        assertTrue(store.folds.isEmpty())
        assertTrue(refreshed.isEmpty())
    }

    @Test
    fun aMergeSendsFromAndToThenFoldsAndReadsTheKeptOneAgain() = runBlocking {
        answer("""{"ok":true}""")

        assertEquals(MergeOutcome.Merged, merge())

        val request: RecordedRequest = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/entities/merge", request.url.encodedPath)
        assertEquals("""{"from":"inv:A","to":"wd:Q1"}""", request.body!!.utf8())
        assertEquals(1, server.requestCount)
        assertEquals(listOf("inv:A" to "wd:Q1"), store.folds)
        assertEquals(listOf(kept), store.all)
        // Read again behind the answer, so not always there yet when it comes.
        withTimeout(5.seconds) { while (refreshed.isEmpty()) delay(10.milliseconds) }
        assertEquals(listOf("wd:Q1"), refreshed)
    }

    @Test
    fun aMergeHandedToTheTeamDeletesNothingAndTagsThePair() = runBlocking {
        answer("""{"ok":true,"taskId":"T1"}""")

        assertEquals(MergeOutcome.Reported, merge())

        assertTrue(store.folds.isEmpty())
        assertEquals(listOf("wd:Q1"), store.edition("inv:A")?.pendingMergeTargetUris)
        assertEquals(EditionDuplicateTag.Reported, duplicates().tags["inv:A"])
        assertTrue(duplicates().pairs.isEmpty())
    }

    @Test
    fun aRefusalSaysWhyAndLeavesTheStoreAsItWas() = runBlocking {
        val refusals: Map<String, MergeFailure> = mapOf(
            "can't merge editions with different ISBNs" to MergeFailure.DifferentIsbns,
            "entities have conflicting properties" to MergeFailure.ConflictingProperties,
            "entities are referring to one antoher" to MergeFailure.RelatedEntities,
            "'from' entity is already a redirection" to MergeFailure.AlreadyRedirected,
            "type don't match: edition / work" to MergeFailure.Refused,
        )
        for ((message, failure) in refusals) {
            answer("""{"status":400,"status_verbose":"$message"}""", code = 400)
            assertEquals(failure, (failureOf { merge() } as MergeRefusedException).failure)
        }
        assertStoreUntouched()
    }

    @Test
    fun aSessionGoneIsNotARefusal() = runBlocking {
        answer("{}", code = 401)
        assertEquals(401, (failureOf { merge() } as NetworkError.BadStatus).code)
        assertStoreUntouched()
    }

    @Test
    fun anAnswerThatIsNotOkChangesNothing() = runBlocking {
        answer("""{"ok":false}""")
        assertTrue(failureOf { merge() } is NetworkError.BadResponse)
        assertStoreUntouched()
    }

    @Test
    fun aMergeIsNeverSentASecondTimeByItself() = runBlocking {
        // A connection kept in the pool, then dropped under the merge: what OkHttp retries on a new one.
        answer("""{"items":[],"total":3}""")
        assertEquals(3, repository.copyCount("inv:A"))
        server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build())
        assertTrue(failureOf { merge() } is NetworkError.Transport)
        assertEquals(2, server.requestCount)

        server.enqueue(MockResponse.Builder().code(503).addHeader("Retry-After", "0").build())
        assertEquals(503, (failureOf { merge() } as NetworkError.BadStatus).code)
        assertEquals(3, server.requestCount)
        assertStoreUntouched()
    }

    @Test
    fun keepingTheEditionThatCannotBeKeptSendsNothing() = runBlocking {
        val pair: EditionDuplicatePair = pair()
        val failure: Throwable? = failureOf { repository.merge(pair, pair.editions.first { !it.isWikidata }) }
        assertEquals(MergeFailure.Refused, (failure as MergeRefusedException).failure)
        assertEquals(0, server.requestCount)
        assertStoreUntouched()
    }

    @Test
    fun notTheSameWritesTheClaimOnTheInvEditionAndThePairIsGoneAtOnce() = runBlocking {
        server.enqueue(MockResponse.Builder().body("""{"ok":true}""").headersDelay(200, java.util.concurrent.TimeUnit.MILLISECONDS).build())

        val job = repository.markNotTheSame(pair())
        assertTrue(duplicates().pairs.isEmpty())
        job?.join()

        val request: RecordedRequest = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/entities/update-claim", request.url.encodedPath)
        assertEquals(
            mapOf("uri" to "inv:A", "property" to "wdt:P1889", "new-value" to "wd:Q1"),
            request.json().mapValues { it.value.jsonPrimitive.content },
        )
        assertEquals(listOf("wd:Q1"), store.edition("inv:A")?.differentFromUris)
    }

    @Test
    fun aRefusedClaimBringsThePairBackAndIsReported() = runBlocking {
        answer("""{"status_verbose":"forbidden"}""", code = 403)
        val reported = async(Dispatchers.Unconfined) { errors.failures.first() }
        var refusals = 0

        repository.markNotTheSame(pair(), onRefused = { refusals += 1 })?.join()

        assertEquals(403, (reported.await() as NetworkError.BadStatus).code)
        assertEquals(1, refusals)
        assertEquals(1, duplicates().pairs.size)
    }

    @Test
    fun anOpenMergeTaskTagsBothEditions() = runBlocking {
        answer("""{"tasks":{"inv:A":[{"type":"merge","suspectUri":"inv:A","suggestionUri":"wd:Q1"}]}}""")

        repository.refreshPendingReports("wd:W1")

        val request: RecordedRequest = server.takeRequest()
        assertEquals("/api/tasks/by-uris", request.url.encodedPath)
        assertEquals("inv:A", request.url.queryParameter("uris"))
        assertEquals("merge", request.url.queryParameter("type"))
        assertEquals(mapOf("inv:A" to EditionDuplicateTag.Reported, "wd:Q1" to EditionDuplicateTag.Reported), duplicates().tags)
    }

    @Test
    fun aClosedTaskTakesTheTagAwayAndAFailedCallKeepsIt() = runBlocking {
        store.update(listOf("inv:A")) { it.copy(pendingMergeTargetUris = listOf("wd:Q1")) }

        answer("{}", code = 500)
        repository.refreshPendingReports("wd:W1")
        assertEquals(listOf("wd:Q1"), store.edition("inv:A")?.pendingMergeTargetUris)

        answer("""{"tasks":{"inv:A":[{"type":"merge","state":"dismissed","suspectUri":"inv:A","suggestionUri":"wd:Q1"}]}}""")
        repository.refreshPendingReports("wd:W1")
        assertEquals(emptyList<String>(), store.edition("inv:A")?.pendingMergeTargetUris)
    }

    @Test
    fun theMergeTasksAreAskedAgainAfterAFailureAndThenOnceADay() = runBlocking {
        val now = 1_000_000_000_000
        val day: Long = 24 * 60 * 60 * 1_000L

        answer("{}", code = 500)
        repository.refreshPendingReports("wd:W1", now)
        assertNull(store.reportsRefreshedAt("wd:W1"))

        answer("""{"tasks":{}}""")
        repository.refreshPendingReports("wd:W1", now + 1)
        assertEquals(now + 1, store.reportsRefreshedAt("wd:W1"))

        repository.refreshPendingReports("wd:W1", now + day)
        assertEquals(2, server.requestCount)

        answer("""{"tasks":{}}""")
        repository.refreshPendingReports("wd:W1", now + day + 2)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun oneBatchThatFailsLeavesTheMergeTasksToReadAgain() = runBlocking {
        store.add((1..60).map { EditionEntity(uri = "inv:E$it", title = "Tome $it") })
        answer("{}", code = 500)
        answer("""{"tasks":{}}""")

        repository.refreshPendingReports("wd:W1")

        assertEquals(2, server.requestCount)
        assertNull(store.reportsRefreshedAt("wd:W1"))
    }

    @Test
    fun aCopyCountThatFailsIsSaidNowhere() = runBlocking {
        answer("{}", code = 500)
        assertNull(repository.copyCount("inv:A"))
    }
}
