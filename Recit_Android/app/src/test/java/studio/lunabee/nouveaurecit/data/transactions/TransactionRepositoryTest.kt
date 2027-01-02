package studio.lunabee.nouveaurecit.data.transactions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import studio.lunabee.nouveaurecit.data.ErrorReporter
import studio.lunabee.nouveaurecit.data.OptimisticRunner
import studio.lunabee.nouveaurecit.data.TransactionRepository
import studio.lunabee.nouveaurecit.data.db.TransactionEntity
import studio.lunabee.nouveaurecit.data.db.TransactionMessageEntity
import studio.lunabee.nouveaurecit.data.model.TransactionType
import studio.lunabee.nouveaurecit.network.ApiService
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/** `TransactionModelTests`: the sync and the optimistic writes against a local server, the store in memory. */
class TransactionRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: TransactionRepository
    private val store: InMemoryTransactionStore = InMemoryTransactionStore()
    private val myUserId: MutableStateFlow<String?> = MutableStateFlow("me")
    private val fetchedReaders: MutableList<Set<String>> = mutableListOf()
    private val errors: MutableList<Throwable> = CopyOnWriteArrayList()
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
        scope.launch { reporter.failures.collect { errors += it } }
        repository = TransactionRepository(ApiService(client), store, OptimisticRunner(scope, reporter), myUserId) { fetchedReaders += it }
    }

    @After
    fun tearDown() {
        scope.cancel()
        server.close()
    }

    private fun answer(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    private suspend fun awaitError() = withContext(Dispatchers.Default) {
        withTimeout(2_000) { while (errors.isEmpty()) delay(5) }
    }

    /** A transaction as `GET /api/transactions` sends it, CouchDB document and all. */
    private fun json(state: String = "requested", rev: String = "2-b", readByRequester: Boolean = true): String =
        """{"_id":"t1","_rev":"$rev","item":"i1","owner":"camille","requester":"me","transaction":"lending","state":"$state",
            "created":1700000000000,"actions":[{"action":"requested","timestamp":1700000000000},
            {"action":"$state","timestamp":1700000005000,"actor":"owner"}],"read":{"requester":$readByRequester,"owner":false},
            "snapshot":{"item":{"transaction":"lending"},"entity":{"title":"Dune","image":"/img/entities/abc"},"owner":{"username":"camille"}}}"""

    private fun messagesJson(vararg messages: String): String = """{"messages":[${messages.joinToString()}]}"""

    private fun messageJson(id: String, text: String): String =
        """{"_id":"$id","_rev":"1-a","type":"transaction-comment","user":"me","message":"$text","created":1700000001000,"transaction":"t1"}"""

    @Test
    fun the_sync_stores_transactions_their_messages_and_their_readers() = runTest {
        answer("""{"transactions":[${json(state = "accepted", readByRequester = false)}]}""")
        answer(messagesJson(messageJson("m1", "Je peux ?")))

        repository.syncTransactions()

        val stored: TransactionEntity = checkNotNull(store.get("t1"))
        assertEquals(TransactionState.Accepted, stored.state)
        assertEquals(TransactionType.Lending, stored.type)
        assertEquals(1_700_000_005_000.0, stored.lastActionAt, 0.0)
        assertEquals("Dune", stored.bookTitle)
        assertEquals("https://inventaire.io/img/entities/abc", stored.bookImage)
        assertFalse(stored.isRead("me"))
        assertEquals(listOf("m1" to "Je peux ?"), store.messages("t1").map { it.id to it.text })
        assertEquals(listOf(setOf("camille", "me")), fetchedReaders)
        assertEquals("/api/transactions", server.takeRequest().url.encodedPath)
        assertEquals("id=t1", server.takeRequest().url.query)
    }

    @Test
    fun the_sync_drops_a_placeholder_left_by_a_killed_app() = runTest {
        store.upsert(listOf(transactionEntity()))
        store.replaceMessages(emptyList(), listOf(TransactionMessageEntity("optimistic:1", "t1", "me", "Je peux ?", 0.0)))
        answer("""{"transactions":[${json()}]}""")
        answer(messagesJson(messageJson("m1", "Je peux ?")))

        repository.syncTransactions()

        assertEquals(listOf("m1"), store.messages("t1").map { it.id })
    }

    @Test
    fun a_request_is_stored_with_its_first_message() = runTest {
        answer("""{"transaction":${json()},"warnings":[]}""")
        answer(messagesJson(messageJson("m1", "Je peux ?")))

        val id: String = repository.request("i1", "Je peux ?")

        assertEquals(TransactionState.Requested, store.get(id)?.state)
        assertEquals(listOf("m1"), store.messages(id).map { it.id })
    }

    @Test
    fun a_request_whose_messages_do_not_come_is_sent_all_the_same() = runTest {
        answer("""{"transaction":${json()}}""")
        answer("""{"status":500}""", code = 500)

        assertEquals("t1", repository.request("i1", "Je peux ?"))
        assertEquals("camille", store.get("t1")?.ownerId)
    }

    @Test
    fun a_message_shows_at_once_then_takes_the_servers_id() = runTest {
        store.upsert(listOf(transactionEntity()))
        answer("""{"ok":true,"id":"m9","rev":"1-a"}""")

        val job: Job? = repository.postMessage("t1", "  Merci \n")

        assertEquals(listOf("Merci"), store.messages("t1").map { it.text })
        job?.join()
        assertEquals(listOf("m9" to "Merci"), store.messages("t1").map { it.id to it.text })
        val request: RecordedRequest = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/transactions/messages", request.url.encodedPath)
        assertEquals("""{"id":"t1","message":"Merci"}""", request.body?.utf8())
    }

    @Test
    fun a_refused_message_goes_away_and_says_so() = runTest {
        store.upsert(listOf(transactionEntity()))
        answer("""{"status":403}""", code = 403)

        val job: Job? = repository.postMessage("t1", "Merci")
        assertEquals(1, store.messages("t1").size)
        job?.join()

        assertTrue(store.messages("t1").isEmpty())
        awaitError()
    }

    @Test
    fun a_blank_message_is_not_sent() = runTest {
        store.upsert(listOf(transactionEntity()))
        assertNull(repository.postMessage("t1", "  \n"))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun an_action_shows_at_once_then_takes_the_servers_state() = runTest {
        myUserId.value = "camille"
        store.upsert(listOf(transactionEntity()))
        answer("""{"ok":true,"transaction":${json(state = "accepted", rev = "3-c")}}""")

        val job: Job? = repository.perform(TransactionEvent.Accept, "t1")

        assertEquals(TransactionState.Accepted, store.get("t1")?.state)
        assertEquals(listOf(TransactionState.Requested, TransactionState.Accepted), store.get("t1")?.actions?.map { it.state })
        job?.join()
        assertEquals("3-c", store.get("t1")?.rev)
        val request: RecordedRequest = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/transactions/update-state", request.url.encodedPath)
        assertEquals("""{"id":"t1","state":"accepted"}""", request.body?.utf8())
    }

    @Test
    fun a_refused_action_puts_the_former_state_back_and_says_so() = runTest {
        myUserId.value = "camille"
        val before: TransactionEntity = transactionEntity()
        store.upsert(listOf(before))
        answer("""{"status":403,"status_verbose":"item already busy"}""", code = 403)

        val job: Job? = repository.perform(TransactionEvent.Accept, "t1")
        assertEquals(TransactionState.Accepted, store.get("t1")?.state)
        job?.join()

        assertEquals(before, store.get("t1"))
        awaitError()
    }

    @Test
    fun an_action_my_role_does_not_allow_is_not_sent() = runTest {
        store.upsert(listOf(transactionEntity()))
        assertNull(repository.perform(TransactionEvent.Accept, "t1"))
        assertEquals(TransactionState.Requested, store.get("t1")?.state)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun reading_marks_my_side_alone_and_only_when_unread() = runTest {
        store.upsert(listOf(transactionEntity(isReadByRequester = false, isReadByOwner = false)))
        answer("""{"ok":true}""")

        val job: Job? = repository.markAsRead("t1")

        assertEquals(true to false, store.get("t1")?.let { it.isReadByRequester to it.isReadByOwner })
        job?.join()
        assertNull(repository.markAsRead("t1"))
        val request: RecordedRequest = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/transactions/mark-as-read", request.url.encodedPath)
        assertEquals("""{"id":"t1"}""", request.body?.utf8())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun closing_a_gift_is_not_sent() = runTest {
        myUserId.value = "camille"
        store.upsert(listOf(transactionEntity(type = TransactionType.Giving, state = TransactionState.Confirmed)))
        assertNull(repository.perform(TransactionEvent.Close, "t1"))
        assertEquals(TransactionState.Confirmed, store.get("t1")?.state)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun a_refused_reading_is_unread_again_and_says_nothing() = runTest {
        store.upsert(listOf(transactionEntity(isReadByRequester = false)))
        answer("""{"status":500}""", code = 500)

        repository.markAsRead("t1")?.join()

        assertEquals(false, store.get("t1")?.isRead("me"))
        assertTrue(errors.isEmpty())
    }

    /** [repository], with [whenReadersAreFetched] run once the transactions have arrived and before they are stored. */
    private fun repository(whenReadersAreFetched: suspend () -> Unit): TransactionRepository {
        val client: OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val redirected = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
                chain.proceed(chain.request().newBuilder().url(redirected).build())
            }
            .build()
        return TransactionRepository(ApiService(client), store, OptimisticRunner(scope, ErrorReporter()), myUserId) { whenReadersAreFetched() }
    }

    @Test
    fun a_sync_begun_before_a_write_does_not_put_the_older_state_back() = runTest {
        lateinit var writing: TransactionRepository
        writing = repository { writing.markAsRead("t1")?.join() }
        store.upsert(listOf(transactionEntity(isReadByRequester = false)))
        answer("""{"transactions":[${json(readByRequester = false)}]}""")
        answer("""{"ok":true}""")
        answer(messagesJson())

        writing.syncTransactions()

        assertEquals(true, store.get("t1")?.isRead("me"))
    }

    @Test
    fun a_sync_begun_while_a_write_is_unanswered_leaves_it_alone() = runTest {
        store.upsert(listOf(transactionEntity(isReadByRequester = false)))
        server.enqueue(MockResponse.Builder().code(200).body("""{"ok":true}""").headersDelay(300, TimeUnit.MILLISECONDS).build())
        answer("""{"transactions":[${json(readByRequester = false)}]}""")
        answer(messagesJson())

        val write: Job? = repository.markAsRead("t1")
        withContext(Dispatchers.IO) { server.takeRequest() }
        repository.syncTransactions()
        write?.join()

        assertEquals(true, store.get("t1")?.isRead("me"))
    }

    @Test
    fun a_sync_that_lands_after_signing_out_stores_nothing() = runTest {
        answer("""{"transactions":[${json()}]}""")

        repository { myUserId.value = null }.syncTransactions()

        assertNull(store.get("t1"))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun only_my_own_transactions_are_listed() = runTest {
        store.upsert(listOf(transactionEntity()))
        assertEquals(1, repository.observeAll().first().size)

        myUserId.value = "someone-else"
        assertTrue(repository.observeAll().first().isEmpty())
    }
}
