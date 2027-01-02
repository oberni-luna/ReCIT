package studio.lunabee.nouveaurecit.data.groups

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import studio.lunabee.nouveaurecit.data.ErrorReporter
import studio.lunabee.nouveaurecit.data.GroupRepository
import studio.lunabee.nouveaurecit.data.OptimisticRunner
import studio.lunabee.nouveaurecit.network.ApiService
import studio.lunabee.nouveaurecit.network.NetworkError

/**
 * `GroupModelTests`, its deletion half: each member removed, then the admin leaving, against a local
 * server — every request is redirected from inventaire.io to it.
 */
class GroupDeletionTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: GroupRepository
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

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
        val reporter: ErrorReporter = ErrorReporter()
        repository = GroupRepository(
            api = ApiService(client),
            people = RecordingGroupPeople(),
            ledger = InMemoryGroupRequestLedger(),
            runner = OptimisticRunner(scope, reporter),
            errorReporter = reporter,
            myUserId = MutableStateFlow("me"),
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
        server.close()
    }

    private fun answer(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    private fun answerGroup(admins: List<String>, members: List<String>) {
        fun people(ids: List<String>): String = ids.joinToString(",") { """{"user":"$it","invitor":null,"timestamp":1}""" }
        answer("""{"group":{"_id":"g","name":"Club","admins":[${people(admins)}],"members":[${people(members)}]},"users":[]}""")
    }

    /** Every request the server received, as its method, its last path segment and its body. */
    private fun requests(): List<String> = List(server.requestCount) {
        val request: RecordedRequest = server.takeRequest()
        listOf(request.method, request.url.pathSegments.last(), request.body?.utf8().orEmpty()).joinToString(" ").trim()
    }

    /** The group as the screen read it when it opened. */
    private suspend fun openGroup(members: List<String>) {
        answerGroup(admins = listOf("me"), members = members)
        repository.fetchGroup("g")
    }

    @Test
    fun deletingRemovesEachMemberOfTheFreshReadThenLeavesThenForgetsTheGroup() = runTest {
        openGroup(members = listOf("a"))
        // « b » joined since the screen opened.
        answerGroup(admins = listOf("me"), members = listOf("a", "b"))
        repeat(3) { answer("""{"ok":true}""") }

        repository.deleteGroup("g")

        assertEquals(
            listOf(
                "GET by-id",
                "GET by-id",
                """PUT kick {"group":"g","user":"a"}""",
                """PUT kick {"group":"g","user":"b"}""",
                """PUT leave {"group":"g"}""",
            ),
            requests(),
        )
        assertTrue(repository.groups.value.isEmpty())
    }

    @Test
    fun anAdminNamedMeanwhileStopsItAndNothingIsSent() = runTest {
        openGroup(members = listOf("a", "b"))
        answerGroup(admins = listOf("me", "b"), members = listOf("a"))

        try {
            repository.deleteGroup("g")
            fail("expected another admin to stop the deletion")
        } catch (_: GroupTransitionError.OtherAdmins) {
        }

        assertEquals(listOf("GET by-id", "GET by-id"), requests())
        assertEquals(listOf("me", "b"), repository.groups.value.getValue("g").admins.map { it.user })
    }

    @Test
    fun aRefusedRemovalStopsBeforeLeavingAndReadsTheGroupAgain() = runTest {
        openGroup(members = listOf("a", "b"))
        answerGroup(admins = listOf("me"), members = listOf("a", "b"))
        answer("""{"ok":true}""")
        answer("refused", code = 403)
        answerGroup(admins = listOf("me"), members = listOf("b"))

        try {
            repository.deleteGroup("g")
            fail("expected the refusal to be thrown")
        } catch (error: NetworkError.BadStatus) {
            assertEquals(403, error.code)
        }

        assertEquals(
            listOf(
                "GET by-id",
                "GET by-id",
                """PUT kick {"group":"g","user":"a"}""",
                """PUT kick {"group":"g","user":"b"}""",
                "GET by-id",
            ),
            requests(),
        )
        assertEquals(listOf("b"), repository.groups.value.getValue("g").members.map { it.user })
    }

    @Test
    fun aRefusalIsStillTheErrorWhenReadingAgainFailsToo() = runTest {
        openGroup(members = listOf("a"))
        answerGroup(admins = listOf("me"), members = listOf("a"))
        answer("refused", code = 403)
        answer("down", code = 500)

        try {
            repository.deleteGroup("g")
            fail("expected the refusal to be thrown")
        } catch (error: NetworkError.BadStatus) {
            assertEquals(403, error.code)
        }
        assertEquals(listOf("a"), repository.groups.value.getValue("g").members.map { it.user })
    }
}
